package com.ck8.ironmanmoneymaking.wilderness;

import com.ck8.ironmanmoneymaking.account.AccountMode;
import com.ck8.ironmanmoneymaking.data.MoneyMakingMethod;
import com.ck8.ironmanmoneymaking.data.MoneyMakingRepository;
import com.ck8.ironmanmoneymaking.data.WildernessMethodInfo;
import com.ck8.ironmanmoneymaking.profit.IronmanProfitCalculator;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javax.inject.Inject;
import javax.inject.Singleton;

/**
 * Purely informative Wilderness vs. Safe-Alternative net profit & loss simulator.
 * Strictly compliant with Jagex & RuneLite PvP guidelines: no player detection,
 * no scouting, no attackable level alerts, no escape automation.
 */
@Singleton
public class WildernessRiskCalculator
{
	private final MoneyMakingRepository repository;
	private final IronmanProfitCalculator profitCalculator;

	@Inject
	public WildernessRiskCalculator(MoneyMakingRepository repository, IronmanProfitCalculator profitCalculator)
	{
		this.repository = repository;
		this.profitCalculator = profitCalculator;
	}

	public WildernessRiskAssessment assess(
		WildernessMethodInfo wildInfo,
		WildernessRiskScenario scenario,
		AccountMode accountMode)
	{
		long lossPerDeath = Math.max(0L, scenario.getGearReplacementCostGp())
			+ Math.max(0L, scenario.getEntryFeeGp())
			+ Math.max(0L, scenario.getAverageLootCarriedBeforeBankingGp());

		double deathsPerHr = Math.max(0.0, scenario.getExpectedDeathsPerHour());
		long expectedLossPerHr = Math.round(lossPerDeath * deathsPerHr);

		double lostMinutesPerHr = Math.min(55.0, deathsPerHr * Math.max(0.0, scenario.getReplacementTimeMinutesPerDeath()));
		double activeRatio = Math.max(0.05, (60.0 - lostMinutesPerHr) / 60.0);

		long effectiveGross = Math.round(wildInfo.getTypicalGrossGpPerHour() * activeRatio);
		long effectiveSupply = Math.round(wildInfo.getTypicalSupplyCostPerHour() * activeRatio);
		long netRiskAdjusted = effectiveGross - effectiveSupply - expectedLossPerHr;

		long bestSafeGp = 0L;
		String bestSafeName = "None";
		List<String> safeNames = new ArrayList<>();
		if (wildInfo.getSafeAlternativeMethodIds() != null)
		{
			for (String altId : wildInfo.getSafeAlternativeMethodIds())
			{
				Optional<MoneyMakingMethod> altOpt = repository.findMethodById(altId);
				if (altOpt.isPresent())
				{
					MoneyMakingMethod alt = altOpt.get();
					safeNames.add(alt.getName());
					long altNet = profitCalculator.calculateMethodProfit(alt).getNetGp();
					if (altNet > bestSafeGp)
					{
						bestSafeGp = altNet;
						bestSafeName = alt.getName();
					}
				}
			}
		}

		boolean hcim = accountMode != null && accountMode.isHardcore();
		String warning = hcim
			? "HARDCORE IRONMAN WARNING: " + wildInfo.getHcimWarning()
			: "Informative risk estimate based solely on your chosen death-rate scenario (" + String.format("%.2f", deathsPerHr) + " deaths/hr).";

		return WildernessRiskAssessment.builder()
			.wildernessMethod(wildInfo)
			.grossGpPerHour(effectiveGross)
			.supplyCostPerHour(effectiveSupply)
			.expectedDeathLossPerHour(expectedLossPerHr)
			.netRiskAdjustedGpPerHour(netRiskAdjusted)
			.effectiveActiveRatioAfterRegear(activeRatio)
			.bestSafeAlternativeGpPerHour(bestSafeGp)
			.bestSafeAlternativeName(bestSafeName)
			.netAdvantageOverSafeGpPerHour(netRiskAdjusted - bestSafeGp)
			.hcimCriticalWarning(hcim)
			.warningMessage(warning)
			.safeAlternativeNames(safeNames)
			.build();
	}
}
