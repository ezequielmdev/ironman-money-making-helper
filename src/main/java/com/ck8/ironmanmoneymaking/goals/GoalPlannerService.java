package com.ck8.ironmanmoneymaking.goals;

import com.ck8.ironmanmoneymaking.account.AccountSnapshot;
import com.ck8.ironmanmoneymaking.bank.BankValuationService;
import com.ck8.ironmanmoneymaking.data.MoneyMakingRepository;
import com.ck8.ironmanmoneymaking.recommendation.MethodRecommendation;
import com.ck8.ironmanmoneymaking.recommendation.RankingWeights;
import com.ck8.ironmanmoneymaking.recommendation.RecommendationEngine;
import com.ck8.ironmanmoneymaking.recommendation.SortMode;
import com.ck8.ironmanmoneymaking.requirements.RequirementStatus;
import java.util.ArrayList;
import java.util.List;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.Builder;
import lombok.Value;

/**
 * GP Goal Planner.
 * Separates liquid cash currently available from potential unconverted bank GP,
 * then builds a concrete action plan with top available methods and estimated hours.
 */
@Singleton
public class GoalPlannerService
{
	private final MoneyMakingRepository repository;
	private final RecommendationEngine recommendationEngine;

	@Inject
	public GoalPlannerService(MoneyMakingRepository repository, RecommendationEngine recommendationEngine)
	{
		this.repository = repository;
		this.recommendationEngine = recommendationEngine;
	}

	public GoalPlanResult buildPlan(
		GpGoal goal,
		AccountSnapshot account,
		BankValuationService.BankValuationSummary bankValuation,
		boolean hideWilderness)
	{
		long target = goal != null ? Math.max(0L, goal.getTargetGp()) : 0L;
		long liquid = account != null ? account.getLiquidCashStack() : 0L;
		long potentialBank = bankValuation != null ? bankValuation.getPotentialNetGp() : 0L;
		long missingLiquid = Math.max(0L, target - liquid);
		long missingAfterBankConversion = Math.max(0L, target - (liquid + potentialBank));
		double progressLiquidRatio = target > 0 ? Math.min(1.0, (double) liquid / target) : 1.0;

		List<MethodRecommendation> ranked = recommendationEngine.rankMethods(
			repository.getMethods(),
			account,
			SortMode.HIGHEST_NET_GP,
			RankingWeights.defaults(),
			hideWilderness,
			null,
			""
		);

		List<GoalMethodOption> options = new ArrayList<>();
		for (MethodRecommendation rec : ranked)
		{
			if (rec.getMethod().isOneTime() || rec.getMethod().isPassiveOrDaily())
			{
				continue;
			}
			if (rec.getEvaluation().getStatus() != RequirementStatus.AVAILABLE
				&& rec.getEvaluation().getStatus() != RequirementStatus.UNKNOWN_REQUIREMENTS)
			{
				continue;
			}
			long netHr = rec.getProfit().getNetGp();
			if (netHr <= 0)
			{
				continue;
			}
			double hoursFromLiquid = missingLiquid > 0 ? (double) missingLiquid / netHr : 0.0;
			double hoursAfterBank = missingAfterBankConversion > 0 ? (double) missingAfterBankConversion / netHr : 0.0;
			options.add(new GoalMethodOption(
				rec.getMethod().getId(),
				rec.getMethod().getName(),
				netHr,
				rec.getMethod().getInitialCapitalGp(),
				hoursFromLiquid,
				hoursAfterBank,
				rec.getEvaluation().getStatus()
			));
			if (options.size() >= 6)
			{
				break;
			}
		}

		return GoalPlanResult.builder()
			.goal(goal)
			.liquidCashGp(liquid)
			.potentialBankGp(potentialBank)
			.missingLiquidGp(missingLiquid)
			.missingAfterBankConversionGp(missingAfterBankConversion)
			.liquidProgressRatio(progressLiquidRatio)
			.recommendedOptions(options)
			.build();
	}

	@Value
	public static class GoalMethodOption
	{
		String methodId;
		String methodName;
		long netGpPerHour;
		long initialCapitalGp;
		double estimatedHoursFromLiquid;
		double estimatedHoursAfterBankConversion;
		RequirementStatus status;
	}

	@Value
	@Builder
	public static class GoalPlanResult
	{
		GpGoal goal;
		long liquidCashGp;
		long potentialBankGp;
		long missingLiquidGp;
		long missingAfterBankConversionGp;
		double liquidProgressRatio;
		List<GoalMethodOption> recommendedOptions;
	}
}
