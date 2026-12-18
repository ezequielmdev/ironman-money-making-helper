package com.ck8.ironmanmoneymaking.sailing;

import com.ck8.ironmanmoneymaking.account.AccountSnapshot;
import com.ck8.ironmanmoneymaking.data.MoneyMakingRepository;
import com.ck8.ironmanmoneymaking.data.SailingMethodInfo;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.Builder;
import lombok.Value;

/**
 * Evaluates 2025-2026 Sailing money making activities (all 8 Shipwreck Salvaging tiers,
 * Port Roberts stalls, Charred Island Runite, Deep Sea Trawling, Grimstone Island),
 * strictly separating spendable Ironman GP from non-monetary maritime resources.
 */
@Singleton
public class SailingMoneyMakingService
{
	private final MoneyMakingRepository repository;

	@Inject
	public SailingMoneyMakingService(MoneyMakingRepository repository)
	{
		this.repository = repository;
	}

	public List<SailingEvaluation> evaluateForAccount(AccountSnapshot account)
	{
		int sailingLvl = account != null && account.isLoggedIn() ? Math.max(1, account.getSailingLevel()) : -1;
		int conLvl = account != null && account.isLoggedIn() ? Math.max(1, account.getSkillLevel("Construction")) : -1;
		int magicLvl = account != null && account.isLoggedIn() ? Math.max(1, account.getSkillLevel("Magic")) : -1;
		Boolean pandemonium = account != null ? account.isQuestCompleted("Pandemonium") : null;

		List<SailingEvaluation> list = new ArrayList<>();
		for (SailingMethodInfo info : repository.getSailingMethods())
		{
			boolean sailingMet = sailingLvl >= info.getRequiredSailingLevel();
			boolean conMet = conLvl < 0 || conLvl >= info.getRecommendedConstructionLevel();
			boolean canAlchAtSea = magicLvl >= 55;
			boolean questMet = pandemonium == null || pandemonium;

			long spendableGross = info.getDirectGpPerHour() + (canAlchAtSea || magicLvl < 0 ? info.getHighAlchGpPerHour() : 0L);
			long spendableNet = Math.max(0L, spendableGross - info.getUpkeepCostPerHour());

			String status;
			if (sailingLvl < 0)
			{
				status = "UNKNOWN";
			}
			else if (!questMet)
			{
				status = "LOCKED (Pandemonium quest)";
			}
			else if (!sailingMet)
			{
				int gap = info.getRequiredSailingLevel() - sailingLvl;
				status = gap <= 5 ? "ALMOST (" + gap + " Sailing lvls)" : "LOCKED (Need " + info.getRequiredSailingLevel() + " Sailing)";
			}
			else if (info.isProfitableAlchingTier() && !canAlchAtSea)
			{
				status = "UNLOCKED (55 Magic rec. for Alch)";
			}
			else if (!conMet)
			{
				status = "UNLOCKED (" + info.getRecommendedConstructionLevel() + " Con rec. for upgrades)";
			}
			else
			{
				status = "AVAILABLE";
			}

			list.add(SailingEvaluation.builder()
				.info(info)
				.unlocked(sailingMet && questMet)
				.statusLabel(status)
				.spendableNetGpPerHour(spendableNet)
				.nonMonetaryResourceValuePerHour(info.getResourceValuePerHour())
				.sailingLevelGap(sailingLvl < 0 ? 0 : Math.max(0, info.getRequiredSailingLevel() - sailingLvl))
				.build());
		}

		list.sort(Comparator.comparingInt((SailingEvaluation e) -> e.getInfo().getRequiredSailingLevel()));
		return list;
	}

	@Value
	@Builder
	public static class SailingEvaluation
	{
		SailingMethodInfo info;
		boolean unlocked;
		String statusLabel;
		long spendableNetGpPerHour;
		long nonMonetaryResourceValuePerHour;
		int sailingLevelGap;
	}
}
