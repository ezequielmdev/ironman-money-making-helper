package com.ck8.ironmanmoneymaking.revenants;

import com.ck8.ironmanmoneymaking.account.AccountSnapshot;
import com.ck8.ironmanmoneymaking.data.AncientArtefact;
import com.ck8.ironmanmoneymaking.data.MoneyMakingRepository;
import com.ck8.ironmanmoneymaking.data.RevenantProfile;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.Value;

/**
 * Exact Jagex/OSRS Wiki Revenants Drop & Ironman Profit Calculator
 * implementing Template:Revenants/Drops (rev 15434812).
 *
 * Formulas:
 *   s = floor(sqrt(combatLevel))
 *   A = floor(2200 / s)
 *   B = 15 + floor(((combatLevel + 60)^2) / 200)
 *   P(rare)     = 1 / A
 *   P(mediocre) = (min(A, B) - 1) / A
 *   P(coins)    = (A - min(A, B)) / A
 *   Guaranteed Revenant ether average = (2 + 2*(s + 1)) / 2 = s + 2
 *
 * Strictly separates:
 * - Reliable common loot (direct coins + High Alch common drops + Ali's Blood rune shop value)
 * - High-variance rare Ancient Artefact EV (never presented as guaranteed hourly cash!)
 * - Unconverted Ancient Artefacts currently owned in inventory/bank (never double-counted with received coins).
 */
@Singleton
public class RevenantProfitCalculator
{
	private final MoneyMakingRepository repository;

	@Inject
	public RevenantProfitCalculator(MoneyMakingRepository repository)
	{
		this.repository = repository;
	}

