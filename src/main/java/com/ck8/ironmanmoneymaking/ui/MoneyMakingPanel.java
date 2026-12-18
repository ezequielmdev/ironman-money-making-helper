package com.ck8.ironmanmoneymaking.ui;

import com.ck8.ironmanmoneymaking.account.AccountSnapshot;
import com.ck8.ironmanmoneymaking.alchemy.AlchemyCalculator;
import com.ck8.ironmanmoneymaking.bank.BankValuationService;
import com.ck8.ironmanmoneymaking.config.IronmanMoneyMakingConfig;
import com.ck8.ironmanmoneymaking.data.CatalogItem;
import com.ck8.ironmanmoneymaking.data.CatalogManifest;
import com.ck8.ironmanmoneymaking.data.IntensityLevel;
import com.ck8.ironmanmoneymaking.data.MethodCategory;
import com.ck8.ironmanmoneymaking.data.MoneyMakingMethod;
import com.ck8.ironmanmoneymaking.data.MoneyMakingRepository;
import com.ck8.ironmanmoneymaking.data.RiskLevel;
import com.ck8.ironmanmoneymaking.data.SourceRecord;
import com.ck8.ironmanmoneymaking.data.WildernessMethodInfo;
import com.ck8.ironmanmoneymaking.goals.GoalPlannerService;
import com.ck8.ironmanmoneymaking.goals.GpGoal;
import com.ck8.ironmanmoneymaking.guides.GuideService;
import com.ck8.ironmanmoneymaking.localization.LocalizationService;
import com.ck8.ironmanmoneymaking.localization.PluginLanguage;
import com.ck8.ironmanmoneymaking.persistence.LocalStorageService;
import com.ck8.ironmanmoneymaking.profit.ConversionRoute;
import com.ck8.ironmanmoneymaking.profit.IronmanProfitCalculator;
import com.ck8.ironmanmoneymaking.profit.ProfitBreakdown;
import com.ck8.ironmanmoneymaking.protection.ResourceProtectionService;
import com.ck8.ironmanmoneymaking.recommendation.MethodRecommendation;
import com.ck8.ironmanmoneymaking.recommendation.RankingWeights;
import com.ck8.ironmanmoneymaking.recommendation.RecommendationEngine;
import com.ck8.ironmanmoneymaking.recommendation.SortMode;
import com.ck8.ironmanmoneymaking.requirements.RequirementEvaluation;
import com.ck8.ironmanmoneymaking.requirements.RequirementStatus;
import com.ck8.ironmanmoneymaking.revenants.RevenantCalculationResult;
import com.ck8.ironmanmoneymaking.revenants.RevenantProfitCalculator;
import com.ck8.ironmanmoneymaking.sailing.SailingMoneyMakingService;
import com.ck8.ironmanmoneymaking.shops.ShopPriceCalculator;
import com.ck8.ironmanmoneymaking.sync.WikiSyncService;
import com.ck8.ironmanmoneymaking.sync.WikiSyncState;
import com.ck8.ironmanmoneymaking.tracker.PersonalBenchmarkService;
import com.ck8.ironmanmoneymaking.tracker.SessionRecord;
import com.ck8.ironmanmoneymaking.tracker.SessionTrackerService;
import com.ck8.ironmanmoneymaking.util.GpFormatter;
import com.ck8.ironmanmoneymaking.wilderness.WildernessRiskAssessment;
import com.ck8.ironmanmoneymaking.wilderness.WildernessRiskCalculator;
import com.ck8.ironmanmoneymaking.wilderness.WildernessRiskScenario;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.DefaultListCellRenderer;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.ScrollPaneConstants;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import net.runelite.client.game.ItemManager;
import net.runelite.client.ui.DynamicGridLayout;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.util.AsyncBufferedImage;
import net.runelite.client.util.Filepath;
import net.runelite.client.util.ImageUtil;
import net.runelite.client.util.LinkBrowser;

/**
 * Interactive dark-mode + gold RuneLite sidebar panel for Ironman Money Making Helper.
 * Houses all 9 primary navigation tabs (Dashboard, Methods w/ Revenants/Wilderness/Sailing/Guides,
 * Bank to GP, Smart Alchemy, NPC Shops, GP Goals, Live Tracker, Unlocks, Wiki Update Center).
 */
public class MoneyMakingPanel extends PluginPanel
{
	public static final String GITHUB_URL = "https://github.com/ezequielmdev/ironman-money-making-helper";
	public static final String DISCORD_URL = "https://discord.gg/Y7AAmYTDJY";
	public static final String PLUGIN_VERSION = "v1.0.0";

	private static final Color COLOR_ABOUT_HERO_BG = new Color(36, 52, 64);
	private static final Color COLOR_DISCORD = new Color(88, 101, 242);
	private static final Color COLOR_ABOUT_BTN_BG = new Color(45, 45, 45);

	public enum Tab
	{
		DASHBOARD("tab.dashboard"),
		METHODS("tab.methods"),
		BANK("tab.bank"),
		ALCHEMY("tab.alchemy"),
		SHOPS("tab.shops"),
		GOALS("tab.goals"),
		TRACKER("tab.tracker"),
		UNLOCKS("tab.unlocks"),
		SETTINGS("tab.settings"),
		ABOUT("tab.about");

		private final String i18nKey;

		Tab(String i18nKey)
		{
			this.i18nKey = i18nKey;
		}
	}

	private final MoneyMakingRepository repository;
	private final RecommendationEngine recommendationEngine;
	private final IronmanProfitCalculator profitCalculator;
	private final RevenantProfitCalculator revenantCalculator;
	private final WildernessRiskCalculator wildernessCalculator;
	private final SailingMoneyMakingService sailingService;
	private final BankValuationService bankValuationService;
	private final AlchemyCalculator alchemyCalculator;
	private final ShopPriceCalculator shopPriceCalculator;
	private final ResourceProtectionService protectionService;
	private final GoalPlannerService goalPlannerService;
	private final SessionTrackerService sessionTrackerService;
	private final PersonalBenchmarkService benchmarkService;
	private final GuideService guideService;
	private final WikiSyncService wikiSyncService;
	private final LocalStorageService storageService;
	private final LocalizationService i18n;
	private final IronmanMoneyMakingConfig config;
	private final ItemManager itemManager;

	private Consumer<PluginLanguage> onLanguageChanged;
	private Runnable onOpenPluginSettings;
	private Runnable onRefreshAccount;

	private final JPanel headerPanel = new JPanel(new DynamicGridLayout(0, 1, 0, 4));
	private final JPanel navGrid = new JPanel(new DynamicGridLayout(0, 1, 0, 2));
	private final Map<Tab, JButton> tabButtons = new EnumMap<>(Tab.class);
	private final FixedWidthPanel contentContainer = new FixedWidthPanel(new DynamicGridLayout(0, 1, 0, 5));

	// Interactive UI state
	private volatile AccountSnapshot currentAccount = AccountSnapshot.loggedOut();
	private volatile Tab activeTab = Tab.DASHBOARD;
	private volatile PluginLanguage activeLang = PluginLanguage.EN;
	private String methodSearchQuery = "";
	private SortMode selectedSortMode = SortMode.BEST_OVERALL;
	private MethodCategory selectedCategory = null;
	private String openedGuideMethodId = null;

	// Revenants / Wilderness / Shops interactive controls state
	private boolean revSkulled = false;
	private boolean revOnTask = false;
	private boolean revUseEmblemTrader = true;
	private double wildExpectedDeathsPerHour = 0.25;
	private int shopSelectedItemIndex = 0;
	private int shopQuantity = 100;
	private int shopInitialOverstock = 0;

	public MoneyMakingPanel(
		MoneyMakingRepository repository,
		RecommendationEngine recommendationEngine,
		IronmanProfitCalculator profitCalculator,
		RevenantProfitCalculator revenantCalculator,
		WildernessRiskCalculator wildernessCalculator,
		SailingMoneyMakingService sailingService,
		BankValuationService bankValuationService,
		AlchemyCalculator alchemyCalculator,
		ShopPriceCalculator shopPriceCalculator,
		ResourceProtectionService protectionService,
		GoalPlannerService goalPlannerService,
		SessionTrackerService sessionTrackerService,
		PersonalBenchmarkService benchmarkService,
		GuideService guideService,
		WikiSyncService wikiSyncService,
		LocalStorageService storageService,
		LocalizationService i18n,
		IronmanMoneyMakingConfig config,
		ItemManager itemManager)
	{
		super(false);
		this.repository = repository;
		this.recommendationEngine = recommendationEngine;
		this.profitCalculator = profitCalculator;
		this.revenantCalculator = revenantCalculator;
		this.wildernessCalculator = wildernessCalculator;
		this.sailingService = sailingService;
		this.bankValuationService = bankValuationService;
		this.alchemyCalculator = alchemyCalculator;
		this.shopPriceCalculator = shopPriceCalculator;
		this.protectionService = protectionService;
		this.goalPlannerService = goalPlannerService;
		this.sessionTrackerService = sessionTrackerService;
		this.benchmarkService = benchmarkService;
		this.guideService = guideService;
		this.wikiSyncService = wikiSyncService;
		this.storageService = storageService;
		this.i18n = i18n;
		this.config = config;
		this.itemManager = itemManager;
		this.activeLang = config != null && config.language() != null ? config.language() : PluginLanguage.EN;

		setLayout(new BorderLayout(0, 4));
		setBackground(Theme.BG_DARK);
		setBorder(new EmptyBorder(6, 6, 6, 6));

		headerPanel.setBackground(Theme.BG_DARK);
		navGrid.setBackground(Theme.BG_DARK);
		contentContainer.setBackground(Theme.BG_DARK);
		contentContainer.setBorder(new EmptyBorder(2, 0, 12, 0));

		JPanel topWrapper = new JPanel(new BorderLayout(0, 5));
		topWrapper.setBackground(Theme.BG_DARK);
		topWrapper.add(headerPanel, BorderLayout.NORTH);
		topWrapper.add(navGrid, BorderLayout.CENTER);
		add(topWrapper, BorderLayout.NORTH);

		JScrollPane scrollPane = new JScrollPane(contentContainer);
		scrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
		scrollPane.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
		scrollPane.setBorder(BorderFactory.createEmptyBorder());
		scrollPane.getViewport().setBackground(Theme.BG_DARK);
		scrollPane.getVerticalScrollBar().setUnitIncrement(16);
		add(scrollPane, BorderLayout.CENTER);

		rebuildAll();
	}

	public void setCallbacks(
		Consumer<PluginLanguage> onLanguageChanged,
		Runnable onOpenPluginSettings,
		Runnable onRefreshAccount)
	{
		this.onLanguageChanged = onLanguageChanged;
		this.onOpenPluginSettings = onOpenPluginSettings;
		this.onRefreshAccount = onRefreshAccount;
	}

	public void updateAccount(AccountSnapshot snapshot)
	{
		this.currentAccount = snapshot != null ? snapshot : AccountSnapshot.loggedOut();
		if (snapshot != null && snapshot.isOnRevenantsSlayerTask())
		{
			this.revOnTask = true;
		}
		SwingUtilities.invokeLater(this::rebuildAll);
	}

	public void setLanguage(PluginLanguage language)
	{
		if (language != null && language != this.activeLang)
		{
			this.activeLang = language;
			SwingUtilities.invokeLater(this::rebuildAll);
		}
	}

	public void refreshView()
	{
		SwingUtilities.invokeLater(this::rebuildAll);
	}

	private void rebuildAll()
	{
		rebuildHeader();
		rebuildNavTabs();
		rebuildActiveContent();
		revalidate();
		repaint();
	}

