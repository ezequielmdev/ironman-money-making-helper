package com.ck8.ironmanmoneymaking.revenants;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class RevenantCalculationInput
{
	String revenantId;
	int killsPerHour;
	boolean skulled;
	boolean onRevenantsSlayerTask;
	@Builder.Default
	boolean useEmblemTraderForArtefacts = true; // false = High Alch (60% safe), true = Emblem Trader (100% BH world)
	@Builder.Default
	long supplyCostPerHourGp = 35_000L;
	@Builder.Default
	long expectedRiskLossPerHourGp = 0L;
	@Builder.Default
	int natureRuneCostGp = 180;
	@Builder.Default
	boolean freeFireRunes = true;
}
