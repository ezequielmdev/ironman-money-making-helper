package com.ck8.ironmanmoneymaking.recommendation;

import com.ck8.ironmanmoneymaking.config.IronmanMoneyMakingConfig;
import lombok.Builder;
import lombok.Value;

/**
 * User-configurable weights for the Smart Money Finder scoring equation.
 * All weights are normalized internally so the final score sits cleanly in [0, 100].
 */
@Value
@Builder
public class RankingWeights
{
	@Builder.Default
	double netGpWeight = 0.55;
	@Builder.Default
	double availabilityWeight = 0.22;
	@Builder.Default
	double sustainabilityWeight = 0.10;
	@Builder.Default
	double lowIntensityWeight = 0.04;
	@Builder.Default
	double xpSynergyWeight = 0.05;
	@Builder.Default
	double safetyWeight = 0.04;

	public static RankingWeights defaults()
	{
		return RankingWeights.builder().build();
	}

	public static RankingWeights fromConfig(IronmanMoneyMakingConfig config)
	{
		if (config == null)
		{
			return defaults();
		}
		return RankingWeights.builder()
			.netGpWeight(config.weightNetGp() / 100.0)
			.availabilityWeight(config.weightAvailability() / 100.0)
			.sustainabilityWeight(config.weightSustainability() / 100.0)
			.lowIntensityWeight(config.weightLowIntensity() / 100.0)
			.xpSynergyWeight(config.weightXpSynergy() / 100.0)
			.safetyWeight(config.weightSafety() / 100.0)
			.build();
	}
}
