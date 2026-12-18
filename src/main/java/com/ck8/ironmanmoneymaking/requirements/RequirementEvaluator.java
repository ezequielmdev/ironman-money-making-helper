package com.ck8.ironmanmoneymaking.requirements;

import com.ck8.ironmanmoneymaking.account.AccountMode;
import com.ck8.ironmanmoneymaking.account.AccountSnapshot;
import com.ck8.ironmanmoneymaking.data.MoneyMakingMethod;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.inject.Singleton;

/**
 * Evaluates a MoneyMakingMethod against an AccountSnapshot without ever assuming
 * unknown requirements are satisfied.
 */
@Singleton
public class RequirementEvaluator
{
	private static final int ALMOST_UNLOCKED_MAX_LEVEL_GAP = 7;

	public RequirementEvaluation evaluate(MoneyMakingMethod method, AccountSnapshot account)
	{
		Map<String, Integer> missingSkills = new LinkedHashMap<>();
		List<String> missingQuests = new ArrayList<>();
		List<String> missingDiaries = new ArrayList<>();
		List<String> unknownChecks = new ArrayList<>();
		List<Integer> missingItems = new ArrayList<>();
		List<String> warnings = new ArrayList<>();
		long missingCapital = 0L;
		int totalGap = 0;

		if (method == null)
		{
			return RequirementEvaluation.builder()
				.status(RequirementStatus.UNKNOWN_REQUIREMENTS)
				.unknownChecks(java.util.Collections.singletonList("Method metadata unavailable"))
				.build();
		}

		if (account == null || !account.isLoggedIn())
		{
			unknownChecks.add("Log in to detect live skills, quests, diaries, and cash stack.");
			return RequirementEvaluation.builder()
				.status(RequirementStatus.UNKNOWN_REQUIREMENTS)
				.unknownChecks(unknownChecks)
				.build();
		}

		AccountMode mode = account.getAccountMode();
		boolean modeNotRecommended = false;
		if (mode.isHardcore() && (!method.isHcimSafe() || method.isWilderness()))
		{
			modeNotRecommended = true;
			warnings.add("Unsafe for Hardcore Ironman — death removes Hardcore status.");
		}
		if (mode.isUltimate() && !method.isUimViable())
		{
			modeNotRecommended = true;
			warnings.add("Not recommended for Ultimate Ironman due to banking reliance.");
		}
		if (mode.isGroup())
		{
			warnings.add("Group shared storage is not assumed accessible.");
		}

		// 1. Skills
		if (method.getRequiredSkills() != null)
		{
			for (Map.Entry<String, Integer> req : method.getRequiredSkills().entrySet())
			{
				int current = account.getSkillLevel(req.getKey());
				int needed = req.getValue() != null ? req.getValue() : 1;
				if (current < 0)
				{
					unknownChecks.add("Skill level unknown: " + req.getKey());
				}
				else if (current < needed)
				{
					int gap = needed - current;
					missingSkills.put(req.getKey(), gap);
					totalGap += gap;
				}
			}
		}

		// 2. Quests
		if (method.getRequiredQuests() != null)
		{
			for (String quest : method.getRequiredQuests())
			{
				Boolean done = account.isQuestCompleted(quest);
				if (done == null)
				{
					unknownChecks.add("Quest state unverified: " + quest);
				}
				else if (!done)
				{
					missingQuests.add(quest);
				}
			}
		}

		// 3. Diaries
		if (method.getRequiredDiaries() != null)
		{
			for (String diary : method.getRequiredDiaries())
			{
				Boolean done = account.isDiaryCompleted(diary);
				if (done == null)
				{
					unknownChecks.add("Diary state unverified: " + diary);
				}
				else if (!done)
				{
					missingDiaries.add(diary);
				}
			}
		}

		// 4. Special unlocks (verify Achievement Diary Cape automatically when observed or all 12 elites done)
		if (method.getRequiredUnlocks() != null && !method.getRequiredUnlocks().isEmpty())
		{
			for (String unlock : method.getRequiredUnlocks())
			{
				if (isSpecialUnlockVerified(unlock, account))
				{
					continue;
				}
				unknownChecks.add("Manual/untracked unlock: " + unlock);
			}
		}

		// 5. Required items / equipment (only checked if item IDs declared)
		if (method.getRequiredItemIds() != null && !method.getRequiredItemIds().isEmpty())
		{
			boolean bankAvailable = mode.isUltimate() || (account.getBankSnapshot() != null && account.getBankSnapshot().hasData());
			for (Integer itemId : method.getRequiredItemIds())
			{
				if (itemId == null || itemId <= 0)
				{
					continue;
				}
				if (account.getObservedItemCount(itemId) <= 0)
				{
					if (!bankAvailable)
					{
						unknownChecks.add("Open bank to verify required item #" + itemId);
					}
					else
					{
						missingItems.add(itemId);
					}
				}
			}
		}

		// 6. Capital check
		if (method.getInitialCapitalGp() > 0)
		{
			long cash = account.getLiquidCashStack();
			boolean bankScanned = mode.isUltimate() || (account.getBankSnapshot() != null && account.getBankSnapshot().hasData());
			if (cash < method.getInitialCapitalGp())
			{
				if (!bankScanned && cash == 0)
				{
					unknownChecks.add("Open bank to verify initial capital (" + method.getInitialCapitalGp() + " GP).");
				}
				else
				{
					missingCapital = method.getInitialCapitalGp() - cash;
				}
			}
		}

		// 7. Determine final status (strict precedence, never treating unknown as AVAILABLE)
		RequirementStatus status;
		boolean hasHardLock = !missingSkills.isEmpty() || !missingQuests.isEmpty() || !missingDiaries.isEmpty();
		if (modeNotRecommended)
		{
			status = RequirementStatus.NOT_RECOMMENDED_FOR_ACCOUNT_MODE;
		}
		else if (hasHardLock)
		{
			boolean almost = missingQuests.isEmpty() && missingDiaries.isEmpty()
				&& totalGap > 0 && totalGap <= ALMOST_UNLOCKED_MAX_LEVEL_GAP;
			status = almost ? RequirementStatus.ALMOST_UNLOCKED : RequirementStatus.LOCKED;
		}
		else if (!missingItems.isEmpty())
		{
			status = "REQUIRES_BANKED_SUPPLIES".equals(method.getSustainability())
				? RequirementStatus.MISSING_SUPPLIES
				: RequirementStatus.MISSING_EQUIPMENT;
		}
		else if (missingCapital > 0)
		{
			status = RequirementStatus.MISSING_CAPITAL;
		}
		else if (!unknownChecks.isEmpty())
		{
			status = RequirementStatus.UNKNOWN_REQUIREMENTS;
		}
		else
		{
			status = RequirementStatus.AVAILABLE;
		}

		return RequirementEvaluation.builder()
			.status(status)
			.missingSkillLevels(missingSkills)
			.missingQuests(missingQuests)
			.missingDiaries(missingDiaries)
			.unknownChecks(unknownChecks)
			.missingRequiredItems(missingItems)
			.warnings(warnings)
			.missingCapitalGp(missingCapital)
			.totalSkillLevelGap(totalGap)
			.build();
	}

	private static final String[] ALL_ELITE_DIARIES = {
		"ardougne_elite", "desert_elite", "falador_elite", "fremennik_elite",
		"kandarin_elite", "karamja_elite", "kourend_elite", "lumbridge_elite",
		"morytania_elite", "varrock_elite", "western_elite", "wilderness_elite"
	};

	private boolean isSpecialUnlockVerified(String unlock, AccountSnapshot account)
	{
		if (unlock == null || account == null || !account.isLoggedIn())
		{
			return false;
		}
		String lower = unlock.toLowerCase();
		if (lower.contains("achievement diary cape"))
		{
			if (account.hasItemAnywhere(19476) || account.hasItemAnywhere(13069))
			{
				return true;
			}
			for (String elite : ALL_ELITE_DIARIES)
			{
				if (!Boolean.TRUE.equals(account.isDiaryCompleted(elite)))
				{
					return false;
				}
			}
			return true;
		}
		return false;
	}
}
