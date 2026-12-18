package com.ck8.ironmanmoneymaking.profit;

import lombok.Builder;
import lombok.Value;

/**
 * Full breakdown of Real Ironman GP generation.
 * Strictly separates spendable liquid GP from non-monetary resource savings and GE reference value.
 */
@Value
@Builder
public class ProfitBreakdown
{
	public static final String GE_REFERENCE_DISCLAIMER = "GE reference value — not spendable Ironman GP";

	long rawGp;
	long highAlchGp;
	long npcShopGp;
	long artefactConversionGp;
	long grossGp;
	long supplyCostsGp;
	long replacementCostsGp;
	long effectiveCostsGp;
	long netGp;
	long initialCapitalGp;
	long immediateGpPerHour;
	long sustainableGpPerHour;
	long resourceSavingsGp;
	long geReferenceGp;
	boolean oneTime;
	boolean passiveOrDaily;
	long gpPerExecution;
	long gpPerDay;
	String geDisclaimer;
}
