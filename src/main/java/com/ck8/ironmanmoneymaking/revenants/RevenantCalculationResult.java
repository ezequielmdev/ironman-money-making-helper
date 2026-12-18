package com.ck8.ironmanmoneymaking.revenants;

import com.ck8.ironmanmoneymaking.data.RevenantProfile;
import lombok.Builder;
import lombok.Value;

/**
 * Probabilistic Revenant Ironman GP breakdown strictly separating reliable common income
 * from high-variance rare artefact EV and Wilderness weapon odds.
 */
@Value
@Builder
public class RevenantCalculationResult
{
	RevenantProfile revenant;
	int killsPerHour;
	boolean skulled;
	boolean onSlayerTask;

	// Exact Jagex drop table parameters
	int formulaA;
	int formulaB;
	double rareTableChancePerKill;
	double mediocreTableChancePerKill;
	double coinsTableChancePerKill;
	double anyWildernessWeaponChancePerKill;
	double chanceAtLeastOneWeaponInHour;

	// Per-kill and per-hour Ironman GP breakdown
	double expectedEtherPerKill;
	double expectedEtherPerHour;
	double commonGpPerKill;
	double rareArtefactEvPerKill;
	long commonReliableGpPerHour;
	long rareArtefactEvPerHour;
	long grossExpectedGpPerHour;
	long supplyAndRiskCostsPerHour;
	long netReliableGpPerHour;
	long netExpectedIncludingRaresGpPerHour;

	// Variance & luck transparency
	double rareShareOfGrossRatio;
	boolean highLuckVariance;
	String varianceWarning;
}
