package com.ck8.ironmanmoneymaking.account;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import lombok.Builder;
import lombok.Value;

/**
 * Immutable local snapshot of the logged-in account's legitimately detectable state.
 * Unknown fields remain empty/unset rather than being assumed satisfied.
 */
@Value
@Builder(toBuilder = true)
public class AccountSnapshot
{
	public static final int COINS_ITEM_ID = 995;

	@Builder.Default
	String characterName = "";

	@Builder.Default
	String profileKey = "default";

	@Builder.Default
	boolean loggedIn = false;

	@Builder.Default
	AccountMode accountMode = AccountMode.UNKNOWN;

	@Builder.Default
	int combatLevel = 3;

	@Builder.Default
	int totalLevel = 0;

	@Builder.Default
	Map<String, Integer> skillLevels = Collections.emptyMap();

	@Builder.Default
	Map<String, Integer> skillExperience = Collections.emptyMap();

	/**
	 * Map of Quest name (normalized lower-case or official name) -> true if FINISHED, false if NOT_STARTED/IN_PROGRESS.
	 * Absent keys mean the quest state could not be determined.
	 */
	@Builder.Default
	Map<String, Boolean> completedQuests = Collections.emptyMap();

	/**
	 * Map of diary identifier (e.g. "wilderness_medium", "ardougne_medium", "varrock_hard") -> completed boolean.
	 */
	@Builder.Default
	Map<String, Boolean> completedDiaries = Collections.emptyMap();

	@Builder.Default
	int combatAchievementTier = 0;

	@Builder.Default
	Map<Integer, Integer> inventoryCounts = Collections.emptyMap();

	@Builder.Default
	Map<Integer, Integer> equipmentCounts = Collections.emptyMap();

	/**
	 * Optional user-declared UIM storage (e.g. looting bag / stash / death storage) — never assumed for GIM.
	 */
	@Builder.Default
	Map<Integer, Integer> uimManualStorageCounts = Collections.emptyMap();

	@Builder.Default
	BankSnapshot bankSnapshot = BankSnapshot.empty();

	/**
	 * Current spellbook name ("STANDARD", "ANCIENT", "LUNAR", "ARCEUUS", or "UNKNOWN").
	 */
	@Builder.Default
	String activeSpellbook = "UNKNOWN";

	@Builder.Default
	Set<String> unlockedTeleports = Collections.emptySet();

	@Builder.Default
	Set<String> accessibleRegions = Collections.emptySet();

	@Builder.Default
	String currentSlayerTask = "";

	@Builder.Default
	int slayerTaskRemaining = 0;

	@Builder.Default
	long snapshotEpochMs = 0L;

	public static AccountSnapshot loggedOut()
	{
		return AccountSnapshot.builder().loggedIn(false).build();
	}

	public int getSkillLevel(String skillName)
	{
		if (skillName == null || skillLevels == null)
		{
			return -1;
		}
		Integer direct = skillLevels.get(skillName);
		if (direct != null)
		{
			return direct;
		}
		for (Map.Entry<String, Integer> entry : skillLevels.entrySet())
		{
			if (entry.getKey().equalsIgnoreCase(skillName))
			{
				return entry.getValue();
			}
		}
		return -1;
	}

	public int getSailingLevel()
	{
		return getSkillLevel("Sailing");
	}

	public int getSlayerLevel()
	{
		return getSkillLevel("Slayer");
	}

	public Boolean isQuestCompleted(String questName)
	{
		if (questName == null || completedQuests == null)
		{
			return null;
		}
		Boolean direct = completedQuests.get(questName);
		if (direct != null)
		{
			return direct;
		}
		for (Map.Entry<String, Boolean> entry : completedQuests.entrySet())
		{
			if (entry.getKey().equalsIgnoreCase(questName))
			{
				return entry.getValue();
			}
		}
		return null;
	}

	public Boolean isDiaryCompleted(String diaryKey)
	{
		if (diaryKey == null || completedDiaries == null)
		{
			return null;
		}
		Boolean direct = completedDiaries.get(diaryKey);
		if (direct != null)
		{
			return direct;
		}
		for (Map.Entry<String, Boolean> entry : completedDiaries.entrySet())
		{
			if (entry.getKey().equalsIgnoreCase(diaryKey))
			{
				return entry.getValue();
			}
		}
		return null;
	}

	/**
	 * Returns liquid cash stack currently detected across inventory and (for non-UIM) observed bank.
	 * Never includes potential alch/shop value.
	 */
	public long getLiquidCashStack()
	{
		long total = inventoryCounts.getOrDefault(COINS_ITEM_ID, 0);
		if (!accountMode.isUltimate() && bankSnapshot != null && bankSnapshot.hasData())
		{
			total += bankSnapshot.getCount(COINS_ITEM_ID);
		}
		if (accountMode.isUltimate() && uimManualStorageCounts != null)
		{
			total += uimManualStorageCounts.getOrDefault(COINS_ITEM_ID, 0);
		}
		return total;
	}

	/**
	 * Returns total observed quantity of an item across inventory, equipment, and bank (or UIM manual storage).
	 */
	public int getObservedItemCount(int itemId)
	{
		int count = inventoryCounts.getOrDefault(itemId, 0) + equipmentCounts.getOrDefault(itemId, 0);
		if (accountMode.isUltimate())
		{
			count += uimManualStorageCounts.getOrDefault(itemId, 0);
		}
		else if (bankSnapshot != null && bankSnapshot.hasData())
		{
			count += bankSnapshot.getCount(itemId);
		}
		return count;
	}

	public boolean isEquipped(int itemId)
	{
		return equipmentCounts.getOrDefault(itemId, 0) > 0;
	}

	public boolean hasItemAnywhere(int itemId)
	{
		return getObservedItemCount(itemId) > 0;
	}

	/**
	 * Aggregates all observed items into a single mutable map for bank/alchemy valuation.
	 */
	public Map<Integer, Integer> getAllObservedItems()
	{
		Map<Integer, Integer> merged = new HashMap<>();
		inventoryCounts.forEach((k, v) -> merged.merge(k, v, Integer::sum));
		equipmentCounts.forEach((k, v) -> merged.merge(k, v, Integer::sum));
		if (accountMode.isUltimate())
		{
			uimManualStorageCounts.forEach((k, v) -> merged.merge(k, v, Integer::sum));
		}
		else if (bankSnapshot != null && bankSnapshot.hasData())
		{
			bankSnapshot.getItemCounts().forEach((k, v) -> merged.merge(k, v, Integer::sum));
		}
		return merged;
	}

	public boolean isOnRevenantsSlayerTask()
	{
		return currentSlayerTask != null
			&& currentSlayerTask.toLowerCase().contains("revenant")
			&& slayerTaskRemaining > 0;
	}

	public Set<String> getEffectiveRegions()
	{
		return accessibleRegions != null ? accessibleRegions : new HashSet<>();
	}
}