	public RevenantCalculationResult calculate(RevenantProfile rev, RevenantCalculationInput input)
	{
		int cb = Math.max(1, rev.getCombatLevel());
		int s = (int) Math.floor(Math.sqrt(cb));
		int a = Math.max(1, 2200 / Math.max(1, s));
		int b = 15 + (((cb + 60) * (cb + 60)) / 200);
		int minAB = Math.min(a, b);

		double pRare = 1.0 / a;
		double pMediocre = Math.max(0.0, (minAB - 1.0) / a);
		double pCoins = Math.max(0.0, (a - minAB) / (double) a);

		int kph = input.getKillsPerHour() > 0 ? input.getKillsPerHour() : rev.getEstimatedKillsPerHourMid();
		int alchCost = Math.max(0, input.getNatureRuneCostGp()) + (input.isFreeFireRunes() ? 0 : 25);

		// 1. Common direct coins (0 for Revenant dragon where B >= A)
		double avgCoinDrop = cb < 132 ? (1.0 + 25.0 * s) / 2.0 : 0.0;
		double expectedCommonCoinsPerKill = pCoins * avgCoinDrop;

		// 2. Common mediocre table Ironman liquid value (single conversion route per item!)
		// Exact weights out of 198 from Template:Revenants/Drops:
		double mediocreLiquidPerRoll =
			netAlch(43200, alchCost) * 1.0 * (30.0 / 198.0)     // Bracelet of ethereum (u)
			+ netAlch(4200, alchCost) * 4.0 * (10.0 / 198.0)    // Battlestaff (base HA; higher if orb-crafted)
			+ netAlch(21120, alchCost) * 2.0 * (4.0 / 198.0)    // Rune full helm
			+ netAlch(39000, alchCost) * 2.0 * (4.0 / 198.0)    // Rune platebody
			+ netAlch(38400, alchCost) * 2.0 * (4.0 / 198.0)    // Rune platelegs
			+ netAlch(32640, alchCost) * 2.0 * (4.0 / 198.0)    // Rune kiteshield
			+ netAlch(24900, alchCost) * 2.0 * (4.0 / 198.0)    // Rune warhammer
			+ netAlch(162000, alchCost) * 1.5 * (1.0 / 198.0)   // Dragon platelegs
			+ netAlch(162000, alchCost) * 1.5 * (1.0 / 198.0)   // Dragon plateskirt
			+ netAlch(18000, alchCost) * 2.0 * (2.0 / 198.0)    // Dragon dagger
			+ netAlch(60000, alchCost) * 2.0 * (2.0 / 198.0)    // Dragon longsword
			+ netAlch(400, alchCost) * 30.0 * (6.0 / 198.0)     // Dragonstone bolt tips
			+ netAlch(600, alchCost) * 4.5 * (6.0 / 198.0)      // Onyx bolt tips (raw HA floor)
			+ (200.0 * 75.0) * (10.0 / 198.0);                  // Blood runes (fixed 200 GP at Ali Morrisane)

		// Unskulled Dragon med helm on rare table (13/40 * 1/A), removed when skulled
		double dMedPerKill = input.isSkulled() ? 0.0 : pRare * (13.0 / 40.0) * netAlch(60000, alchCost);

		double commonGpPerKill = expectedCommonCoinsPerKill + (pMediocre * mediocreLiquidPerRoll) + dMedPerKill;

		// 3. Rare Ancient Artefacts EV (strictly separated from reliable common GP!)
		double artefactEvPerKill = 0.0;
		for (AncientArtefact art : repository.getRevenantsCatalog().getAncientArtefacts())
		{
			double weightRatio = input.isSkulled()
				? (art.getSkulledWeightOutOf22() / 22.0)
				: (art.getUnskulledWeightOutOf40() / 40.0);
			long unitGp = input.isUseEmblemTraderForArtefacts()
				? art.getEmblemTraderGp()
				: Math.max(0L, art.getHighAlchGp() - alchCost);
			artefactEvPerKill += pRare * weightRatio * unitGp;
		}

		// 4. Wilderness weapon unique roll probability (3/5 of unique table are weapons; 2/5 amulet of avarice)
		double uniqueDenomBase = 26.667;
		if (input.isSkulled())
		{
			uniqueDenomBase *= 0.55;
		}
		if (input.isOnRevenantsSlayerTask())
		{
			uniqueDenomBase *= 0.20; // 5x boost on Krystilia Revenants Slayer task
		}
		double uniqueTableChancePerKill = pRare / uniqueDenomBase;
		double anyWeaponPerKill = uniqueTableChancePerKill * (3.0 / 5.0);
		double chanceOneWeaponInHour = 1.0 - Math.pow(1.0 - anyWeaponPerKill, kph);

		double etherPerKill = s + 2.0;
		long commonHr = Math.round(commonGpPerKill * kph);
		long rareHr = Math.round(artefactEvPerKill * kph);
		long grossHr = commonHr + rareHr;
		long costsHr = Math.max(0L, input.getSupplyCostPerHourGp()) + Math.max(0L, input.getExpectedRiskLossPerHourGp());
		long netReliableHr = commonHr - costsHr;
		long netExpectedHr = grossHr - costsHr;

		double rareShare = grossHr > 0 ? ((double) rareHr / (double) grossHr) : 0.0;
		boolean highVariance = rareShare >= 0.30;
		String warning = highVariance
			? String.format("High variance: %.0f%% of expected GP depends on rare Ancient Artefacts (not guaranteed hourly cash).", rareShare * 100.0)
			: "Moderate variance: majority of GP comes from common alchables & coins.";

		return RevenantCalculationResult.builder()
			.revenant(rev)
			.killsPerHour(kph)
			.skulled(input.isSkulled())
			.onSlayerTask(input.isOnRevenantsSlayerTask())
			.formulaA(a)
			.formulaB(b)
			.rareTableChancePerKill(pRare)
			.mediocreTableChancePerKill(pMediocre)
			.coinsTableChancePerKill(pCoins)
			.anyWildernessWeaponChancePerKill(anyWeaponPerKill)
			.chanceAtLeastOneWeaponInHour(chanceOneWeaponInHour)
			.expectedEtherPerKill(etherPerKill)
			.expectedEtherPerHour(etherPerKill * kph)
			.commonGpPerKill(commonGpPerKill)
			.rareArtefactEvPerKill(artefactEvPerKill)
			.commonReliableGpPerHour(commonHr)
			.rareArtefactEvPerHour(rareHr)
			.grossExpectedGpPerHour(grossHr)
			.supplyAndRiskCostsPerHour(costsHr)
			.netReliableGpPerHour(netReliableHr)
			.netExpectedIncludingRaresGpPerHour(netExpectedHr)
			.rareShareOfGrossRatio(rareShare)
			.highLuckVariance(highVariance)
			.varianceWarning(warning)
			.build();
	}

