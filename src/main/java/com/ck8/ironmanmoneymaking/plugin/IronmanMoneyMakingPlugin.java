package com.ck8.ironmanmoneymaking.plugin;

import com.ck8.ironmanmoneymaking.account.AccountSnapshot;
import com.ck8.ironmanmoneymaking.account.AccountSnapshotService;
import com.ck8.ironmanmoneymaking.alchemy.AlchemyCalculator;
import com.ck8.ironmanmoneymaking.bank.BankValuationService;
import com.ck8.ironmanmoneymaking.config.IronmanMoneyMakingConfig;
import com.ck8.ironmanmoneymaking.data.MoneyMakingRepository;
import com.ck8.ironmanmoneymaking.goals.GoalPlannerService;
import com.ck8.ironmanmoneymaking.guides.GuideService;
import com.ck8.ironmanmoneymaking.localization.LocalizationService;
import com.ck8.ironmanmoneymaking.persistence.LocalStorageService;
import com.ck8.ironmanmoneymaking.profit.IronmanProfitCalculator;
import com.ck8.ironmanmoneymaking.protection.ResourceProtectionService;
import com.ck8.ironmanmoneymaking.recommendation.RecommendationEngine;
import com.ck8.ironmanmoneymaking.revenants.RevenantProfitCalculator;
import com.ck8.ironmanmoneymaking.sailing.SailingMoneyMakingService;
import com.ck8.ironmanmoneymaking.shops.ShopPriceCalculator;
import com.ck8.ironmanmoneymaking.sync.WikiSyncService;
import com.ck8.ironmanmoneymaking.tracker.PersonalBenchmarkService;
import com.ck8.ironmanmoneymaking.tracker.SessionTrackerService;
import com.ck8.ironmanmoneymaking.ui.MoneyMakingPanel;
import com.ck8.ironmanmoneymaking.wilderness.WildernessRiskCalculator;
import com.google.inject.Provides;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.MenuAction;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.events.StatChanged;
import net.runelite.api.events.WidgetClosed;
import net.runelite.api.events.WidgetLoaded;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.InventoryID;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.events.OverlayMenuClicked;
import net.runelite.client.events.RuneScapeProfileChanged;
import net.runelite.client.game.ItemManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayMenuEntry;
import net.runelite.client.util.ImageUtil;
import net.runelite.client.util.Text;

@Slf4j
@PluginDescriptor(
	name = "Ironman Money Making Helper",
	internalName = "ironman-money-making-helper",
	description = "Intelligent, offline-first Ironman money making assistant by CK8 with real GP calculations, Revenants, Wilderness, Sailing, Bank-to-GP, Smart Alchemy, NPC Shops, Goal Planner, and Live Tracker.",
	tags = {"ironman", "money", "gp", "alchemy", "revenants", "wilderness", "sailing", "shops", "bank", "tracker", "ck8"}
)
public class IronmanMoneyMakingPlugin extends Plugin
{
	private static final int DEBOUNCE_TICKS = 5;
	private static final Pattern SLAYER_TASK_PATTERN = Pattern.compile(
		"You(?:'re| are) assigned to kill ([a-zA-Z0-9'\\- ]+); only ([0-9,]+) more to go\\.",
		Pattern.CASE_INSENSITIVE
	);

	@Inject private Client client;
	@Inject private ClientThread clientThread;
	@Inject private ClientToolbar clientToolbar;
	@Inject private ConfigManager configManager;
	@Inject private EventBus eventBus;
	@Inject private ItemManager itemManager;
	@Inject private IronmanMoneyMakingConfig config;

	@Inject private MoneyMakingRepository repository;
	@Inject private AccountSnapshotService accountSnapshotService;
	@Inject private RecommendationEngine recommendationEngine;
	@Inject private IronmanProfitCalculator profitCalculator;
	@Inject private RevenantProfitCalculator revenantCalculator;
	@Inject private WildernessRiskCalculator wildernessCalculator;
	@Inject private SailingMoneyMakingService sailingService;
	@Inject private BankValuationService bankValuationService;
	@Inject private AlchemyCalculator alchemyCalculator;
	@Inject private ShopPriceCalculator shopPriceCalculator;
	@Inject private ResourceProtectionService protectionService;
	@Inject private GoalPlannerService goalPlannerService;
	@Inject private SessionTrackerService sessionTrackerService;
	@Inject private PersonalBenchmarkService benchmarkService;
	@Inject private GuideService guideService;
	@Inject private WikiSyncService wikiSyncService;
	@Inject private LocalStorageService storageService;
	@Inject private LocalizationService localizationService;

