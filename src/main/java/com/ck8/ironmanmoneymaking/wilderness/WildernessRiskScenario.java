package com.ck8.ironmanmoneymaking.wilderness;

import lombok.Builder;
import lombok.Value;

/**
 * Purely informative player-configured Wilderness loss scenario.
 * Never performs PvP scouting, PKer detection, or escape automation.
 */
@Value
@Builder
public class WildernessRiskScenario
{
	long gearReplacementCostGp;
	long entryFeeGp;
	long averageLootCarriedBeforeBankingGp;
	double expectedDeathsPerHour;
	double replacementTimeMinutesPerDeath;
	long manualRecordedLossesGp;
}