	/**
	 * Compares all 11 documented Revenants for the current account's combat stats,
	 * skull preference, Slayer task state, and risk scenario.
	 */
	public List<RevenantCalculationResult> compareAllRevenants(
		AccountSnapshot account,
		boolean skulled,
		boolean onSlayerTask,
		boolean useEmblemTrader,
		long expectedRiskLossPerHourGp)
	{
		int ranged = account != null ? Math.max(1, account.getSkillLevel("Ranged")) : 70;
		int strength = account != null ? Math.max(1, account.getSkillLevel("Strength")) : 70;
		int offensive = Math.max(ranged, strength);

		List<RevenantCalculationResult> list = new ArrayList<>();
		for (RevenantProfile rev : repository.getRevenantsCatalog().getRevenants())
		{
			int kph;
			if (offensive >= 90)
			{
				kph = rev.getEstimatedKillsPerHourHigh();
			}
			else if (offensive >= 75)
			{
				kph = rev.getEstimatedKillsPerHourMid();
			}
			else
			{
				kph = rev.getEstimatedKillsPerHourBudget();
			}

			RevenantCalculationInput in = RevenantCalculationInput.builder()
				.revenantId(rev.getId())
				.killsPerHour(kph)
				.skulled(skulled)
				.onRevenantsSlayerTask(onSlayerTask)
				.useEmblemTraderForArtefacts(useEmblemTrader)
				.supplyCostPerHourGp(offensive >= 75 ? rev.getSupplyCostPerHourMid() : rev.getSupplyCostPerHourBudget())
				.expectedRiskLossPerHourGp(expectedRiskLossPerHourGp)
				.build();
			list.add(calculate(rev, in));
		}
		list.sort(Comparator.comparingLong(RevenantCalculationResult::getNetExpectedIncludingRaresGpPerHour).reversed());
		return list;
	}

	/**
	 * Audits unconverted Ancient Artefacts currently held in observed inventory/bank.
	 * Explicitly distinguishes unconverted artefacts from received coins (zero double-counting).
	 */
	public ArtefactHoldingsSummary auditOwnedArtefacts(AccountSnapshot account)
	{
		List<ArtefactHoldingLine> lines = new ArrayList<>();
		long totalEmblemTraderGp = 0L;
		long totalHighAlchGp = 0L;
		long totalChiselEther = 0L;
		int totalCount = 0;

		for (AncientArtefact art : repository.getRevenantsCatalog().getAncientArtefacts())
		{
			int qty = account != null ? account.getObservedItemCount(art.getItemId()) : 0;
			long traderTotal = qty * art.getEmblemTraderGp();
			long alchTotal = qty * art.getHighAlchGp();
			long etherTotal = (long) qty * art.getChiselEtherYield();
			totalEmblemTraderGp += traderTotal;
			totalHighAlchGp += alchTotal;
			totalChiselEther += etherTotal;
			totalCount += qty;
			lines.add(new ArtefactHoldingLine(art, qty, traderTotal, alchTotal, etherTotal));
		}
		return new ArtefactHoldingsSummary(lines, totalCount, totalEmblemTraderGp, totalHighAlchGp, totalChiselEther);
	}

	private double netAlch(int highAlchValue, int castCost)
	{
		return Math.max(0, highAlchValue - castCost);
	}

	@Value
	public static class ArtefactHoldingLine
	{
		AncientArtefact artefact;
		int ownedQuantity;
		long totalEmblemTraderGp;
		long totalHighAlchGp;
		long totalChiselEther;
	}

	@Value
	public static class ArtefactHoldingsSummary
	{
		List<ArtefactHoldingLine> lines;
		int totalArtefactsOwned;
		long totalPotentialEmblemTraderGp;
		long totalSafeHighAlchGp;
		long totalChiselEther;
	}
}