	private MoneyMakingPanel panel;
	private NavigationButton navButton;

	private volatile boolean refreshDirty = false;
	private int ticksSinceLastRefresh = 0;
	private long lastObservedInventoryCoins = -1L;
	private long lastObservedBankCoins = -1L;
	private int lastObservedTotalXp = -1;

	@Provides
	IronmanMoneyMakingConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(IronmanMoneyMakingConfig.class);
	}

	@Override
	protected void startUp() throws IOException
	{
		repository.loadBundledCatalog();
		wikiSyncService.initializeFromBundled();
		storageService.setStorageRoot(getPluginDirectory().joinSegment("profiles"));

		String initialProfile = configManager.getRSProfileKey() != null ? configManager.getRSProfileKey() : "default";
		storageService.loadProfile(initialProfile, "");
		accountSnapshotService.loadPersistedBankSnapshot();

		panel = new MoneyMakingPanel(
			repository,
			recommendationEngine,
			profitCalculator,
			revenantCalculator,
			wildernessCalculator,
			sailingService,
			bankValuationService,
			alchemyCalculator,
			shopPriceCalculator,
			protectionService,
			goalPlannerService,
			sessionTrackerService,
			benchmarkService,
			guideService,
			wikiSyncService,
			storageService,
			localizationService,
			config,
			itemManager
		);

		panel.setCallbacks(
			lang -> configManager.setConfiguration(IronmanMoneyMakingConfig.GROUP, "language", lang),
			this::openPluginConfig,
			() -> refreshDirty = true
		);

		BufferedImage icon = ImageUtil.loadImageResource(
			IronmanMoneyMakingPlugin.class, "/com/ck8/ironmanmoneymaking/panel_icon.png");

		navButton = NavigationButton.builder()
			.tooltip("Ironman Money Making Helper")
			.icon(icon)
			.priority(6)
			.panel(panel)
			.build();

		clientToolbar.addNavigation(navButton);

		if (client.getGameState() == GameState.LOGGED_IN)
		{
			clientThread.invokeLater(this::refreshAccountSnapshotOnClientThread);
		}

		log.info("Ironman Money Making Helper started (catalog v{}, {} methods)",
			repository.getManifest() != null ? repository.getManifest().getCatalogVersion() : "unknown",
			repository.getMethods().size());
	}

	@Override
	protected void shutDown()
	{
		wikiSyncService.cancelActiveCheck();
		storageService.saveActiveProfile();
		if (navButton != null)
		{
			clientToolbar.removeNavigation(navButton);
			navButton = null;
		}
		accountSnapshotService.clearSessionVolatileState();
		lastObservedInventoryCoins = -1L;
		lastObservedBankCoins = -1L;
		lastObservedTotalXp = -1;
		log.info("Ironman Money Making Helper stopped.");
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		GameState state = event.getGameState();
		if (state == GameState.LOGIN_SCREEN || state == GameState.HOPPING)
		{
			storageService.saveActiveProfile();
			sessionTrackerService.setBankInterfaceOpen(false);
			accountSnapshotService.clearSessionVolatileState();
			lastObservedInventoryCoins = -1L;
			lastObservedBankCoins = -1L;
			if (panel != null)
			{
				panel.updateAccount(AccountSnapshot.loggedOut());
			}
		}
		else if (state == GameState.LOGGED_IN)
		{
			refreshDirty = true;
		}
	}

	@Subscribe
	public void onRuneScapeProfileChanged(RuneScapeProfileChanged event)
	{
		clientThread.invokeLater(() -> {
			String key = configManager.getRSProfileKey() != null ? configManager.getRSProfileKey() : "default";
			String name = client.getLocalPlayer() != null && client.getLocalPlayer().getName() != null
				? client.getLocalPlayer().getName() : "";
			storageService.loadProfile(key, name);
			accountSnapshotService.loadPersistedBankSnapshot();
			refreshAccountSnapshotOnClientThread();
		});
	}

	@Subscribe
	public void onWidgetLoaded(WidgetLoaded event)
	{
		if (event.getGroupId() == InterfaceID.BANKMAIN)
		{
			sessionTrackerService.setBankInterfaceOpen(true);
		}
	}

	@Subscribe
	public void onWidgetClosed(WidgetClosed event)
	{
		if (event.getGroupId() == InterfaceID.BANKMAIN)
		{
			sessionTrackerService.setBankInterfaceOpen(false);
		}
	}

	@Subscribe
	public void onItemContainerChanged(ItemContainerChanged event)
	{
		int cid = event.getContainerId();
		ItemContainer container = event.getItemContainer();
		if (cid == InventoryID.INV)
		{
			accountSnapshotService.onInventoryUpdated(container);
			long newCoins = countCoins(container);
			if (lastObservedInventoryCoins >= 0 && newCoins != lastObservedInventoryCoins)
			{
				long delta = newCoins - lastObservedInventoryCoins;
				sessionTrackerService.recordInventoryCoinDelta(delta, 0L, false);
			}
			lastObservedInventoryCoins = newCoins;
			refreshDirty = true;
		}
		else if (cid == InventoryID.WORN)
		{
			accountSnapshotService.onEquipmentUpdated(container);
			refreshDirty = true;
		}
		else if (cid == InventoryID.BANK)
		{
			String charName = client.getLocalPlayer() != null ? client.getLocalPlayer().getName() : "";
			accountSnapshotService.onBankUpdated(container, charName);
			lastObservedBankCoins = countCoins(container);
			refreshDirty = true;
		}
	}

	@Subscribe
	public void onStatChanged(StatChanged event)
	{
		int currentTotalXp = (int) Math.min(Integer.MAX_VALUE, client.getOverallExperience());
		if (lastObservedTotalXp >= 0 && currentTotalXp > lastObservedTotalXp)
		{
			sessionTrackerService.recordXpGain(currentTotalXp - lastObservedTotalXp);
		}
		lastObservedTotalXp = currentTotalXp;
		refreshDirty = true;
	}

	@Subscribe
	public void onChatMessage(ChatMessage event)
	{
		if (event.getType() != ChatMessageType.GAMEMESSAGE && event.getType() != ChatMessageType.SPAM)
		{
			return;
		}
		String msg = Text.removeTags(event.getMessage());
		Matcher matcher = SLAYER_TASK_PATTERN.matcher(msg);
		if (matcher.find())
		{
			String task = matcher.group(1).trim();
			int remaining = Integer.parseInt(matcher.group(2).replace(",", ""));
			accountSnapshotService.updateSlayerTaskFromMessage(task, remaining);
			refreshDirty = true;
		}
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (!IronmanMoneyMakingConfig.GROUP.equals(event.getGroup()) || panel == null)
		{
			return;
		}
		panel.setLanguage(config.language());
		panel.refreshView();
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		ticksSinceLastRefresh++;
		if (refreshDirty && ticksSinceLastRefresh >= DEBOUNCE_TICKS)
		{
			ticksSinceLastRefresh = 0;
			refreshDirty = false;
			refreshAccountSnapshotOnClientThread();
		}
	}

	private void refreshAccountSnapshotOnClientThread()
	{
		AccountSnapshot snapshot = accountSnapshotService.captureOnClientThread();
		if (panel != null)
		{
			panel.updateAccount(snapshot);
		}
	}

	private void openPluginConfig()
	{
		if (eventBus == null)
		{
			return;
		}
		Overlay configAnchor = new Overlay(this)
		{
			@Override
			public Dimension render(Graphics2D graphics)
			{
				return null;
			}
		};
		eventBus.post(new OverlayMenuClicked(
			new OverlayMenuEntry(MenuAction.RUNELITE_OVERLAY_CONFIG, "Configure", "Ironman Money Making Helper"),
			configAnchor
		));
	}

	private long countCoins(ItemContainer container)
	{
		if (container == null)
		{
			return 0L;
		}
		long sum = 0L;
		for (Item item : container.getItems())
		{
			if (item != null && item.getId() == AccountSnapshot.COINS_ITEM_ID && item.getQuantity() > 0)
			{
				sum += item.getQuantity();
			}
		}
		return sum;
	}
}
