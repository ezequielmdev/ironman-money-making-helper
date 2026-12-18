package com.ck8.ironmanmoneymaking.account;

import com.ck8.ironmanmoneymaking.persistence.LocalStorageService;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.Player;
import net.runelite.api.Quest;
import net.runelite.api.QuestState;
import net.runelite.api.Skill;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.config.ConfigManager;

/**
 * Captures legitimate account state from RuneLite's Client API strictly on the client thread.
 * Never fabricates unknown data and preserves bank snapshot timestamps across sessions.
 */
@Slf4j
@Singleton
public class AccountSnapshotService
{
	private final Client client;
	private final ConfigManager configManager;
	private final LocalStorageService storageService;

	private volatile AccountSnapshot latestSnapshot = AccountSnapshot.loggedOut();
	private volatile BankSnapshot currentBankSnapshot = BankSnapshot.empty();
	private volatile Map<Integer, Integer> observedInventory = Collections.emptyMap();
	private volatile Map<Integer, Integer> observedEquipment = Collections.emptyMap();
	private volatile String observedSlayerTask = "";
	private volatile int observedSlayerRemaining = 0;

	@Inject
	public AccountSnapshotService(Client client, ConfigManager configManager, LocalStorageService storageService)
	{
		this.client = client;
		this.configManager = configManager;
		this.storageService = storageService;
	}

	public AccountSnapshot getLatestSnapshot()
	{
		return latestSnapshot;
	}

	public void loadPersistedBankSnapshot()
	{
		LocalStorageService.CharacterProfileData profile = storageService.getActiveData();
		if (profile != null && profile.getLastBankSnapshot() != null)
		{
			this.currentBankSnapshot = profile.getLastBankSnapshot();
		}
		else
		{
			this.currentBankSnapshot = BankSnapshot.empty();
		}
	}

	public void onInventoryUpdated(ItemContainer container)
	{
		this.observedInventory = extractItemCounts(container);
	}

	public void onEquipmentUpdated(ItemContainer container)
	{
		this.observedEquipment = extractItemCounts(container);
	}

	public void onBankUpdated(ItemContainer bankContainer, String characterName)
	{
		if (bankContainer == null)
		{
			return;
		}
		Map<Integer, Integer> counts = extractItemCounts(bankContainer);
		BankSnapshot snap = new BankSnapshot(counts, System.currentTimeMillis(), true, characterName);
		this.currentBankSnapshot = snap;
		LocalStorageService.CharacterProfileData profile = storageService.getActiveData();
		if (profile != null)
		{
			profile.setLastBankSnapshot(snap);
			storageService.saveActiveProfile();
		}
	}

	public void updateSlayerTaskFromMessage(String taskName, int remaining)
	{
		this.observedSlayerTask = taskName != null ? taskName : "";
		this.observedSlayerRemaining = Math.max(0, remaining);
	}

	public void clearSessionVolatileState()
	{
		this.observedInventory = Collections.emptyMap();
		this.observedEquipment = Collections.emptyMap();
		if (this.currentBankSnapshot != null)
		{
			this.currentBankSnapshot.setObservedInCurrentSession(false);
		}
		this.latestSnapshot = AccountSnapshot.loggedOut();
	}