	private void rebuildHeader()
	{
		headerPanel.removeAll();

		JPanel titleRow = new JPanel(new BorderLayout(4, 0));
		titleRow.setBackground(Theme.HEADER_BG);
		titleRow.setBorder(BorderFactory.createCompoundBorder(
			BorderFactory.createLineBorder(Theme.BORDER_GOLD),
			new EmptyBorder(5, 6, 5, 6)
		));

		JPanel leftTitle = new JPanel(new DynamicGridLayout(0, 1, 0, 1));
		leftTitle.setOpaque(false);
		JLabel appLbl = new JLabel("Ironman GP Helper");
		appLbl.setToolTipText(t("app.title"));
		appLbl.setForeground(Theme.GOLD_BRIGHT);
		appLbl.setFont(Theme.boldFont(activeLang));
		leftTitle.add(appLbl);

		String accText = currentAccount.isLoggedIn()
			? currentAccount.getCharacterName() + " • " + currentAccount.getAccountMode().getDisplayName()
			: t("app.subtitle");
		JLabel accLbl = new JLabel(accText);
		accLbl.setForeground(currentAccount.isLoggedIn() ? Theme.CYAN_ACCENT : Theme.TEXT_MUTED);
		accLbl.setFont(Theme.tinyFont(activeLang));
		leftTitle.add(accLbl);

		JPanel iconBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 2, 0));
		iconBtns.setOpaque(false);
		iconBtns.add(createIconLinkBtn("/com/ck8/ironmanmoneymaking/config_icon.png", t("settings.btn_config"), () -> {
			if (onOpenPluginSettings != null)
			{
				onOpenPluginSettings.run();
			}
		}));
		iconBtns.add(createIconLinkBtn("/com/ck8/ironmanmoneymaking/github_icon.png", "GitHub", () -> LinkBrowser.browse(GITHUB_URL)));
		iconBtns.add(createIconLinkBtn("/com/ck8/ironmanmoneymaking/discord_icon.png", "Discord", () -> LinkBrowser.browse(DISCORD_URL)));

		titleRow.add(leftTitle, BorderLayout.CENTER);
		titleRow.add(iconBtns, BorderLayout.EAST);
		headerPanel.add(titleRow);

		// 7 language flags strip (matching Ironman Helper)
		JPanel flagsRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 3, 1));
		flagsRow.setBackground(Theme.BG_DARK);
		for (PluginLanguage lang : PluginLanguage.values())
		{
			JButton flagBtn = new JButton();
			BufferedImage img = ImageUtil.loadImageResource(MoneyMakingPanel.class, lang.getFlagResourcePath());
			if (img != null)
			{
				flagBtn.setIcon(new ImageIcon(ImageUtil.resizeImage(img, 18, 12)));
			}
			else
			{
				flagBtn.setText(lang.name());
			}
			flagBtn.setToolTipText(lang.getDisplayName());
			flagBtn.setPreferredSize(new Dimension(24, 18));
			flagBtn.setFocusPainted(false);
			flagBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
			flagBtn.setBackground(lang == activeLang ? Theme.TAB_ACTIVE : Theme.CARD_BG);
			flagBtn.setBorder(BorderFactory.createLineBorder(lang == activeLang ? Theme.GOLD_BRIGHT : Theme.BORDER_SUBTLE));
			flagBtn.addActionListener(e -> {
				this.activeLang = lang;
				if (onLanguageChanged != null)
				{
					onLanguageChanged.accept(lang);
				}
				rebuildAll();
			});
			flagsRow.add(flagBtn);
		}
		headerPanel.add(flagsRow);
	}

	private void rebuildNavTabs()
	{
		navGrid.removeAll();
		tabButtons.clear();

		// Row 1 (3 tabs): Home | Methods | Bank GP
		navGrid.add(createNavRow(Tab.DASHBOARD, Tab.METHODS, Tab.BANK));
		// Row 2 (3 tabs): Alchemy | Shops | Goals
		navGrid.add(createNavRow(Tab.ALCHEMY, Tab.SHOPS, Tab.GOALS));
		// Row 3 (2 tabs): Tracker | Unlocks
		navGrid.add(createNavRow(Tab.TRACKER, Tab.UNLOCKS));
		// Row 4 (2 tabs): Updates | About (Sobre)
		navGrid.add(createNavRow(Tab.SETTINGS, Tab.ABOUT));
	}

	private JPanel createNavRow(Tab... tabs)
	{
		JPanel row = new JPanel(new GridLayout(1, tabs.length, 2, 0));
		row.setBackground(Theme.BG_DARK);
		for (Tab tab : tabs)
		{
			JButton btn = UiWidgets.createTabButton(t(tab.i18nKey), tab == activeTab, activeLang);
			if (tab == Tab.ABOUT && tab == activeTab)
			{
				btn.setBackground(new Color(0, 125, 145));
				btn.setBorder(BorderFactory.createLineBorder(Theme.CYAN_ACCENT));
			}
			btn.addActionListener(e -> {
				activeTab = tab;
				openedGuideMethodId = null;
				rebuildNavTabs();
				rebuildActiveContent();
				revalidate();
				repaint();
			});
			tabButtons.put(tab, btn);
			row.add(btn);
		}
		return row;
	}

	private void rebuildActiveContent()
	{
		contentContainer.removeAll();
		switch (activeTab)
		{
			case DASHBOARD:
				buildDashboardView();
				break;
			case METHODS:
				buildMethodsView();
				break;
			case BANK:
				buildBankToGpView();
				break;
			case ALCHEMY:
				buildAlchemyView();
				break;
			case SHOPS:
				buildShopsView();
				break;
			case GOALS:
				buildGoalsView();
				break;
			case TRACKER:
				buildTrackerView();
				break;
			case UNLOCKS:
				buildUnlocksView();
				break;
			case SETTINGS:
				buildSettingsUpdateCenterView();
				break;
			case ABOUT:
				buildAboutView();
				break;
		}
	}

	// =========================================================================
	// 1. DASHBOARD
	// =========================================================================
	private void buildDashboardView()
	{
		if (!currentAccount.isLoggedIn())
		{
			JPanel notice = UiWidgets.createCard(Theme.AMBER_WARN);
			notice.add(UiWidgets.createWrapLabel(t("dash.no_login"), Theme.AMBER_WARN, false, activeLang));
			contentContainer.add(notice);
		}

		BankValuationService.BankValuationSummary bankSummary = bankValuationService.evaluate(
			currentAccount, config.natureRuneCostGp(), config.fireRuneCostGp());

		// Wealth summary card
		JPanel wealthCard = UiWidgets.createCard(Theme.BORDER_GOLD);
		wealthCard.add(UiWidgets.createMetricRow(t("dash.cash_stack"), GpFormatter.formatWithUnit(currentAccount.getLiquidCashStack()), Theme.GOLD_BRIGHT, activeLang));
		wealthCard.add(UiWidgets.createMetricRow(t("dash.potential_bank"), GpFormatter.formatWithUnit(bankSummary.getPotentialNetGp()), Theme.CYAN_ACCENT, activeLang));
		if (!bankSummary.isBankObserved())
		{
			wealthCard.add(UiWidgets.createWrapLabel(t("dash.open_bank_hint"), Theme.TEXT_MUTED, false, activeLang));
		}
		else if (!bankSummary.isBankFresh())
		{
			wealthCard.add(UiWidgets.createWrapLabel(t("bank.stale"), Theme.AMBER_WARN, false, activeLang));
		}
		contentContainer.add(wealthCard);

		// Top 5 Best Money Making Methods for this account (skills, quests, diaries, gear)
		List<MethodRecommendation> top5 = recommendationEngine.selectDashboardTop5(
			repository.getMethods(),
			currentAccount,
			RankingWeights.fromConfig(config),
			config.hideWildernessMethods()
		);
		contentContainer.add(UiWidgets.createSectionHeader(t("dash.top5_now"), activeLang));
		boolean orksInTop5 = false;
		for (int i = 0; i < top5.size(); i++)
		{
			MethodRecommendation rec = top5.get(i);
			if ("revenants_orks_mid".equals(rec.getMethod().getId()))
			{
				orksInTop5 = true;
			}
			contentContainer.add(buildMethodSummaryCard(rec, i == 0, i + 1));
		}

		// Safe Revenants — Orks (< Lv 30 Wildy) spotlight card on Dashboard (when Wilderness enabled & non-HCIM)
		if (!config.hideWildernessMethods() && !currentAccount.getAccountMode().isHardcore() && !orksInTop5)
		{
			repository.findMethodById("revenants_orks_mid").ifPresent(orksMethod -> {
				List<MethodRecommendation> orksEvalList = recommendationEngine.rankMethods(
					java.util.Collections.singletonList(orksMethod),
					currentAccount,
					SortMode.BEST_OVERALL,
					RankingWeights.fromConfig(config),
					false,
					null,
					""
				);
				if (!orksEvalList.isEmpty())
				{
					MethodRecommendation orksRec = orksEvalList.get(0);
					contentContainer.add(UiWidgets.createSectionHeader(t("dash.rev_orks_title"), activeLang));
					JPanel orksCard = UiWidgets.createCard(Theme.GREEN_OK);

					JPanel topRow = new JPanel(new BorderLayout(4, 0));
					topRow.setOpaque(false);
					JLabel sprite = createItemSpriteLabel(orksMethod.getIconItemId());
					if (sprite != null)
					{
						topRow.add(sprite, BorderLayout.WEST);
					}
					topRow.add(UiWidgets.createWrapLabel(methodName(orksMethod), Theme.GOLD_BRIGHT, true, activeLang), BorderLayout.CENTER);
					orksCard.add(topRow);

					orksCard.add(UiWidgets.createMetricRow(
						t("dash.rev_orks_badge"),
						GpFormatter.formatPerHour(orksRec.getProfit().getNetGp()),
						Theme.GREEN_OK, activeLang));
					orksCard.add(UiWidgets.createWrapLabel(t("dash.rev_orks_note"), Theme.TEXT_PRIMARY, false, activeLang));
					if (orksRec.getMatchedGear() != null && !orksRec.getMatchedGear().isEmpty())
					{
						orksCard.add(UiWidgets.createWrapLabel(
							t("reason.gear_detected") + " " + String.join(", ", orksRec.getMatchedGear()),
							Theme.CYAN_ACCENT, false, activeLang));
					}
					orksCard.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
					orksCard.addMouseListener(new MouseAdapter()
					{
						@Override
						public void mouseClicked(MouseEvent e)
						{
							openedGuideMethodId = orksMethod.getId();
							activeTab = Tab.METHODS;
							guideService.recordRecentMethod(orksMethod);
							rebuildNavTabs();
							rebuildActiveContent();
							revalidate();
							repaint();
						}
					});
					contentContainer.add(orksCard);
				}
			});
		}

		// Live session banner if active
		SessionRecord live = sessionTrackerService.getLiveSessionSnapshot();
		if (live != null && live.isActive())
		{
			JPanel liveCard = UiWidgets.createCard(Theme.GREEN_OK);
			liveCard.add(UiWidgets.createMetricRow(t("dash.live_session"), GpFormatter.formatPerHour(live.getObservedGpPerHour()), Theme.GREEN_OK, activeLang));
			liveCard.add(UiWidgets.createWrapLabel(live.getMethodName() + " • " + GpFormatter.formatDurationSeconds(live.getActiveDurationMs() / 1000L), Theme.TEXT_PRIMARY, false, activeLang));
			contentContainer.add(liveCard);
		}

		// Active GP Goal card
		GpGoal activeGoal = getOrDefaultGoal();
		GoalPlannerService.GoalPlanResult goalPlan = goalPlannerService.buildPlan(
			activeGoal, currentAccount, bankSummary, config.hideWildernessMethods());
		JPanel goalCard = UiWidgets.createCard(Theme.BORDER_SUBTLE);
		goalCard.add(UiWidgets.createMetricRow(t("dash.active_goal"), activeGoal.getTitle(), Theme.GOLD, activeLang));
		JProgressBar bar = new JProgressBar(0, 100);
		bar.setValue((int) Math.round(goalPlan.getLiquidProgressRatio() * 100));
		bar.setStringPainted(true);
		bar.setString(GpFormatter.formatCompact(goalPlan.getLiquidCashGp()) + " / " + GpFormatter.formatCompact(activeGoal.getTargetGp()));
		bar.setForeground(Theme.GOLD);
		bar.setBackground(Theme.HEADER_BG);
		goalCard.add(bar);
		contentContainer.add(goalCard);

		// Favorites & Recents
		LocalStorageService.CharacterProfileData profile = storageService.getActiveData();
		if (profile != null && !profile.getFavoriteMethodIds().isEmpty())
		{
			contentContainer.add(UiWidgets.createSectionHeader(t("dash.favorites"), activeLang));
			for (String favId : profile.getFavoriteMethodIds())
			{
				repository.findMethodById(favId).ifPresent(m -> addQuickJumpButton(m));
			}
		}

		// Wiki catalog status footer
		WikiSyncState sync = wikiSyncService.getState();
		JPanel wikiCard = UiWidgets.createCard(Theme.BORDER_SUBTLE);
		wikiCard.add(UiWidgets.createMetricRow(t("dash.wiki_status"), "v" + sync.getLocalCatalogVersion(), Theme.CYAN_ACCENT, activeLang));
		wikiCard.add(UiWidgets.createWrapLabel("Rev #" + sync.getLocalWikiRevision() + " • " + sync.getTotalMethods() + " " + t("wiki.methods_word") + " • " + syncStatusLabel(sync.getStatus()), Theme.TEXT_MUTED, false, activeLang));
		contentContainer.add(wikiCard);
	}

	// =========================================================================
	// 2. METHODS (Includes Interactive Guides + Revenants + Wilderness + Sailing)
	// =========================================================================
	private void buildMethodsView()
	{
		if (openedGuideMethodId != null)
		{
			Optional<MoneyMakingMethod> opt = repository.findMethodById(openedGuideMethodId);
			if (opt.isPresent())
			{
				buildFullInteractiveGuideView(opt.get());
				return;
			}
		}

		// Search & Sort controls
		JPanel controls = UiWidgets.createCard(Theme.BORDER_SUBTLE);
		JTextField searchField = new JTextField(methodSearchQuery);
		searchField.setToolTipText(t("methods.search_placeholder"));
		searchField.setBackground(Theme.HEADER_BG);
		searchField.setForeground(Theme.TEXT_PRIMARY);
		searchField.setCaretColor(Theme.GOLD);
		searchField.getDocument().addDocumentListener(new DocumentListener()
		{
			private void update()
			{
				methodSearchQuery = searchField.getText();
				SwingUtilities.invokeLater(() -> {
					rebuildActiveContent();
					revalidate();
					repaint();
				});
			}
			@Override public void insertUpdate(DocumentEvent e) { update(); }
			@Override public void removeUpdate(DocumentEvent e) { update(); }
			@Override public void changedUpdate(DocumentEvent e) { update(); }
		});
		controls.add(searchField);

		JComboBox<SortMode> sortBox = new JComboBox<>(SortMode.values());
		sortBox.setSelectedItem(selectedSortMode);
		sortBox.setRenderer(new DefaultListCellRenderer()
		{
			@Override
			public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus)
			{
				super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
				if (value instanceof SortMode)
				{
					setText(sortModeLabel((SortMode) value));
				}
				return this;
			}
		});
		sortBox.addActionListener(e -> {
			selectedSortMode = (SortMode) sortBox.getSelectedItem();
			rebuildActiveContent();
			revalidate();
			repaint();
		});
		controls.add(sortBox);

		// Quick category strip highlighting Revenants, Wilderness, Sailing, Early/Mid/Late/Endgame
		JPanel catGrid = new JPanel(new GridLayout(0, 3, 2, 2));
		catGrid.setOpaque(false);
		addCategoryPill(catGrid, null, t("methods.all"));
		addCategoryPill(catGrid, MethodCategory.EARLY_GAME, t("cat.early"));
		addCategoryPill(catGrid, MethodCategory.MID_GAME, t("cat.mid"));
		addCategoryPill(catGrid, MethodCategory.LATE_GAME, t("cat.late"));
		addCategoryPill(catGrid, MethodCategory.ENDGAME, t("cat.endgame"));
		addCategoryPill(catGrid, MethodCategory.REVENANTS, "Revenants");
		addCategoryPill(catGrid, MethodCategory.WILDERNESS, "Wilderness");
		addCategoryPill(catGrid, MethodCategory.SAILING, "Sailing");
		addCategoryPill(catGrid, MethodCategory.PASSIVE, t("cat.passive"));
		addCategoryPill(catGrid, MethodCategory.ONE_TIME, t("cat.one_time"));
		addCategoryPill(catGrid, MethodCategory.PVM, "PvM");
		addCategoryPill(catGrid, MethodCategory.SKILLING, "Skilling");
		controls.add(catGrid);
		contentContainer.add(controls);

		// Embedded Specialized Modules when user picks Revenants, Wilderness, or Sailing!
		if (selectedCategory == MethodCategory.REVENANTS)
		{
			buildRevenantsModuleSection();
		}
		else if (selectedCategory == MethodCategory.WILDERNESS)
		{
			buildWildernessModuleSection();
		}
		else if (selectedCategory == MethodCategory.SAILING)
		{
			buildSailingModuleSection();
		}

		// Ranked methods list
		List<MethodRecommendation> ranked = recommendationEngine.rankMethods(
			repository.getMethods(),
			currentAccount,
			selectedSortMode,
			RankingWeights.fromConfig(config),
			config.hideWildernessMethods(),
			selectedCategory,
			methodSearchQuery
		);

		contentContainer.add(UiWidgets.createSectionHeader(t("tab.methods") + " (" + ranked.size() + ")", activeLang));
		for (MethodRecommendation rec : ranked)
		{
			contentContainer.add(buildMethodSummaryCard(rec, false));
		}
	}

	private void addCategoryPill(JPanel parent, MethodCategory cat, String label)
	{
		boolean active = (cat == selectedCategory);
		JButton btn = UiWidgets.createTabButton(label, active, activeLang);
		btn.addActionListener(e -> {
			selectedCategory = cat;
			rebuildActiveContent();
			revalidate();
			repaint();
		});
		parent.add(btn);
	}

	private JPanel buildMethodSummaryCard(MethodRecommendation rec, boolean expandedReasons)
	{
		return buildMethodSummaryCard(rec, expandedReasons, 0);
	}

	private JPanel buildMethodSummaryCard(MethodRecommendation rec, boolean expandedReasons, int rankNumber)
	{
		MoneyMakingMethod m = rec.getMethod();
		RequirementEvaluation eval = rec.getEvaluation();
		ProfitBreakdown p = rec.getProfit();

		Color cardBorder = rankNumber == 1
			? Theme.BORDER_GOLD
			: (m.isWilderness() ? Theme.WILDERNESS_RED : Theme.BORDER_SUBTLE);
		JPanel card = UiWidgets.createCard(cardBorder);
		JPanel topRow = new JPanel(new BorderLayout(4, 0));
		topRow.setOpaque(false);

		JLabel iconLabel = createItemSpriteLabel(m.getIconItemId());
		if (iconLabel != null)
		{
			topRow.add(iconLabel, BorderLayout.WEST);
		}

		String displayTitle = rankNumber > 0 ? ("#" + rankNumber + " " + methodName(m)) : methodName(m);
		JLabel titleLbl = UiWidgets.createWrapLabel(displayTitle, rankNumber == 1 ? Theme.GOLD_BRIGHT : Theme.GOLD, true, activeLang);
		topRow.add(titleLbl, BorderLayout.CENTER);
		card.add(topRow);

		String rateStr;
		if (m.isOneTime())
		{
			rateStr = GpFormatter.formatWithUnit(p.getGpPerExecution()) + " (1x)";
		}
		else if (m.isPassiveOrDaily())
		{
			rateStr = GpFormatter.formatWithUnit(p.getGpPerDay()) + t("unit.per_day");
		}
		else
		{
			rateStr = GpFormatter.formatPerHour(p.getNetGp());
		}

		card.add(UiWidgets.createMetricRow(
			statusLabel(eval.getStatus()),
			rateStr,
			UiWidgets.statusColor(eval.getStatus()),
			activeLang
		));

		String meta = categoryLabel(m.getPrimaryCategory()) + " • " + intensityLabel(m.getIntensity())
			+ " • " + riskLabel(m.getRisk()) + " • " + t("methods.score") + " " + rec.getScore();
		card.add(UiWidgets.createWrapLabel(meta, Theme.TEXT_MUTED, false, activeLang));

		if (!expandedReasons && rec.getMatchedGear() != null && !rec.getMatchedGear().isEmpty())
		{
			card.add(UiWidgets.createWrapLabel(
				t("reason.gear_detected") + " " + String.join(", ", rec.getMatchedGear()),
				Theme.CYAN_ACCENT, false, activeLang));
		}

		if (config.showGeReferenceValues() && p.getGeReferenceGp() > 0)
		{
			card.add(UiWidgets.createWrapLabel(
				GpFormatter.formatPerHour(p.getGeReferenceGp()) + " (" + t("ge.disclaimer") + ")",
				Theme.AMBER_WARN, false, activeLang));
		}

		if (expandedReasons)
		{
			for (String reason : buildLocalizedReasons(rec))
			{
				card.add(UiWidgets.createWrapLabel("• " + reason, Theme.TEXT_PRIMARY, false, activeLang));
			}
		}

		card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		card.addMouseListener(new MouseAdapter()
		{
			@Override
			public void mouseClicked(MouseEvent e)
			{
				openedGuideMethodId = m.getId();
				activeTab = Tab.METHODS;
				guideService.recordRecentMethod(m);
				rebuildNavTabs();
				rebuildActiveContent();
				revalidate();
				repaint();
			}
		});
		return card;
	}

	private void buildFullInteractiveGuideView(MoneyMakingMethod m)
	{
		JButton backBtn = UiWidgets.createButton("← " + t("methods.guide_back"), Theme.TAB_INACTIVE, activeLang);
		backBtn.addActionListener(e -> {
			openedGuideMethodId = null;
			rebuildActiveContent();
			revalidate();
			repaint();
		});
		contentContainer.add(backBtn);

		ProfitBreakdown p = profitCalculator.calculateMethodProfit(m);
		JPanel header = UiWidgets.createCard(Theme.BORDER_GOLD);
		header.add(UiWidgets.createWrapLabel(methodName(m), Theme.GOLD_BRIGHT, true, activeLang));
		header.add(UiWidgets.createWrapLabel(methodDesc(m), Theme.TEXT_PRIMARY, false, activeLang));
		if (m.isOneTime())
		{
			header.add(UiWidgets.createMetricRow(t("guide.one_time_reward"), GpFormatter.formatWithUnit(p.getGpPerExecution()), Theme.GOLD, activeLang));
			JCheckBox doneBox = new JCheckBox(t("guide.mark_completed"), guideService.isOneTimeCompleted(m.getId()));
			doneBox.setOpaque(false);
			doneBox.setForeground(Theme.GREEN_OK);
			doneBox.addActionListener(e -> guideService.setOneTimeCompleted(m.getId(), doneBox.isSelected()));
			header.add(doneBox);
		}
		else if (m.isPassiveOrDaily())
		{
			header.add(UiWidgets.createMetricRow(t("guide.frequency"), methodFreq(m), Theme.CYAN_ACCENT, activeLang));
			header.add(UiWidgets.createMetricRow(t("guide.per_day"), GpFormatter.formatWithUnit(p.getGpPerDay()), Theme.GOLD, activeLang));
		}
		else
		{
			header.add(UiWidgets.createMetricRow(t("guide.real_net"), GpFormatter.formatPerHour(p.getNetGp()), Theme.GREEN_OK, activeLang));
			header.add(UiWidgets.createMetricRow(t("guide.raw_alch_shop"),
				GpFormatter.formatCompact(p.getRawGp()) + " / " + GpFormatter.formatCompact(p.getHighAlchGp()) + " / " + GpFormatter.formatCompact(p.getNpcShopGp()),
				Theme.TEXT_PRIMARY, activeLang));
			header.add(UiWidgets.createMetricRow(t("guide.effective_costs"), GpFormatter.formatPerHour(p.getEffectiveCostsGp()), Theme.RED_LOCKED, activeLang));
			header.add(UiWidgets.createMetricRow(t("guide.immediate_sustainable"),
				GpFormatter.formatCompact(p.getImmediateGpPerHour()) + " / " + GpFormatter.formatCompact(p.getSustainableGpPerHour()),
				Theme.CYAN_ACCENT, activeLang));
		}

		JPanel actionBtns = new JPanel(new GridLayout(1, 3, 2, 0));
		actionBtns.setOpaque(false);
		JButton wikiBtn = UiWidgets.createButton(t("methods.btn_wiki"), Theme.BTN_INFO, activeLang);
		wikiBtn.addActionListener(e -> LinkBrowser.browse(m.getPrimarySourceUrl()));
		JButton favBtn = UiWidgets.createButton(guideService.isFavorite(m.getId()) ? "★" : "☆", Theme.TAB_ACTIVE, activeLang);
		favBtn.addActionListener(e -> {
			guideService.toggleFavorite(m.getId());
			rebuildActiveContent();
			revalidate();
			repaint();
		});
		JButton trackBtn = UiWidgets.createButton(t("methods.btn_start_session"), Theme.BTN_PRIMARY, activeLang);
		trackBtn.addActionListener(e -> {
			sessionTrackerService.startSession(m);
			activeTab = Tab.TRACKER;
			rebuildNavTabs();
			rebuildActiveContent();
			revalidate();
			repaint();
		});
		actionBtns.add(wikiBtn);
		actionBtns.add(favBtn);
		actionBtns.add(trackBtn);
		header.add(actionBtns);
		contentContainer.add(header);

		// Preparation checklist
		if (m.getPreparationSteps() != null && !m.getPreparationSteps().isEmpty())
		{
			JPanel prepCard = UiWidgets.createCard(Theme.BORDER_SUBTLE);
			prepCard.add(UiWidgets.createSectionHeader(t("methods.guide_prep"), activeLang));
			for (int i = 0; i < m.getPreparationSteps().size(); i++)
			{
				String key = "prep_" + i;
				String step = methodPrepStep(m, i, m.getPreparationSteps().get(i));
				JCheckBox cb = new JCheckBox(UiWidgets.toHtml(step), guideService.isStepChecked(m.getId(), key));
				cb.setOpaque(false);
				cb.setForeground(Theme.TEXT_PRIMARY);
				cb.setFont(Theme.regularFont(activeLang));
				cb.addActionListener(e -> guideService.setStepChecked(m.getId(), key, cb.isSelected()));
				prepCard.add(cb);
			}
			contentContainer.add(prepCard);
		}

		// Manual execution steps
		if (m.getExecutionSteps() != null && !m.getExecutionSteps().isEmpty())
		{
			JPanel execCard = UiWidgets.createCard(Theme.BORDER_SUBTLE);
			execCard.add(UiWidgets.createSectionHeader(t("methods.guide_steps"), activeLang));
			for (int i = 0; i < m.getExecutionSteps().size(); i++)
			{
				String key = "exec_" + i;
				String step = (i + 1) + ". " + methodExecStep(m, i, m.getExecutionSteps().get(i));
				JCheckBox cb = new JCheckBox(UiWidgets.toHtml(step), guideService.isStepChecked(m.getId(), key));
				cb.setOpaque(false);
				cb.setForeground(Theme.TEXT_PRIMARY);
				cb.setFont(Theme.regularFont(activeLang));
				cb.addActionListener(e -> guideService.setStepChecked(m.getId(), key, cb.isSelected()));
				execCard.add(cb);
			}
			contentContainer.add(execCard);
		}

		// Limitations & source metadata
		if (m.getLimitations() != null && !m.getLimitations().isEmpty())
		{
			JPanel limCard = UiWidgets.createCard(Theme.AMBER_WARN);
			limCard.add(UiWidgets.createSectionHeader(t("methods.guide_limits"), activeLang));
			for (int i = 0; i < m.getLimitations().size(); i++)
			{
				String lim = methodLimitation(m, i, m.getLimitations().get(i));
				limCard.add(UiWidgets.createWrapLabel("• " + lim, Theme.AMBER_WARN, false, activeLang));
			}
			contentContainer.add(limCard);
		}
	}

	private void buildRevenantsModuleSection()
	{
		JPanel revControls = UiWidgets.createCard(Theme.BORDER_GOLD);
		revControls.add(UiWidgets.createSectionHeader(t("methods.rev_title"), activeLang));

		JCheckBox skullCb = new JCheckBox(t("methods.rev_skulled"), revSkulled);
		skullCb.setOpaque(false);
		skullCb.setForeground(Theme.TEXT_PRIMARY);
		skullCb.addActionListener(e -> {
			revSkulled = skullCb.isSelected();
			rebuildActiveContent();
			revalidate();
			repaint();
		});
		revControls.add(skullCb);

		JCheckBox taskCb = new JCheckBox(t("methods.rev_task"), revOnTask);
		taskCb.setOpaque(false);
		taskCb.setForeground(Theme.TEXT_PRIMARY);
		taskCb.addActionListener(e -> {
			revOnTask = taskCb.isSelected();
			rebuildActiveContent();
			revalidate();
			repaint();
		});
		revControls.add(taskCb);

		JCheckBox traderCb = new JCheckBox(t("methods.rev_trader"), revUseEmblemTrader);
		traderCb.setOpaque(false);
		traderCb.setForeground(Theme.TEXT_PRIMARY);
		traderCb.addActionListener(e -> {
			revUseEmblemTrader = traderCb.isSelected();
			rebuildActiveContent();
			revalidate();
			repaint();
		});
		revControls.add(traderCb);
		contentContainer.add(revControls);

		// Ancient Artefacts holdings audit
		RevenantProfitCalculator.ArtefactHoldingsSummary holdings = revenantCalculator.auditOwnedArtefacts(currentAccount);
		JPanel artCard = UiWidgets.createCard(Theme.BORDER_SUBTLE);
		artCard.add(UiWidgets.createSectionHeader(t("methods.rev_artefacts"), activeLang));
		artCard.add(UiWidgets.createMetricRow("Emblem Trader (BH)", GpFormatter.formatWithUnit(holdings.getTotalPotentialEmblemTraderGp()), Theme.GOLD_BRIGHT, activeLang));
		artCard.add(UiWidgets.createMetricRow(t("rev.safe_ha"), GpFormatter.formatWithUnit(holdings.getTotalSafeHighAlchGp()), Theme.CYAN_ACCENT, activeLang));
		artCard.add(UiWidgets.createMetricRow(t("rev.chisel_yield"), holdings.getTotalChiselEther() + " ether", Theme.TEXT_MUTED, activeLang));
		contentContainer.add(artCard);

		// Compare all 11 Revenants — highlight Revenant Ork (< Lv 30 Safe Meta) right at the top!
		List<RevenantCalculationResult> comparisons = revenantCalculator.compareAllRevenants(
			currentAccount, revSkulled, revOnTask, revUseEmblemTrader, 0L);

		for (RevenantCalculationResult r : comparisons)
		{
			if ("revenant_ork".equals(r.getRevenant().getId()))
			{
				JPanel orkSpotlight = UiWidgets.createCard(Theme.GREEN_OK);
				orkSpotlight.add(UiWidgets.createWrapLabel(t("rev.orks_highlight_title"), Theme.GREEN_OK, true, activeLang));
				orkSpotlight.add(UiWidgets.createMetricRow(t("rev.expected_net"), GpFormatter.formatPerHour(r.getNetExpectedIncludingRaresGpPerHour()), Theme.GOLD_BRIGHT, activeLang));
				orkSpotlight.add(UiWidgets.createMetricRow(t("rev.common_net"), GpFormatter.formatPerHour(r.getNetReliableGpPerHour()), Theme.GREEN_OK, activeLang));
				orkSpotlight.add(UiWidgets.createMetricRow(t("rev.rare_ev"), GpFormatter.formatPerHour(r.getRareArtefactEvPerHour()), Theme.AMBER_WARN, activeLang));
				orkSpotlight.add(UiWidgets.createWrapLabel(
					r.getKillsPerHour() + " kills/hr • Wildy " + r.getRevenant().getMinWildernessLevel() + "-" + r.getRevenant().getMaxWildernessLevel()
						+ " • " + t("rev.weapon_hr") + ": " + GpFormatter.formatPercent(r.getChanceAtLeastOneWeaponInHour()),
					Theme.CYAN_ACCENT, false, activeLang));
				orkSpotlight.add(UiWidgets.createWrapLabel(t("rev.orks_highlight_note"), Theme.TEXT_PRIMARY, false, activeLang));
				JButton guideBtn = UiWidgets.createButton(t("rev.orks_open_guide"), Theme.BTN_PRIMARY, activeLang);
				guideBtn.addActionListener(e -> {
					openedGuideMethodId = "revenants_orks_mid";
					rebuildActiveContent();
					revalidate();
					repaint();
				});
				orkSpotlight.add(guideBtn);
				contentContainer.add(orkSpotlight);
				break;
			}
		}

		for (RevenantCalculationResult r : comparisons)
		{
			JPanel rc = UiWidgets.createCard(Theme.BORDER_SUBTLE);
			rc.add(UiWidgets.createTitledValueBlock(
				r.getRevenant().getName() + " (Lv " + r.getRevenant().getCombatLevel() + ")",
				Theme.GOLD_BRIGHT,
				t("rev.expected_net"),
				GpFormatter.formatPerHour(r.getNetExpectedIncludingRaresGpPerHour()),
				Theme.GOLD_BRIGHT, activeLang));
			rc.add(UiWidgets.createMetricRow(t("rev.common_net"), GpFormatter.formatPerHour(r.getNetReliableGpPerHour()), Theme.GREEN_OK, activeLang));
			rc.add(UiWidgets.createMetricRow(t("rev.rare_ev"), GpFormatter.formatPerHour(r.getRareArtefactEvPerHour()), Theme.AMBER_WARN, activeLang));
			rc.add(UiWidgets.createWrapLabel(
				r.getKillsPerHour() + " kills/hr • Wildy " + r.getRevenant().getMinWildernessLevel() + "-" + r.getRevenant().getMaxWildernessLevel()
					+ "\n" + t("rev.weapon_hr") + ": " + GpFormatter.formatPercent(r.getChanceAtLeastOneWeaponInHour()),
				Theme.TEXT_MUTED, false, activeLang));
			contentContainer.add(rc);
		}
	}

	private void buildWildernessModuleSection()
	{
		JPanel wildCard = UiWidgets.createCard(Theme.WILDERNESS_RED);
		wildCard.add(UiWidgets.createSectionHeader(t("methods.wild_title"), activeLang));
		if (currentAccount.getAccountMode().isHardcore())
		{
			wildCard.add(UiWidgets.createWrapLabel(t("methods.wild_hcim_warn"), Theme.RED_LOCKED, true, activeLang));
		}

		JPanel spinnerRow = new JPanel(new BorderLayout(4, 0));
		spinnerRow.setOpaque(false);
		JLabel lbl = new JLabel(t("methods.wild_deaths_hr"));
		lbl.setForeground(Theme.TEXT_PRIMARY);
		lbl.setFont(Theme.regularFont(activeLang));
		JSpinner deathsSpinner = new JSpinner(new SpinnerNumberModel(wildExpectedDeathsPerHour, 0.0, 5.0, 0.25));
		deathsSpinner.addChangeListener(e -> {
			wildExpectedDeathsPerHour = ((Number) deathsSpinner.getValue()).doubleValue();
			rebuildActiveContent();
			revalidate();
			repaint();
		});
		spinnerRow.add(lbl, BorderLayout.CENTER);
		spinnerRow.add(deathsSpinner, BorderLayout.EAST);
		wildCard.add(spinnerRow);
		contentContainer.add(wildCard);

		for (WildernessMethodInfo wi : repository.getWildernessMethods())
		{
			WildernessRiskScenario scenario = WildernessRiskScenario.builder()
				.gearReplacementCostGp(wi.getTypicalRiskGearGp())
				.entryFeeGp(wi.getEntryFeeGp())
				.averageLootCarriedBeforeBankingGp(150_000L)
				.expectedDeathsPerHour(wildExpectedDeathsPerHour)
				.replacementTimeMinutesPerDeath(5.0)
				.build();
			WildernessRiskAssessment assessment = wildernessCalculator.assess(wi, scenario, currentAccount.getAccountMode());

			JPanel card = UiWidgets.createCard(Theme.BORDER_SUBTLE);
			card.add(UiWidgets.createTitledValueBlock(
				wi.getName(),
				Theme.GOLD_BRIGHT,
				t("wild.risk_net"),
				GpFormatter.formatPerHour(assessment.getNetRiskAdjustedGpPerHour()),
				assessment.getNetRiskAdjustedGpPerHour() > 0 ? Theme.GOLD : Theme.RED_LOCKED, activeLang));
			card.add(UiWidgets.createWrapLabel(t("wild.safe_alt") + ": " + assessment.getBestSafeAlternativeName()
				+ " (" + GpFormatter.formatPerHour(assessment.getBestSafeAlternativeGpPerHour()) + ")",
				Theme.GREEN_OK, false, activeLang));
			card.add(UiWidgets.createWrapLabel(
				"Wildy " + wi.getMinWildernessLevel() + "-" + wi.getMaxWildernessLevel() + " (" + wildZoneLabel(wi.getCombatZoneType()) + ")\n"
					+ t("wild.loss_hr") + ": " + GpFormatter.formatWithUnit(assessment.getExpectedDeathLossPerHour()),
				Theme.TEXT_MUTED, false, activeLang));
			contentContainer.add(card);
		}
	}

	private void buildSailingModuleSection()
	{
		contentContainer.add(UiWidgets.createSectionHeader(t("methods.sailing_title"), activeLang));
		List<SailingMoneyMakingService.SailingEvaluation> evals = sailingService.evaluateForAccount(currentAccount);
		for (SailingMoneyMakingService.SailingEvaluation ev : evals)
		{
			JPanel card = UiWidgets.createCard(ev.isUnlocked() ? Theme.BORDER_GOLD : Theme.BORDER_SUBTLE);
			card.add(UiWidgets.createTitledValueBlock(
				"Lv " + ev.getInfo().getRequiredSailingLevel() + " " + ev.getInfo().getName(),
				Theme.GOLD_BRIGHT,
				sailingStatusLabel(ev),
				GpFormatter.formatPerHour(ev.getSpendableNetGpPerHour()),
				ev.getSpendableNetGpPerHour() > 0 ? Theme.GOLD_BRIGHT : Theme.TEXT_MUTED, activeLang));
			card.add(UiWidgets.createMetricRow(t("sailing.supplies_hr"),
				GpFormatter.formatCompact(ev.getNonMonetaryResourceValuePerHour()) + " GP",
				ev.isUnlocked() ? Theme.GREEN_OK : Theme.AMBER_WARN, activeLang));
			card.add(UiWidgets.createWrapLabel(ev.getInfo().getBoatTierRequired() + " • " + sailingNotes(ev.getInfo().getId(), ev.getInfo().getNotes()), Theme.TEXT_MUTED, false, activeLang));
			contentContainer.add(card);
		}
	}

	// =========================================================================
	// 3. BANK TO GP
	// =========================================================================
	private void buildBankToGpView()
	{
		BankValuationService.BankValuationSummary summary = bankValuationService.evaluate(
			currentAccount, config.natureRuneCostGp(), config.fireRuneCostGp());

		JPanel top = UiWidgets.createCard(Theme.BORDER_GOLD);
		top.add(UiWidgets.createSectionHeader(t("bank.title"), activeLang));
		String bankTs = "Never".equals(summary.getBankObservedTimestamp()) ? t("bank.never") : summary.getBankObservedTimestamp();
		top.add(UiWidgets.createWrapLabel(
			!summary.isBankObserved() ? t("bank.unscanned")
				: (summary.isBankFresh() ? t("bank.fresh") : t("bank.stale")) + " (" + bankTs + ")",
			summary.isBankFresh() ? Theme.GREEN_OK : Theme.AMBER_WARN, false, activeLang));
		top.add(UiWidgets.createMetricRow(t("bank.liquid"), GpFormatter.formatWithUnit(summary.getLiquidCashStackGp()), Theme.GOLD_BRIGHT, activeLang));
		top.add(UiWidgets.createMetricRow(t("bank.potential_gross"), GpFormatter.formatWithUnit(summary.getPotentialGrossGp()), Theme.TEXT_PRIMARY, activeLang));
		top.add(UiWidgets.createMetricRow(t("bank.conversion_costs"), GpFormatter.formatWithUnit(summary.getTotalConversionCostsGp()), Theme.RED_LOCKED, activeLang));
		top.add(UiWidgets.createMetricRow(t("bank.potential_net"), GpFormatter.formatWithUnit(summary.getPotentialNetGp()), Theme.CYAN_ACCENT, activeLang));
		top.add(UiWidgets.createMetricRow(t("bank.est_time"), GpFormatter.formatDurationMinutes(summary.getTotalEstimatedConversionMinutes()), Theme.TEXT_MUTED, activeLang));
		top.add(UiWidgets.createWrapLabel(t("bank.disclaimer"), Theme.AMBER_WARN, false, activeLang));
		contentContainer.add(top);

		int shown = 0;
		for (BankValuationService.BankItemValuation itemVal : summary.getItems())
		{
			if (shown++ >= 30)
			{
				break;
			}
			JPanel ic = UiWidgets.createCard(Theme.BORDER_SUBTLE);
			ic.add(UiWidgets.createTitledValueBlock(
				itemVal.getItem().getName() + " x" + itemVal.getOwnedQuantity(),
				Theme.GOLD_BRIGHT,
				routeLabel(itemVal.getRecommendedRoute()),
				GpFormatter.formatWithUnit(itemVal.getPotentialNetGp()),
				itemVal.getPotentialNetGp() > 0 ? Theme.GOLD : Theme.TEXT_MUTED, activeLang));
			ic.add(UiWidgets.createWrapLabel(
				t("bank.reserved") + ": " + itemVal.getReservedQuantity() + " • " + t("bank.surplus") + ": " + itemVal.getSurplusQuantity(),
				Theme.CYAN_ACCENT, false, activeLang));
			if (itemVal.getMissingRequirementNote() != null && !itemVal.getMissingRequirementNote().isEmpty())
			{
				ic.add(UiWidgets.createWrapLabel(localizeBankNote(itemVal), Theme.AMBER_WARN, false, activeLang));
			}
			JButton resBtn = UiWidgets.createButton(t("bank.set_reserve"), Theme.TAB_INACTIVE, activeLang);
			resBtn.addActionListener(e -> {
				String input = JOptionPane.showInputDialog(this, t("bank.reserve_prompt") + " " + itemVal.getItem().getName() + ":", itemVal.getReservedQuantity());
				if (input != null)
				{
					try
					{
						protectionService.setCustomReserve(itemVal.getItem().getItemId(), Math.max(0, Integer.parseInt(input.trim())));
						rebuildActiveContent();
						revalidate();
						repaint();
					}
					catch (NumberFormatException ignored)
					{
					}
				}
			});
			ic.add(resBtn);
			contentContainer.add(ic);
		}
	}

	// =========================================================================
	// 4. SMART ALCHEMY
	// =========================================================================
	private void buildAlchemyView()
	{
		AlchemyCalculator.RuneCostProfile runeProfile = alchemyCalculator.detectRuneCostProfile(
			currentAccount, config.natureRuneCostGp(), config.fireRuneCostGp());
		List<AlchemyCalculator.AlchemyItemAnalysis> list = alchemyCalculator.analyzeObservedItems(
			currentAccount, config.natureRuneCostGp(), config.fireRuneCostGp());

		long totalNet = 0L;
		int totalNats = 0;
		int totalFires = 0;
		double totalMins = 0.0;
		for (AlchemyCalculator.AlchemyItemAnalysis a : list)
		{
			if (a.getNetRevenueGp() > 0)
			{
				totalNet += a.getNetRevenueGp();
				totalNats += a.getNatureRunesNeeded();
				totalFires += a.getFireRunesNeeded();
				totalMins += a.getEstimatedMinutes();
			}
		}

		JPanel summary = UiWidgets.createCard(Theme.BORDER_GOLD);
		summary.add(UiWidgets.createSectionHeader(t("alchemy.title"), activeLang));
		String staffSummary = "None (using runes)".equals(runeProfile.getDetectedEquipmentSummary())
			? t("alchemy.staff_none")
			: runeProfile.getDetectedEquipmentSummary();
		summary.add(UiWidgets.createWrapLabel(t("alchemy.staff_detected") + " " + staffSummary, Theme.CYAN_ACCENT, false, activeLang));
		summary.add(UiWidgets.createMetricRow(t("alchemy.cost_cast"), runeProfile.getEffectiveCostPerCastGp() + " GP", Theme.TEXT_PRIMARY, activeLang));
		summary.add(UiWidgets.createMetricRow(t("alchemy.total_net"), GpFormatter.formatWithUnit(totalNet), Theme.GOLD_BRIGHT, activeLang));
		summary.add(UiWidgets.createMetricRow(t("alchemy.nature_needed"), String.valueOf(totalNats), Theme.GREEN_OK, activeLang));
		summary.add(UiWidgets.createMetricRow(t("alchemy.fire_needed"), String.valueOf(totalFires), Theme.AMBER_WARN, activeLang));
		summary.add(UiWidgets.createMetricRow(t("alchemy.est_time"), GpFormatter.formatDurationMinutes(totalMins), Theme.TEXT_MUTED, activeLang));
		summary.add(UiWidgets.createWrapLabel(t("alchemy.manual_note"), Theme.TEXT_MUTED, false, activeLang));
		contentContainer.add(summary);

		for (AlchemyCalculator.AlchemyItemAnalysis a : list)
		{
			JPanel card = UiWidgets.createCard(a.isProtectedItem() ? Theme.AMBER_WARN : Theme.BORDER_SUBTLE);
			card.add(UiWidgets.createTitledValueBlock(
				a.getItem().getName(),
				Theme.GOLD_BRIGHT,
				"x" + a.getSurplusQuantity() + "/" + a.getOwnedQuantity() + " " + t("alchemy.surplus_tag"),
				GpFormatter.formatWithUnit(a.getNetRevenueGp()),
				a.getNetRevenueGp() > 0 ? Theme.GREEN_OK : Theme.RED_LOCKED, activeLang));
			String shopDisplay = "None".equals(a.getBestShopName()) ? t("common.none") : a.getBestShopName();
			card.add(UiWidgets.createWrapLabel(
				"HA: " + GpFormatter.formatExact(a.getHighAlchUnitGp()) + " • " + GpFormatter.formatDurationMinutes(a.getEstimatedMinutes())
					+ "\n" + t("alchemy.best_shop") + ": " + shopDisplay + " (" + a.getBestShopFirstUnitGp() + " GP)",
				Theme.TEXT_MUTED, false, activeLang));
			if (a.getWarningMessage() != null && !a.getWarningMessage().isEmpty())
			{
				card.add(UiWidgets.createWrapLabel("⚠ " + protectedWarn(a.getItem().getItemId(), a.getWarningMessage()), Theme.AMBER_WARN, false, activeLang));
			}
			contentContainer.add(card);
		}
	}

	// =========================================================================
	// 5. NPC SHOP INTELLIGENCE
	// =========================================================================
	private void buildShopsView()
	{
		List<CatalogItem> items = repository.getItems();
		if (items.isEmpty())
		{
			return;
		}
		if (shopSelectedItemIndex >= items.size())
		{
			shopSelectedItemIndex = 0;
		}

		JPanel ctrl = UiWidgets.createCard(Theme.BORDER_GOLD);
		ctrl.add(UiWidgets.createSectionHeader(t("shops.title"), activeLang));

		String[] itemNames = items.stream().map(CatalogItem::getName).toArray(String[]::new);
		JComboBox<String> itemBox = new JComboBox<>(itemNames);
		itemBox.setSelectedIndex(shopSelectedItemIndex);
		itemBox.addActionListener(e -> {
			shopSelectedItemIndex = itemBox.getSelectedIndex();
			rebuildActiveContent();
			revalidate();
			repaint();
		});
		ctrl.add(itemBox);

		JPanel spinGrid = new JPanel(new GridLayout(2, 2, 4, 2));
		spinGrid.setOpaque(false);
		spinGrid.add(UiWidgets.createWrapLabel(t("shops.qty_label"), Theme.TEXT_MUTED, false, activeLang));
		JSpinner qtySpin = new JSpinner(new SpinnerNumberModel(shopQuantity, 1, 10000, 10));
		qtySpin.addChangeListener(e -> {
			shopQuantity = ((Number) qtySpin.getValue()).intValue();
			rebuildActiveContent();
			revalidate();
			repaint();
		});
		spinGrid.add(qtySpin);

		spinGrid.add(UiWidgets.createWrapLabel(t("shops.overstock_label"), Theme.TEXT_MUTED, false, activeLang));
		JSpinner overSpin = new JSpinner(new SpinnerNumberModel(shopInitialOverstock, 0, 500, 1));
		overSpin.addChangeListener(e -> {
			shopInitialOverstock = ((Number) overSpin.getValue()).intValue();
			rebuildActiveContent();
			revalidate();
			repaint();
		});
		spinGrid.add(overSpin);
		ctrl.add(spinGrid);
		contentContainer.add(ctrl);

		CatalogItem selected = items.get(shopSelectedItemIndex);
		int runeCost = alchemyCalculator.detectRuneCostProfile(currentAccount, config.natureRuneCostGp(), config.fireRuneCostGp()).getEffectiveCostPerCastGp();
		List<ShopPriceCalculator.ShopSaleSimulation> sims = shopPriceCalculator.compareShopsForItem(
			selected, shopQuantity, shopInitialOverstock, runeCost);

		for (ShopPriceCalculator.ShopSaleSimulation sim : sims)
		{
			JPanel sc = UiWidgets.createCard("SELL_TO_SHOP".equals(sim.getRecommendation()) ? Theme.GREEN_OK : Theme.BORDER_SUBTLE);
			sc.add(UiWidgets.createTitledValueBlock(
				sim.getShop().getName(),
				Theme.GOLD_BRIGHT,
				shopRecommendationLabel(sim.getRecommendation()),
				GpFormatter.formatWithUnit(sim.getTotalShopRevenueGp()),
				Theme.GOLD_BRIGHT, activeLang));
			sc.add(UiWidgets.createWrapLabel(
				t("shops.first") + ": " + sim.getFirstItemPriceGp() + " GP • " + t("shops.last") + ": " + sim.getLastItemPriceGp() + " GP\n"
					+ t("shops.ha_net") + ": " + GpFormatter.formatWithUnit(sim.getHighAlchNetComparisonGp()),
				Theme.CYAN_ACCENT, false, activeLang));
			sc.add(UiWidgets.createWrapLabel(sim.getShop().getLocation() + " — " + shopRules(sim.getShop().getId(), sim.getShop().getIronmanRules()), Theme.TEXT_MUTED, false, activeLang));
			contentContainer.add(sc);
		}
	}

	// =========================================================================
	// 6. GP GOAL PLANNER
	// =========================================================================
	private void buildGoalsView()
	{
		GpGoal activeGoal = getOrDefaultGoal();
		BankValuationService.BankValuationSummary bankSummary = bankValuationService.evaluate(
			currentAccount, config.natureRuneCostGp(), config.fireRuneCostGp());
		GoalPlannerService.GoalPlanResult plan = goalPlannerService.buildPlan(
			activeGoal, currentAccount, bankSummary, config.hideWildernessMethods());

		JPanel presetsCard = UiWidgets.createCard(Theme.BORDER_GOLD);
		presetsCard.add(UiWidgets.createSectionHeader(t("goals.title"), activeLang));
		JPanel pGrid = new JPanel(new GridLayout(2, 3, 2, 2));
		pGrid.setOpaque(false);
		addGoalPresetBtn(pGrid, "100k", t("goals.preset_100k"), 100_000L);
		addGoalPresetBtn(pGrid, "500k", t("goals.preset_500k"), 500_000L);
		addGoalPresetBtn(pGrid, "1M", t("goals.preset_1m"), 1_000_000L);
		addGoalPresetBtn(pGrid, "10M", t("goals.preset_10m"), 10_000_000L);
		addGoalPresetBtn(pGrid, "25M", t("goals.preset_25m"), 25_000_000L);
		addGoalPresetBtn(pGrid, "100M", t("goals.preset_100m"), 100_000_000L);
		presetsCard.add(pGrid);

		JPanel customRow = new JPanel(new BorderLayout(4, 0));
		customRow.setOpaque(false);
		JTextField customField = new JTextField(String.valueOf(activeGoal.getTargetGp()));
		customField.setBackground(Theme.HEADER_BG);
		customField.setForeground(Theme.TEXT_PRIMARY);
		JButton setBtn = UiWidgets.createButton(t("goals.btn_set"), Theme.BTN_PRIMARY, activeLang);
		setBtn.addActionListener(e -> {
			try
			{
				long val = Long.parseLong(customField.getText().replaceAll("[^0-9]", ""));
				if (val > 0)
				{
					setActiveGoal(t("goals.custom_prefix") + " " + GpFormatter.formatCompact(val), val);
				}
			}
			catch (NumberFormatException ignored)
			{
			}
		});
		customRow.add(customField, BorderLayout.CENTER);
		customRow.add(setBtn, BorderLayout.EAST);
		presetsCard.add(customRow);
		contentContainer.add(presetsCard);

		JPanel progressCard = UiWidgets.createCard(Theme.BORDER_SUBTLE);
		progressCard.add(UiWidgets.createMetricRow(activeGoal.getTitle(), GpFormatter.formatWithUnit(activeGoal.getTargetGp()), Theme.GOLD_BRIGHT, activeLang));
		progressCard.add(UiWidgets.createMetricRow(t("goals.missing_liquid"), GpFormatter.formatWithUnit(plan.getMissingLiquidGp()), Theme.AMBER_WARN, activeLang));
		progressCard.add(UiWidgets.createMetricRow(t("goals.missing_after_bank"), GpFormatter.formatWithUnit(plan.getMissingAfterBankConversionGp()), Theme.CYAN_ACCENT, activeLang));
		contentContainer.add(progressCard);

		contentContainer.add(UiWidgets.createSectionHeader(t("goals.top_methods"), activeLang));
		for (GoalPlannerService.GoalMethodOption opt : plan.getRecommendedOptions())
		{
			JPanel oc = UiWidgets.createCard(Theme.BORDER_SUBTLE);
			String optName = i18n.translateCatalog(activeLang, "method." + opt.getMethodId() + ".name", opt.getMethodName());
			oc.add(UiWidgets.createTitledValueBlock(
				optName,
				Theme.GOLD_BRIGHT,
				statusLabel(opt.getStatus()),
				GpFormatter.formatPerHour(opt.getNetGpPerHour()),
				Theme.GREEN_OK, activeLang));
			oc.add(UiWidgets.createMetricRow(t("goals.time_cash"),
				GpFormatter.formatDurationMinutes(opt.getEstimatedHoursFromLiquid() * 60.0),
				Theme.TEXT_PRIMARY, activeLang));
			oc.add(UiWidgets.createMetricRow(t("goals.time_after_bank"),
				GpFormatter.formatDurationMinutes(opt.getEstimatedHoursAfterBankConversion() * 60.0),
				Theme.CYAN_ACCENT, activeLang));
			contentContainer.add(oc);
		}
	}

	private void addGoalPresetBtn(JPanel parent, String label, String title, long targetGp)
	{
		JButton btn = UiWidgets.createTabButton(label, false, activeLang);
		btn.addActionListener(e -> setActiveGoal(title, targetGp));
		parent.add(btn);
	}

	private void setActiveGoal(String title, long targetGp)
	{
		LocalStorageService.CharacterProfileData data = storageService.getActiveData();
		if (data != null)
		{
			data.getGoals().clear();
			data.getGoals().add(GpGoal.builder()
				.id(UUID.randomUUID().toString())
				.title(title)
				.targetGp(targetGp)
				.active(true)
				.createdEpochMs(System.currentTimeMillis())
				.build());
			storageService.saveActiveProfile();
		}
		rebuildActiveContent();
		revalidate();
		repaint();
	}

	private GpGoal getOrDefaultGoal()
	{
		LocalStorageService.CharacterProfileData data = storageService.getActiveData();
		if (data != null && !data.getGoals().isEmpty())
		{
			return data.getGoals().get(0);
		}
		return GpGoal.builder().id("default_1m").title(t("goals.default_title")).targetGp(1_000_000L).active(true).build();
	}

	// =========================================================================
	// 7. LIVE TRACKER & PERSONAL BENCHMARK
	// =========================================================================
	private void buildTrackerView()
	{
		SessionRecord live = sessionTrackerService.getLiveSessionSnapshot();
		JPanel card = UiWidgets.createCard(live != null && live.isActive() ? Theme.GREEN_OK : Theme.BORDER_GOLD);
		card.add(UiWidgets.createSectionHeader(t("tracker.title"), activeLang));

		List<MoneyMakingMethod> methods = repository.getMethods();
		String[] methodNames = methods.stream().map(this::methodName).toArray(String[]::new);
		JComboBox<String> methodPicker = new JComboBox<>(methodNames);
		card.add(methodPicker);

		JPanel btnRow = new JPanel(new GridLayout(1, 3, 2, 0));
		btnRow.setOpaque(false);
		JButton startBtn = UiWidgets.createButton(t("tracker.btn_start"), Theme.BTN_PRIMARY, activeLang);
		startBtn.addActionListener(e -> {
			int idx = methodPicker.getSelectedIndex();
			MoneyMakingMethod chosen = idx >= 0 && idx < methods.size() ? methods.get(idx) : null;
			sessionTrackerService.startSession(chosen);
			rebuildActiveContent();
			revalidate();
			repaint();
		});
		JButton pauseBtn = UiWidgets.createButton(
			live != null && live.isPaused() ? t("tracker.btn_resume") : t("tracker.btn_pause"),
			Theme.TAB_ACTIVE, activeLang);
		pauseBtn.addActionListener(e -> {
			if (live != null && live.isPaused())
			{
				sessionTrackerService.resumeSession();
			}
			else
			{
				sessionTrackerService.pauseSession();
			}
			rebuildActiveContent();
			revalidate();
			repaint();
		});
		JButton stopBtn = UiWidgets.createButton(t("tracker.btn_stop"), Theme.BTN_DANGER, activeLang);
		stopBtn.addActionListener(e -> {
			sessionTrackerService.stopSession();
			rebuildActiveContent();
			revalidate();
			repaint();
		});
		btnRow.add(startBtn);
		btnRow.add(pauseBtn);
		btnRow.add(stopBtn);
		card.add(btnRow);

		if (live != null && live.isActive())
		{
			card.add(UiWidgets.createMetricRow(t("tracker.method"), live.getMethodName(), Theme.GOLD_BRIGHT, activeLang));
			card.add(UiWidgets.createMetricRow(t("tracker.duration"), GpFormatter.formatDurationSeconds(live.getActiveDurationMs() / 1000L), Theme.TEXT_PRIMARY, activeLang));
			card.add(UiWidgets.createMetricRow(t("tracker.net_gp"), GpFormatter.formatWithUnit(live.getNetRealizedAndUnrealizedGp()), Theme.GREEN_OK, activeLang));
			card.add(UiWidgets.createMetricRow(t("tracker.obs_gp_hr"), GpFormatter.formatPerHour(live.getObservedGpPerHour()), Theme.GOLD, activeLang));
			card.add(UiWidgets.createMetricRow(t("tracker.obs_xp_hr"), GpFormatter.formatCompact(live.getObservedXpPerHour()) + " XP/hr", Theme.CYAN_ACCENT, activeLang));
		}
		card.add(UiWidgets.createWrapLabel(t("tracker.bank_safe"), Theme.TEXT_MUTED, false, activeLang));
		contentContainer.add(card);

		// Personal vs Wiki Benchmark
		List<SessionRecord> history = sessionTrackerService.getHistory();
		if (!history.isEmpty())
		{
			SessionRecord latest = history.get(0);
			repository.findMethodById(latest.getMethodId()).ifPresent(m -> {
				PersonalBenchmarkService.PersonalBenchmark bench = benchmarkService.compare(m, history, currentAccount);
				JPanel bc = UiWidgets.createCard(Theme.BORDER_SUBTLE);
				bc.add(UiWidgets.createSectionHeader(t("tracker.benchmark"), activeLang));
				bc.add(UiWidgets.createMetricRow(t("tracker.wiki_est"), GpFormatter.formatPerHour(bench.getWikiEstimatedGpPerHour()), Theme.TEXT_PRIMARY, activeLang));
				bc.add(UiWidgets.createMetricRow(t("tracker.your_rate"), GpFormatter.formatPerHour(bench.getPersonalObservedGpPerHour()),
					bench.getDeltaGpPerHour() >= 0 ? Theme.GREEN_OK : Theme.AMBER_WARN, activeLang));
				for (String factor : buildLocalizedBenchmarkFactors(m, bench))
				{
					bc.add(UiWidgets.createWrapLabel("• " + factor, Theme.TEXT_MUTED, false, activeLang));
				}
				contentContainer.add(bc);
			});

			contentContainer.add(UiWidgets.createSectionHeader(t("tracker.history") + " (" + history.size() + ")", activeLang));
			for (SessionRecord rec : history)
			{
				JPanel hc = UiWidgets.createCard(Theme.BORDER_SUBTLE);
				hc.add(UiWidgets.createTitledValueBlock(
					rec.getMethodName(),
					Theme.GOLD_BRIGHT,
					GpFormatter.formatDurationSeconds(rec.getActiveDurationMs() / 1000L),
					GpFormatter.formatPerHour(rec.getObservedGpPerHour()),
					Theme.GOLD, activeLang));
				hc.add(UiWidgets.createMetricRow(t("tracker.net_gp"),
					GpFormatter.formatWithUnit(rec.getNetRealizedAndUnrealizedGp()),
					Theme.GREEN_OK, activeLang));
				contentContainer.add(hc);
			}
		}

		JButton exportBtn = UiWidgets.createButton(t("tracker.btn_export"), Theme.BTN_INFO, activeLang);
		exportBtn.addActionListener(e -> {
			Filepath.Chooser chooser = new Filepath.Chooser()
				.setIsSave()
				.setDialogTitle(t("tracker.export_title"))
				.addExtensionFilter(t("tracker.json_files"), "json")
				.setDefaultExtension("json")
				.setFileName("ironman-money-making-sessions.json");
			List<Filepath> selected = chooser.showDialog(this);
			if (selected != null && !selected.isEmpty())
			{
				storageService.exportSessions(selected.get(0));
			}
		});
		contentContainer.add(exportBtn);
	}

	// =========================================================================
	// 8. MONEY MAKING UNLOCKS
	// =========================================================================
	private void buildUnlocksView()
	{
		contentContainer.add(UiWidgets.createSectionHeader(t("unlocks.title"), activeLang));
		contentContainer.add(UiWidgets.createWrapLabel(t("unlocks.subtitle"), Theme.TEXT_MUTED, false, activeLang));

		List<MethodRecommendation> all = recommendationEngine.rankMethods(
			repository.getMethods(), currentAccount, SortMode.HIGHEST_NET_GP,
			RankingWeights.fromConfig(config), config.hideWildernessMethods(), null, "");

		int shownUnlocks = 0;
		for (MethodRecommendation rec : all)
		{
			RequirementStatus st = rec.getEvaluation().getStatus();
			if (st == RequirementStatus.ALMOST_UNLOCKED || st == RequirementStatus.LOCKED || st == RequirementStatus.MISSING_CAPITAL)
			{
				shownUnlocks++;
				JPanel card = UiWidgets.createCard(st == RequirementStatus.ALMOST_UNLOCKED ? Theme.AMBER_WARN : Theme.BORDER_SUBTLE);
				card.add(UiWidgets.createTitledValueBlock(
					methodName(rec.getMethod()),
					Theme.GOLD_BRIGHT,
					statusLabel(st),
					GpFormatter.formatPerHour(rec.getProfit().getNetGp()),
					Theme.GOLD, activeLang));
				java.util.List<String> missingParts = new java.util.ArrayList<>();
				rec.getEvaluation().getMissingSkillLevels().forEach((sk, gap) ->
					missingParts.add(sk + " (-" + gap + ")"));
				for (String q : rec.getEvaluation().getMissingQuests())
				{
					missingParts.add(t("unlocks.quest") + ": " + q);
				}
				for (String d : rec.getEvaluation().getMissingDiaries())
				{
					missingParts.add(t("unlocks.diary") + ": " + formatDiaryKey(d));
				}
				if (rec.getEvaluation().getMissingCapitalGp() > 0)
				{
					missingParts.add(t("unlocks.capital") + ": " + GpFormatter.formatWithUnit(rec.getEvaluation().getMissingCapitalGp()));
				}
				card.add(UiWidgets.createWrapLabel(t("unlocks.missing") + " " + String.join(", ", missingParts), UiWidgets.statusColor(st), false, activeLang));
				contentContainer.add(card);
			}
		}

		if (shownUnlocks == 0)
		{
			JPanel doneCard = UiWidgets.createCard(Theme.GREEN_OK);
			doneCard.add(UiWidgets.createWrapLabel(t("unlocks.all_unlocked"), Theme.GREEN_OK, true, activeLang));
			contentContainer.add(doneCard);
		}
	}

	// =========================================================================
	// 9. WIKI UPDATE CENTER & SETTINGS
	// =========================================================================
	private void buildSettingsUpdateCenterView()
	{
		WikiSyncState sync = wikiSyncService.getState();
		CatalogManifest manifest = repository.getManifest();

		JPanel card = UiWidgets.createCard(Theme.BORDER_GOLD);
		card.add(UiWidgets.createSectionHeader(t("settings.title"), activeLang));
		card.add(UiWidgets.createMetricRow(t("settings.catalog_ver"), sync.getLocalCatalogVersion(), Theme.GOLD_BRIGHT, activeLang));
		card.add(UiWidgets.createMetricRow(t("settings.wiki_rev"), "#" + sync.getLocalWikiRevision(), Theme.CYAN_ACCENT, activeLang));
		card.add(UiWidgets.createMetricRow(t("settings.last_sync"), sync.getLastSuccessfulSyncIso(), Theme.TEXT_PRIMARY, activeLang));
		card.add(UiWidgets.createMetricRow(t("settings.total_methods"), String.valueOf(manifest != null ? manifest.getTotalMethods() : repository.getMethods().size()), Theme.GREEN_OK, activeLang));
		card.add(UiWidgets.createMetricRow(t("settings.status"), syncStatusLabel(sync.getStatus()), Theme.AMBER_WARN, activeLang));
		card.add(UiWidgets.createWrapLabel(syncDetailLabel(sync), Theme.TEXT_MUTED, false, activeLang));

		JButton checkBtn = UiWidgets.createButton(t("settings.btn_check"), Theme.BTN_INFO, activeLang);
		checkBtn.addActionListener(e -> wikiSyncService.checkForUpdatesAsync(
			config.enableRemoteManifestCheck(),
			updated -> SwingUtilities.invokeLater(this::rebuildAll)
		));
		card.add(checkBtn);

		JButton cfgBtn = UiWidgets.createButton(t("settings.btn_config"), Theme.TAB_INACTIVE, activeLang);
		cfgBtn.addActionListener(e -> {
			if (onOpenPluginSettings != null)
			{
				onOpenPluginSettings.run();
			}
		});
		card.add(cfgBtn);
		card.add(UiWidgets.createWrapLabel(t("settings.privacy"), Theme.GREEN_OK, false, activeLang));
		contentContainer.add(card);

		// Monitored OSRS Wiki Sources
		JPanel sourcesCard = UiWidgets.createCard(Theme.BORDER_SUBTLE);
		sourcesCard.add(UiWidgets.createSectionHeader(t("settings.sources"), activeLang));
		for (SourceRecord src : repository.getSources())
		{
			sourcesCard.add(UiWidgets.createWrapLabel(
				"• " + src.getPageTitle() + " (rev #" + src.getRevisionId() + ")",
				Theme.TEXT_MUTED, false, activeLang));
		}
		contentContainer.add(sourcesCard);
	}

	// =========================================================================
	// 10. ABOUT (SOBRE) — Matches CK8's Ironman Helper signature About card
	// =========================================================================
	private void buildAboutView()
	{
		// 1. Developer / Plugin Hero Card
		JPanel heroCard = new JPanel(new DynamicGridLayout(0, 1, 0, 5));
		heroCard.setBackground(COLOR_ABOUT_HERO_BG);
		heroCard.setBorder(new CompoundBorder(
			new MatteBorder(1, 3, 1, 1, Theme.CYAN_ACCENT),
			new EmptyBorder(7, 8, 7, 8)
		));

		JPanel nameRow = new JPanel(new BorderLayout(4, 0));
		nameRow.setBackground(COLOR_ABOUT_HERO_BG);
		JLabel pluginTitle = new JLabel("Ironman GP Helper");
		pluginTitle.setFont(Theme.boldFont(activeLang));
		pluginTitle.setForeground(Theme.GOLD_BRIGHT);
		nameRow.add(pluginTitle, BorderLayout.CENTER);

		JLabel versionLbl = new JLabel(PLUGIN_VERSION);
		versionLbl.setFont(Theme.regularFont(activeLang));
		versionLbl.setForeground(Theme.CYAN_ACCENT);
		nameRow.add(versionLbl, BorderLayout.EAST);
		heroCard.add(nameRow);

		JPanel devRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
		devRow.setBackground(COLOR_ABOUT_HERO_BG);
		JLabel devLbl = new JLabel(t("about.dev_label"));
		devLbl.setFont(Theme.regularFont(activeLang));
		devLbl.setForeground(Color.LIGHT_GRAY);
		devRow.add(devLbl);
		devRow.add(Box.createHorizontalStrut(4));

		JLabel ck8Badge = new JLabel("CK8");
		ck8Badge.setFont(Theme.boldFont(activeLang));
		ck8Badge.setForeground(Theme.CYAN_ACCENT);
		devRow.add(ck8Badge);
		heroCard.add(devRow);

		heroCard.add(UiWidgets.createWrapLabel(t("about.desc"), Theme.TEXT_PRIMARY, false, activeLang));
		heroCard.add(UiWidgets.createWrapLabel(t("about.stats"), Theme.GREEN_OK, false, activeLang));
		contentContainer.add(heroCard);

		// 2. Support & Bug Reports Card
		JPanel supportCard = new JPanel(new DynamicGridLayout(0, 1, 0, 5));
		supportCard.setBackground(Theme.CARD_BG);
		supportCard.setBorder(new CompoundBorder(
			BorderFactory.createLineBorder(Theme.BORDER_SUBTLE),
			new EmptyBorder(7, 7, 7, 7)
		));

		JLabel supTitle = UiWidgets.createWrapLabel(t("about.support_title"), Theme.CYAN_ACCENT, true, activeLang);
		supportCard.add(supTitle);
		supportCard.add(UiWidgets.createWrapLabel(t("about.support_desc"), Color.LIGHT_GRAY, false, activeLang));

		JButton discordBtn = createAboutActionBtn(
			t("about.btn_discord"), "/com/ck8/ironmanmoneymaking/discord_icon.png", COLOR_DISCORD, true);
		discordBtn.setToolTipText(DISCORD_URL);
		discordBtn.addActionListener(e -> LinkBrowser.browse(DISCORD_URL));
		supportCard.add(discordBtn);

		JButton githubBtn = createAboutActionBtn(
			t("about.btn_github"), "/com/ck8/ironmanmoneymaking/github_icon.png", COLOR_ABOUT_BTN_BG, false);
		githubBtn.setToolTipText(GITHUB_URL);
		githubBtn.addActionListener(e -> LinkBrowser.browse(GITHUB_URL));
		supportCard.add(githubBtn);

		JButton configBtn = createAboutActionBtn(
			t("about.btn_config"), "/com/ck8/ironmanmoneymaking/config_icon.png", COLOR_ABOUT_BTN_BG, false);
		configBtn.addActionListener(e -> {
			if (onOpenPluginSettings != null)
			{
				onOpenPluginSettings.run();
			}
		});
		supportCard.add(configBtn);
		contentContainer.add(supportCard);

		// 3. Local Privacy & Attribution Footer
		JLabel licenseLbl = UiWidgets.createWrapLabel(t("about.license"), Theme.TEXT_MUTED, false, activeLang);
		licenseLbl.setBorder(new EmptyBorder(2, 2, 4, 2));
		contentContainer.add(licenseLbl);
	}

	private JButton createAboutActionBtn(String text, String iconPath, Color bg, boolean bold)
	{
		JButton btn = UiWidgets.createButton(text, bg, activeLang);
		if (bold)
		{
			btn.setFont(Theme.boldFont(activeLang));
		}
		BufferedImage img = ImageUtil.loadImageResource(MoneyMakingPanel.class, iconPath);
		if (img != null)
		{
			btn.setIcon(new ImageIcon(ImageUtil.resizeImage(img, 14, 14)));
			btn.setIconTextGap(6);
		}
		btn.setPreferredSize(new Dimension(0, 26));
		return btn;
	}

	private void addQuickJumpButton(MoneyMakingMethod m)
	{
		JButton btn = UiWidgets.createButton("★ " + methodName(m), Theme.CARD_HIGHLIGHT_BG, activeLang);
		btn.addActionListener(e -> {
			openedGuideMethodId = m.getId();
			activeTab = Tab.METHODS;
			rebuildNavTabs();
			rebuildActiveContent();
			revalidate();
			repaint();
		});
		contentContainer.add(btn);
	}

	private JButton createIconLinkBtn(String resourcePath, String tooltip, Runnable action)
	{
		JButton btn = new JButton();
		BufferedImage img = ImageUtil.loadImageResource(MoneyMakingPanel.class, resourcePath);
		if (img != null)
		{
			btn.setIcon(new ImageIcon(ImageUtil.resizeImage(img, 14, 14)));
		}
		btn.setToolTipText(tooltip);
		btn.setPreferredSize(new Dimension(22, 22));
		btn.setBackground(Theme.CARD_BG);
		btn.setFocusPainted(false);
		btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		btn.setBorder(BorderFactory.createLineBorder(Theme.BORDER_SUBTLE));
		btn.addActionListener(e -> action.run());
		return btn;
	}

	private JLabel createItemSpriteLabel(int itemId)
	{
		if (itemManager == null || itemId <= 0)
		{
			return null;
		}
		try
		{
			AsyncBufferedImage img = itemManager.getImage(itemId);
			JLabel label = new JLabel();
			img.addTo(label);
			return label;
		}
		catch (Exception ignored)
		{
			return null;
		}
	}

	private String formatDiaryKey(String rawKey)
	{
		if (rawKey == null || rawKey.isEmpty())
		{
			return "";
		}
		String[] parts = rawKey.split("_");
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < parts.length; i++)
		{
			if (parts[i].isEmpty())
			{
				continue;
			}
			if (sb.length() > 0)
			{
				sb.append(' ');
			}
			sb.append(Character.toUpperCase(parts[i].charAt(0))).append(parts[i].substring(1));
		}
		return sb.toString();
	}

	private String statusLabel(RequirementStatus status)
	{
		if (status == null)
		{
			return "";
		}
		switch (status)
		{
			case AVAILABLE:
				return t("status.available");
			case ALMOST_UNLOCKED:
				return t("status.almost");
			case LOCKED:
				return t("status.locked");
			case MISSING_CAPITAL:
				return t("status.missing_capital");
			case MISSING_SUPPLIES:
				return t("status.missing_supplies");
			case MISSING_EQUIPMENT:
				return t("status.missing_equipment");
			case NOT_RECOMMENDED_FOR_ACCOUNT_MODE:
				return t("status.not_recommended");
			case UNKNOWN_REQUIREMENTS:
			default:
				return t("status.unknown");
		}
	}

	private String syncStatusLabel(com.ck8.ironmanmoneymaking.sync.WikiSyncStatus status)
	{
		if (status == null)
		{
			return "";
		}
		switch (status)
		{
			case USING_BUNDLED_DATABASE:
				return t("sync.using_bundled");
			case UP_TO_DATE:
				return t("sync.up_to_date");
			case UPDATE_AVAILABLE:
				return t("sync.update_available");
			case SYNCHRONIZING:
				return t("sync.synchronizing");
			case VALIDATION_PENDING:
				return t("sync.validation_pending");
			case OFFLINE:
				return t("sync.offline");
			case UPDATE_FAILED:
			default:
				return t("sync.update_failed");
		}
	}

	private String shopRecommendationLabel(String rec)
	{
		if ("SELL_TO_SHOP".equals(rec))
		{
			return t("shops.rec_shop");
		}
		if ("HIGH_ALCHEMY".equals(rec))
		{
			return t("shops.rec_alch");
		}
		return t("shops.rec_equal");
	}

	private String sortModeLabel(SortMode mode)
	{
		if (mode == null)
		{
			return "";
		}
		switch (mode)
		{
			case BEST_OVERALL:
				return t("sort.best_overall");
			case HIGHEST_RAW_GP:
				return t("sort.highest_raw_gp");
			case HIGHEST_NET_GP:
				return t("sort.highest_net_gp");
			case HIGHEST_SUSTAINABLE_GP:
				return t("sort.highest_sustainable_gp");
			case HIGHEST_IMMEDIATE_GP:
				return t("sort.highest_immediate_gp");
			case LOWEST_REQUIREMENTS:
				return t("sort.lowest_requirements");
			case LOWEST_CAPITAL:
				return t("sort.lowest_capital");
			case LOWEST_INTENSITY:
				return t("sort.lowest_intensity");
			case BEST_PASSIVE:
				return t("sort.best_passive");
			case BEST_XP_AND_GP:
				return t("sort.best_xp_and_gp");
			case BEST_PVM:
				return t("sort.best_pvm");
			case BEST_SKILLING:
				return t("sort.best_skilling");
			case BEST_WILDERNESS:
				return t("sort.best_wilderness");
			case BEST_NON_WILDERNESS:
			default:
				return t("sort.best_non_wilderness");
		}
	}

	private String categoryLabel(MethodCategory category)
	{
		if (category == null)
		{
			return "";
		}
		return t(category.getI18nKey());
	}

	private String intensityLabel(IntensityLevel intensity)
	{
		if (intensity == null)
		{
			return "";
		}
		switch (intensity)
		{
			case AFK:
				return t("intensity.afk");
			case LOW:
				return t("intensity.low");
			case MEDIUM:
				return t("intensity.medium");
			case HIGH:
				return t("intensity.high");
			case VERY_HIGH:
			default:
				return t("intensity.very_high");
		}
	}

	private String riskLabel(RiskLevel risk)
	{
		if (risk == null)
		{
			return "";
		}
		switch (risk)
		{
			case SAFE:
				return t("risk.safe");
			case LOW:
				return t("risk.low");
			case MEDIUM:
				return t("risk.medium");
			case HIGH:
				return t("risk.high");
			case EXTREME_WILDERNESS:
			default:
				return t("risk.wilderness_pvp");
		}
	}

	private String routeLabel(ConversionRoute route)
	{
		if (route == null)
		{
			return "";
		}
		switch (route)
		{
			case RAW_COINS:
				return t("route.raw_coins");
			case HIGH_ALCHEMY:
				return t("route.high_alchemy");
			case NPC_SHOP:
				return t("route.npc_shop");
			case ARTEFACT_EXCHANGE:
				return t("route.artefact_exchange");
			case PROCESS_THEN_ALCH:
				return t("route.process_then_alch");
			case RESERVE_RESOURCE_ONLY:
			default:
				return t("route.reserve_only");
		}
	}

	private String sailingStatusLabel(SailingMoneyMakingService.SailingEvaluation ev)
	{
		if (ev == null)
		{
			return "";
		}
		String raw = ev.getStatusLabel();
		if (raw == null || raw.startsWith("UNKNOWN"))
		{
			return t("sailing.status_unknown");
		}
		if (raw.startsWith("LOCKED (Pandemonium"))
		{
			return t("sailing.status_locked_quest");
		}
		if (raw.startsWith("ALMOST"))
		{
			return tf("sailing.status_almost", String.valueOf(ev.getSailingLevelGap()));
		}
		if (raw.startsWith("LOCKED"))
		{
			return tf("sailing.status_locked_lvl", String.valueOf(ev.getInfo().getRequiredSailingLevel()));
		}
		if (raw.contains("55 Magic"))
		{
			return t("sailing.status_unlocked_magic");
		}
		if (raw.contains("Con rec."))
		{
			return tf("sailing.status_unlocked_con", String.valueOf(ev.getInfo().getRecommendedConstructionLevel()));
		}
		return t("sailing.status_available");
	}

	private List<String> buildLocalizedReasons(MethodRecommendation rec)
	{
		List<String> reasons = new java.util.ArrayList<>();
		MoneyMakingMethod m = rec.getMethod();
		RequirementEvaluation eval = rec.getEvaluation();
		ProfitBreakdown p = rec.getProfit();

		if (eval.getStatus() == RequirementStatus.AVAILABLE)
		{
			reasons.add(t("reason.all_reqs_met"));
		}
		else if (eval.getStatus() == RequirementStatus.ALMOST_UNLOCKED)
		{
			reasons.add(tf("reason.almost_unlocked", String.valueOf(eval.getTotalSkillLevelGap())));
		}
		else
		{
			reasons.add(t("reason.status_prefix") + " " + statusLabel(eval.getStatus()));
		}

		if (m.isOneTime())
		{
			reasons.add(t("reason.one_time_reward") + " " + GpFormatter.formatWithUnit(p.getGpPerExecution()));
		}
		else if (m.isPassiveOrDaily())
		{
			reasons.add(tf("reason.recurring", methodFreq(m)) + " " + GpFormatter.formatWithUnit(p.getGpPerDay()) + t("unit.per_day"));
		}
		else
		{
			reasons.add(t("reason.real_net") + " " + GpFormatter.formatPerHour(p.getNetGp()));
		}

		if (rec.getMatchedGear() != null && !rec.getMatchedGear().isEmpty())
		{
			reasons.add(t("reason.gear_detected") + " " + String.join(", ", rec.getMatchedGear()));
		}
		else if ("corrupted_gauntlet".equals(m.getId()))
		{
			reasons.add(t("reason.zero_gear"));
		}
		if (m.getInitialCapitalGp() == 0)
		{
			reasons.add(t("reason.zero_capital"));
		}
		if (m.getTotalXpPerHour() >= 40_000)
		{
			reasons.add(tf("reason.xp_synergy", GpFormatter.formatCompact(m.getTotalXpPerHour())));
		}
		if (currentAccount != null && currentAccount.getAccountMode().isHardcore() && !m.isHcimSafe())
		{
			reasons.add(t("reason.hcim_warn"));
		}
		return reasons;
	}

	private List<String> buildLocalizedBenchmarkFactors(MoneyMakingMethod method, PersonalBenchmarkService.PersonalBenchmark bench)
	{
		List<String> factors = new java.util.ArrayList<>();
		if (bench.getSessionsCount() == 0)
		{
			factors.add(t("tracker.bench_no_sessions"));
			return factors;
		}
		if (bench.getTotalTrackedMinutes() < 30.0)
		{
			factors.add(t("tracker.bench_small_sample"));
		}
		if (currentAccount != null && currentAccount.isLoggedIn() && method != null && method.getRecommendedSkills() != null)
		{
			for (Map.Entry<String, Integer> rec : method.getRecommendedSkills().entrySet())
			{
				int actual = currentAccount.getSkillLevel(rec.getKey());
				if (actual >= 0 && actual < rec.getValue())
				{
					factors.add(tf("tracker.bench_below_rec", rec.getKey(), String.valueOf(actual), String.valueOf(rec.getValue())));
				}
			}
		}
		if (bench.getDeltaGpPerHour() < 0)
		{
			factors.add(t("tracker.bench_below_wiki"));
		}
		else if (bench.getDeltaGpPerHour() > 0)
		{
			factors.add(t("tracker.bench_above_wiki"));
		}
		return factors;
	}

	private String syncDetailLabel(WikiSyncState sync)
	{
		if (sync == null || sync.getStatus() == null)
		{
			return "";
		}
		switch (sync.getStatus())
		{
			case USING_BUNDLED_DATABASE:
				if (sync.getDetailMessage() != null && sync.getDetailMessage().contains("disabled"))
				{
					return t("sync.detail_disabled");
				}
				return t("sync.detail_bundled");
			case UP_TO_DATE:
				return t("sync.detail_up_to_date");
			case UPDATE_AVAILABLE:
				return t("sync.detail_update_available");
			case SYNCHRONIZING:
				return t("sync.detail_syncing");
			case OFFLINE:
				return t("sync.detail_offline");
			case UPDATE_FAILED:
			default:
				return t("sync.detail_failed");
		}
	}

	private String methodName(MoneyMakingMethod m)
	{
		return m == null ? "" : i18n.translateCatalog(activeLang, "method." + m.getId() + ".name", m.getName());
	}

	private String methodDesc(MoneyMakingMethod m)
	{
		return m == null ? "" : i18n.translateCatalog(activeLang, "method." + m.getId() + ".desc", m.getDescription());
	}

	private String methodFreq(MoneyMakingMethod m)
	{
		return m == null ? "" : i18n.translateCatalog(activeLang, "method." + m.getId() + ".freq", m.getFrequencyLabel());
	}

	private String methodPrepStep(MoneyMakingMethod m, int index, String fallback)
	{
		return i18n.translateCatalog(activeLang, "method." + m.getId() + ".prep." + index, fallback);
	}

	private String methodExecStep(MoneyMakingMethod m, int index, String fallback)
	{
		return i18n.translateCatalog(activeLang, "method." + m.getId() + ".exec." + index, fallback);
	}

	private String methodLimitation(MoneyMakingMethod m, int index, String fallback)
	{
		return i18n.translateCatalog(activeLang, "method." + m.getId() + ".lim." + index, fallback);
	}

	private String sailingNotes(String sailingId, String fallback)
	{
		return i18n.translateCatalog(activeLang, "sailing." + sailingId + ".notes", fallback);
	}

	private String shopRules(String shopId, String fallback)
	{
		return i18n.translateCatalog(activeLang, "shop." + shopId + ".rules", fallback);
	}

	private String protectedWarn(int itemId, String fallback)
	{
		return i18n.translateCatalog(activeLang, "protected." + itemId + ".warn", fallback);
	}

	private String wildZoneLabel(String rawZone)
	{
		if ("SINGLES_PLUS".equals(rawZone))
		{
			return t("wild.zone_singles_plus");
		}
		if ("MULTI".equals(rawZone))
		{
			return t("wild.zone_multi");
		}
		if ("SINGLES".equals(rawZone))
		{
			return t("wild.zone_singles");
		}
		return rawZone != null ? rawZone : "";
	}

	private String localizeBankNote(BankValuationService.BankItemValuation itemVal)
	{
		String raw = itemVal.getMissingRequirementNote();
		if (raw == null || raw.isEmpty())
		{
			return "";
		}
		if (raw.startsWith("Exchange at Emblem Trader"))
		{
			return t("bank.note_artefact");
		}
		if (raw.startsWith("Process into ") && raw.endsWith(" then High Alch"))
		{
			String output = raw.substring("Process into ".length(), raw.length() - " then High Alch".length());
			return tf("bank.note_process", output);
		}
		if (raw.startsWith("Sell to "))
		{
			return tf("bank.note_sell_shop", raw.substring("Sell to ".length()));
		}
		if (raw.startsWith("Needs ") && raw.contains(" (you: ") && raw.contains(") to process into "))
		{
			try
			{
				String rest = raw.substring("Needs ".length());
				int spaceIdx = rest.indexOf(' ');
				int youIdx = rest.indexOf(" (you: ");
				int procIdx = rest.indexOf(") to process into ");
				String reqLvl = rest.substring(0, spaceIdx);
				String skill = rest.substring(spaceIdx + 1, youIdx);
				String yourLvl = rest.substring(youIdx + " (you: ".length(), procIdx);
				String targetItem = rest.substring(procIdx + ") to process into ".length());
				return tf("bank.note_needs_skill", reqLvl, skill, yourLvl, targetItem);
			}
			catch (Exception ignored)
			{
			}
		}
		return protectedWarn(itemVal.getItem().getItemId(), raw);
	}

	private String tf(String key, String... args)
	{
		String text = t(key);
		if (args != null)
		{
			for (int i = 0; i < args.length; i++)
			{
				text = text.replace("{" + i + "}", args[i] != null ? args[i] : "");
			}
		}
		return text;
	}

	private String t(String key)
	{
		return i18n.t(activeLang, key);
	}
}
