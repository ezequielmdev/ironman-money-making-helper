package com.ck8.ironmanmoneymaking.profit;

import com.ck8.ironmanmoneymaking.data.MoneyMakingMethod;
import java.util.Map;
import javax.inject.Singleton;

/**
 * Core Real Ironman Profit Engine.
 *
 * Formula:
 *   Gross GP = Raw Coins + High Alchemy GP + NPC Shop GP + Artefact Conversion GP
 *   Effective Costs = Supply Costs + Replacement Costs
 *   Net GP = Gross GP - Effective Costs
 *
 * Strict invariants:
 * - Never counts Grand Exchange value as spendable Ironman GP.
 * - Each item has at most ONE conversion route per calculation (no HA + Shop double-counting).
 * - One-time and daily/passive activities are never falsely extrapolated into repeatable hourly GP/hr.
 */
@Singleton
public class IronmanProfitCalculator
{
	public ProfitBreakdown calculateMethodProfit(MoneyMakingMethod method)
	{
		return calculateMethodProfit(method, 0L);
	}

	public ProfitBreakdown calculateMethodProfit(MoneyMakingMethod method, long extraReplacementCostPerHour)
	{
		if (method == null)
		{
			return ProfitBreakdown.builder().geDisclaimer(ProfitBreakdown.GE_REFERENCE_DISCLAIMER).build();
		}

		long raw = Math.max(0L, method.getRawCoinsPerHour());
		long alch = Math.max(0L, method.getHighAlchGpPerHour());
		long shop = Math.max(0L, method.getNpcShopGpPerHour());
		long artefact = Math.max(0L, method.getArtefactConversionGpPerHour());
		long gross = raw + alch + shop + artefact;

		long supply = Math.max(0L, method.getSupplyCostsPerHour());
		long replacement = Math.max(0L, method.getReplacementCostsPerHour()) + Math.max(0L, extraReplacementCostPerHour);
		long effectiveCosts = supply + replacement;

		// For one-time or passive/daily methods, hourly liquid profit is strictly 0
		long net = (method.isOneTime() || method.isPassiveOrDaily())
			? 0L
			: (gross > 0 ? gross - effectiveCosts : method.getTypicalGpPerHour());

		long immediate = method.isOneTime() || method.isPassiveOrDaily()
			? 0L
			: (method.getImmediateGpPerHour() > 0 ? method.getImmediateGpPerHour() : Math.max(0L, net));

		long sustainable = method.isOneTime() || method.isPassiveOrDaily()
			? 0L
			: (method.getSustainableGpPerHour() > 0 ? method.getSustainableGpPerHour() : Math.max(0L, net));

		return ProfitBreakdown.builder()
			.rawGp(raw)
			.highAlchGp(alch)
			.npcShopGp(shop)
			.artefactConversionGp(artefact)
			.grossGp(gross)
			.supplyCostsGp(supply)
			.replacementCostsGp(replacement)
			.effectiveCostsGp(effectiveCosts)
			.netGp(net)
			.initialCapitalGp(Math.max(0L, method.getInitialCapitalGp()))
			.immediateGpPerHour(immediate)
			.sustainableGpPerHour(sustainable)
			.resourceSavingsGp(Math.max(0L, method.getResourceSavingsPerHour()))
			.geReferenceGp(Math.max(0L, method.getGeReferencePerHour()))
			.oneTime(method.isOneTime())
			.passiveOrDaily(method.isPassiveOrDaily())
			.gpPerExecution(Math.max(0L, method.getGpPerExecution()))
			.gpPerDay(Math.max(0L, method.getGpPerDay()))
			.geDisclaimer(ProfitBreakdown.GE_REFERENCE_DISCLAIMER)
			.build();
	}

	/**
	 * Computes net Ironman profit for an explicit item batch where each item ID maps to a SINGLE ConversionRoute.
	 * Prevents double-counting an item across multiple conversion routes.
	 */
	public ProfitBreakdown calculateSingleRouteBatch(
		long directCoins,
		Map<Integer, ItemConversionLine> uniqueItemRoutes,
		long totalSupplyCosts,
		long totalReplacementCosts,
		long geReferenceTotal)
	{
		long raw = Math.max(0L, directCoins);
		long alch = 0L;
		long shop = 0L;
		long artefact = 0L;
		long resourceSavings = 0L;

		if (uniqueItemRoutes != null)
		{
			for (ItemConversionLine line : uniqueItemRoutes.values())
			{
				if (line == null || line.getQuantity() <= 0 || line.getUnitGp() <= 0)
				{
					continue;
				}
				long subtotal = line.getQuantity() * line.getUnitGp();
				switch (line.getRoute())
				{
					case RAW_COINS:
						raw += subtotal;
						break;
					case HIGH_ALCHEMY:
					case PROCESS_THEN_ALCH:
						alch += subtotal;
						break;
					case NPC_SHOP:
						shop += subtotal;
						break;
					case ARTEFACT_EXCHANGE:
						artefact += subtotal;
						break;
					case RESERVE_RESOURCE_ONLY:
					default:
						resourceSavings += subtotal;
						break;
				}
			}
		}

		long gross = raw + alch + shop + artefact;
		long supply = Math.max(0L, totalSupplyCosts);
		long replacement = Math.max(0L, totalReplacementCosts);
		long effectiveCosts = supply + replacement;
		long net = gross - effectiveCosts;

		return ProfitBreakdown.builder()
			.rawGp(raw)
			.highAlchGp(alch)
			.npcShopGp(shop)
			.artefactConversionGp(artefact)
			.grossGp(gross)
			.supplyCostsGp(supply)
			.replacementCostsGp(replacement)
			.effectiveCostsGp(effectiveCosts)
			.netGp(net)
			.resourceSavingsGp(resourceSavings)
			.geReferenceGp(Math.max(0L, geReferenceTotal))
			.geDisclaimer(ProfitBreakdown.GE_REFERENCE_DISCLAIMER)
			.build();
	}

	@lombok.Value
	public static class ItemConversionLine
	{
		int itemId;
		long quantity;
		long unitGp;
		ConversionRoute route;
	}
}