	/**
	 * Must be invoked on the RuneLite client thread.
	 */
	public AccountSnapshot captureOnClientThread()
	{
		if (client == null || client.getGameState() != GameState.LOGGED_IN)
		{
			this.latestSnapshot = AccountSnapshot.loggedOut();
			return this.latestSnapshot;
		}

		Player local = client.getLocalPlayer();
		String charName = local != null && local.getName() != null ? local.getName() : "";
		String profileKey = configManager != null && configManager.getRSProfileKey() != null
			? configManager.getRSProfileKey()
			: LocalStorageService.sanitizeProfileKey(charName);

		int accountVarbit = client.getVarbitValue(VarbitID.IRONMAN);
		AccountMode mode = AccountMode.fromAccountTypeVarbit(accountVarbit);

		int combatLevel = local != null ? local.getCombatLevel() : 3;
		int totalLevel = client.getTotalLevel();

		Map<String, Integer> levels = new HashMap<>();
		Map<String, Integer> xp = new HashMap<>();
		for (Skill skill : Skill.values())
		{
			if ("Overall".equalsIgnoreCase(skill.getName()))
			{
				continue;
			}
			levels.put(skill.getName(), client.getRealSkillLevel(skill));
			xp.put(skill.getName(), client.getSkillExperience(skill));
		}

		Map<String, Boolean> quests = new HashMap<>();
		for (Quest quest : Quest.values())
		{
			try
			{
				QuestState qs = quest.getState(client);
				if (qs != null)
				{
					quests.put(quest.getName(), qs == QuestState.FINISHED);
				}
			}
			catch (Exception ex)
			{
				// Leave unknown quest absent rather than assuming completed
			}
		}

		Map<String, Boolean> diaries = captureDiaries();
		String spellbook = resolveSpellbook(client.getVarbitValue(VarbitID.SPELLBOOK));

		ItemContainer inv = client.getItemContainer(InventoryID.INV);
		if (inv != null)
		{
			this.observedInventory = extractItemCounts(inv);
		}
		ItemContainer worn = client.getItemContainer(InventoryID.WORN);
		if (worn != null)
		{
			this.observedEquipment = extractItemCounts(worn);
		}

		Set<String> regions = deriveAccessibleRegions(quests, levels);
		Set<String> teleports = deriveUnlockedTeleports(quests, diaries, levels);

		Map<Integer, Integer> uimStorage = storageService.getActiveData() != null
			? new HashMap<>(storageService.getActiveData().getUimManualStorage())
			: Collections.emptyMap();

		AccountSnapshot snap = AccountSnapshot.builder()
			.characterName(charName)
			.profileKey(profileKey)
			.loggedIn(true)
			.accountMode(mode)
			.combatLevel(combatLevel)
			.totalLevel(totalLevel)
			.skillLevels(Collections.unmodifiableMap(levels))
			.skillExperience(Collections.unmodifiableMap(xp))
			.completedQuests(Collections.unmodifiableMap(quests))
			.completedDiaries(Collections.unmodifiableMap(diaries))
			.inventoryCounts(Collections.unmodifiableMap(new HashMap<>(observedInventory)))
			.equipmentCounts(Collections.unmodifiableMap(new HashMap<>(observedEquipment)))
			.uimManualStorageCounts(Collections.unmodifiableMap(uimStorage))
			.bankSnapshot(currentBankSnapshot != null ? currentBankSnapshot : BankSnapshot.empty())
			.activeSpellbook(spellbook)
			.unlockedTeleports(Collections.unmodifiableSet(teleports))
			.accessibleRegions(Collections.unmodifiableSet(regions))
			.currentSlayerTask(observedSlayerTask)
			.slayerTaskRemaining(observedSlayerRemaining)
			.snapshotEpochMs(System.currentTimeMillis())
			.build();

		this.latestSnapshot = snap;
		return snap;
	}

	private Map<String, Boolean> captureDiaries()
	{
		Map<String, Boolean> diaries = new HashMap<>();
		// Ardougne
		putDiary(diaries, "ardougne_easy", VarbitID.ARDOUGNE_DIARY_EASY_COMPLETE);
		putDiary(diaries, "ardougne_medium", VarbitID.ARDOUGNE_DIARY_MEDIUM_COMPLETE);
		putDiary(diaries, "ardougne_hard", VarbitID.ARDOUGNE_DIARY_HARD_COMPLETE);
		putDiary(diaries, "ardougne_elite", VarbitID.ARDOUGNE_DIARY_ELITE_COMPLETE);
		// Desert
		putDiary(diaries, "desert_easy", VarbitID.DESERT_DIARY_EASY_COMPLETE);
		putDiary(diaries, "desert_medium", VarbitID.DESERT_DIARY_MEDIUM_COMPLETE);
		putDiary(diaries, "desert_hard", VarbitID.DESERT_DIARY_HARD_COMPLETE);
		putDiary(diaries, "desert_elite", VarbitID.DESERT_DIARY_ELITE_COMPLETE);
		// Falador
		putDiary(diaries, "falador_easy", VarbitID.FALADOR_DIARY_EASY_COMPLETE);
		putDiary(diaries, "falador_medium", VarbitID.FALADOR_DIARY_MEDIUM_COMPLETE);
		putDiary(diaries, "falador_hard", VarbitID.FALADOR_DIARY_HARD_COMPLETE);
		putDiary(diaries, "falador_elite", VarbitID.FALADOR_DIARY_ELITE_COMPLETE);
		// Fremennik
		putDiary(diaries, "fremennik_easy", VarbitID.FREMENNIK_DIARY_EASY_COMPLETE);
		putDiary(diaries, "fremennik_medium", VarbitID.FREMENNIK_DIARY_MEDIUM_COMPLETE);
		putDiary(diaries, "fremennik_hard", VarbitID.FREMENNIK_DIARY_HARD_COMPLETE);
		putDiary(diaries, "fremennik_elite", VarbitID.FREMENNIK_DIARY_ELITE_COMPLETE);
		// Kandarin
		putDiary(diaries, "kandarin_easy", VarbitID.KANDARIN_DIARY_EASY_COMPLETE);
		putDiary(diaries, "kandarin_medium", VarbitID.KANDARIN_DIARY_MEDIUM_COMPLETE);
		putDiary(diaries, "kandarin_hard", VarbitID.KANDARIN_DIARY_HARD_COMPLETE);
		putDiary(diaries, "kandarin_elite", VarbitID.KANDARIN_DIARY_ELITE_COMPLETE);
		// Karamja (Easy/Medium/Hard use legacy ATJUN varbits where 2 = completed, 1 = in progress; Elite uses 1 = completed!)
		putDiary(diaries, "karamja_easy", VarbitID.ATJUN_EASY_DONE);
		putDiary(diaries, "karamja_medium", VarbitID.ATJUN_MED_DONE);
		putDiary(diaries, "karamja_hard", VarbitID.ATJUN_HARD_DONE);
		putDiary(diaries, "karamja_elite", VarbitID.KARAMJA_DIARY_ELITE_COMPLETE);
		// Kourend & Kebos
		putDiary(diaries, "kourend_easy", VarbitID.KOUREND_DIARY_EASY_COMPLETE);
		putDiary(diaries, "kourend_medium", VarbitID.KOUREND_DIARY_MEDIUM_COMPLETE);
		putDiary(diaries, "kourend_hard", VarbitID.KOUREND_DIARY_HARD_COMPLETE);
		putDiary(diaries, "kourend_elite", VarbitID.KOUREND_DIARY_ELITE_COMPLETE);
		// Lumbridge & Draynor
		putDiary(diaries, "lumbridge_easy", VarbitID.LUMBRIDGE_DIARY_EASY_COMPLETE);
		putDiary(diaries, "lumbridge_medium", VarbitID.LUMBRIDGE_DIARY_MEDIUM_COMPLETE);
		putDiary(diaries, "lumbridge_hard", VarbitID.LUMBRIDGE_DIARY_HARD_COMPLETE);
		putDiary(diaries, "lumbridge_elite", VarbitID.LUMBRIDGE_DIARY_ELITE_COMPLETE);
		// Morytania
		putDiary(diaries, "morytania_easy", VarbitID.MORYTANIA_DIARY_EASY_COMPLETE);
		putDiary(diaries, "morytania_medium", VarbitID.MORYTANIA_DIARY_MEDIUM_COMPLETE);
		putDiary(diaries, "morytania_hard", VarbitID.MORYTANIA_DIARY_HARD_COMPLETE);
		putDiary(diaries, "morytania_elite", VarbitID.MORYTANIA_DIARY_ELITE_COMPLETE);
		// Varrock
		putDiary(diaries, "varrock_easy", VarbitID.VARROCK_DIARY_EASY_COMPLETE);
		putDiary(diaries, "varrock_medium", VarbitID.VARROCK_DIARY_MEDIUM_COMPLETE);
		putDiary(diaries, "varrock_hard", VarbitID.VARROCK_DIARY_HARD_COMPLETE);
		putDiary(diaries, "varrock_elite", VarbitID.VARROCK_DIARY_ELITE_COMPLETE);
		// Western Provinces
		putDiary(diaries, "western_easy", VarbitID.WESTERN_DIARY_EASY_COMPLETE);
		putDiary(diaries, "western_medium", VarbitID.WESTERN_DIARY_MEDIUM_COMPLETE);
		putDiary(diaries, "western_hard", VarbitID.WESTERN_DIARY_HARD_COMPLETE);
		putDiary(diaries, "western_elite", VarbitID.WESTERN_DIARY_ELITE_COMPLETE);
		// Wilderness
		putDiary(diaries, "wilderness_easy", VarbitID.WILDERNESS_DIARY_EASY_COMPLETE);
		putDiary(diaries, "wilderness_medium", VarbitID.WILDERNESS_DIARY_MEDIUM_COMPLETE);
		putDiary(diaries, "wilderness_hard", VarbitID.WILDERNESS_DIARY_HARD_COMPLETE);
		putDiary(diaries, "wilderness_elite", VarbitID.WILDERNESS_DIARY_ELITE_COMPLETE);
		return diaries;
	}

	private void putDiary(Map<String, Boolean> map, String key, int varbitId)
	{
		try
		{
			map.put(key, isDiaryVarbitCompleted(varbitId, client.getVarbitValue(varbitId)));
		}
		catch (Exception ignored)
		{
			// Unknown diary left absent
		}
	}

	/**
	 * Evaluates Achievement Diary completion thresholds accurately:
	 * Karamja Easy/Medium/Hard (ATJUN_*_DONE) use 2 for completed (1 = started),
	 * while Karamja Elite and all other Achievement Diaries use >= 1 for completed.
	 */
	public static boolean isDiaryVarbitCompleted(int varbitId, int varbitValue)
	{
		if (varbitId == VarbitID.ATJUN_EASY_DONE
			|| varbitId == VarbitID.ATJUN_MED_DONE
			|| varbitId == VarbitID.ATJUN_HARD_DONE)
		{
			return varbitValue >= 2;
		}
		return varbitValue >= 1;
	}

	private String resolveSpellbook(int varbit)
	{
		switch (varbit)
		{
			case 0:
				return "STANDARD";
			case 1:
				return "ANCIENT";
			case 2:
				return "LUNAR";
			case 3:
				return "ARCEUUS";
			default:
				return "UNKNOWN";
		}
	}

	private Set<String> deriveAccessibleRegions(Map<String, Boolean> quests, Map<String, Integer> levels)
	{
		Set<String> regions = new HashSet<>();
		regions.add("Misthalin");
		regions.add("Wilderness");
		if (Boolean.TRUE.equals(quests.get("Children of the Sun")))
		{
			regions.add("Varlamore");
		}
		if (Boolean.TRUE.equals(quests.get("Song of the Elves")))
		{
			regions.add("Prifddinas");
		}
		if (Boolean.TRUE.equals(quests.get("Sins of the Father")))
		{
			regions.add("Darkmeyer");
		}
		if (Boolean.TRUE.equals(quests.get("Dragon Slayer II")))
		{
			regions.add("Ungael");
			regions.add("Lithkren");
		}
		if (levels.getOrDefault("Sailing", 1) >= 1 && Boolean.TRUE.equals(quests.get("Pandemonium")))
		{
			regions.add("Sailing Oceans");
		}
		return regions;
	}

	private Set<String> deriveUnlockedTeleports(Map<String, Boolean> quests, Map<String, Boolean> diaries, Map<String, Integer> levels)
	{
		Set<String> tps = new HashSet<>();
		if (Boolean.TRUE.equals(diaries.get("ardougne_easy")))
		{
			tps.add("Ardougne Cloak");
		}
		if (Boolean.TRUE.equals(quests.get("Children of the Sun")))
		{
			tps.add("Quetzal Transport");
		}
		if (Boolean.TRUE.equals(quests.get("Sins of the Father")))
		{
			tps.add("Drakan's Medallion");
		}
		if (Boolean.TRUE.equals(quests.get("Monkey Madness II")))
		{
			tps.add("Royal Seed Pod");
		}
		if (levels.getOrDefault("Magic", 1) >= 55)
		{
			tps.add("High Level Alchemy");
		}
		return tps;
	}

	private Map<Integer, Integer> extractItemCounts(ItemContainer container)
	{
		if (container == null)
		{
			return Collections.emptyMap();
		}
		Map<Integer, Integer> counts = new HashMap<>();
		for (Item item : container.getItems())
		{
			if (item != null && item.getId() > 0 && item.getQuantity() > 0)
			{
				counts.merge(item.getId(), item.getQuantity(), Integer::sum);
			}
		}
		return counts;
	}
}
