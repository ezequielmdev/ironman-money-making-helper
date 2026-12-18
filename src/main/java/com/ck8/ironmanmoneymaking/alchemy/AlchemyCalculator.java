package com.ck8.ironmanmoneymaking.alchemy;

import com.ck8.ironmanmoneymaking.account.AccountSnapshot;
import com.ck8.ironmanmoneymaking.data.CatalogItem;
import com.ck8.ironmanmoneymaking.data.MoneyMakingRepository;
import com.ck8.ironmanmoneymaking.protection.ResourceProtectionService;
import com.ck8.ironmanmoneymaking.shops.ShopPriceCalculator;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.Builder;
import lombok.Value;

/**
 * Smart High Alchemy Calculator.
 * Detects fire-rune-saving equipment (Staff of fire, Smoke/Steam/Lava/Mystic fire staff, Tome of fire)
 * and Bryophyta's staff (1/15 chance to save a Nature rune), computes net profit and cast duration
 * (5 ticks = 3.0s per cast = 1,200 casts/hr), and compares against the best NPC shop price.
 * Strictly informative — never casts spells automatically.
 */
@Singleton
public class AlchemyCalculator
{
	public static final double CASTS_PER_HOUR = 1200.0;
	public static final int DEFAULT_NATURE_RUNE_COST = 180;
	public static final int DEFAULT_FIRE_RUNE_COST = 5;
	public static final int BRYOPHYTAS_STAFF_CHARGED_ID = 22370;
	public static final int TOME_OF_FIRE_ID = 20714;

	private static final Set<Integer> UNLIMITED_FIRE_ITEM_IDS = new HashSet<>(Arrays.asList(
		1387,  // Staff of fire
		1393,  // Fire battlestaff
		1401,  // Mystic fire staff
		3053,  // Lava battlestaff
		3054,  // Mystic lava staff
		11787, // Steam battlestaff
		11789, // Mystic steam staff
		11998, // Smoke battlestaff
		12000, // Mystic smoke staff
		TOME_OF_FIRE_ID
	));

	private final MoneyMakingRepository repository;
	private final ResourceProtectionService protectionService;
	private final ShopPriceCalculator shopPriceCalculator;

	@Inject
	public AlchemyCalculator(
		MoneyMakingRepository repository,
		ResourceProtectionService protectionService,
		ShopPriceCalculator shopPriceCalculator)
	{
		this.repository = repository;
		this.protectionService = protectionService;
		this.shopPriceCalculator = shopPriceCalculator;
	}

	public RuneCostProfile detectRuneCostProfile(AccountSnapshot account, int natureRuneCostGp, int fireRuneCostGp)
	{
		boolean unlimitedFire = false;
		boolean bryophytaStaff = false;
		String detectedItem = "None (using runes)";

		if (account != null)
		{
			for (int fireId : UNLIMITED_FIRE_ITEM_IDS)
			{
				if (account.hasItemAnywhere(fireId))
				{
					unlimitedFire = true;
					detectedItem = repository.findItemById(fireId).map(CatalogItem::getName).orElse("Fire staff / Tome of fire");
					break;
				}
			}
			if (account.hasItemAnywhere(BRYOPHYTAS_STAFF_CHARGED_ID))
			{
				bryophytaStaff = true;
				detectedItem = unlimitedFire ? detectedItem + " + Bryophyta's staff" : "Bryophyta's staff (1/15 nature save)";
			}
		}

		double effectiveNatureCost = bryophytaStaff ? natureRuneCostGp * (14.0 / 15.0) : natureRuneCostGp;
		double effectiveFireCost = unlimitedFire ? 0.0 : (5.0 * fireRuneCostGp);
		int costPerCast = (int) Math.round(effectiveNatureCost + effectiveFireCost);

		return new RuneCostProfile(unlimitedFire, bryophytaStaff, detectedItem, costPerCast, effectiveNatureCost, effectiveFireCost);
	}

	public AlchemyItemAnalysis analyzeItem(CatalogItem item, int ownedQty, RuneCostProfile costProfile, Map<Integer, Integer> customReserves)
	{
		ResourceProtectionService.ProtectedAssetEvaluation prot = protectionService.evaluate(item.getItemId(), ownedQty, customReserves);
		int alchableQty = prot.getAvailableSurplus();
		int unitHa = item.getHighAlch();
		int natureRunesNeeded = costProfile.isHasBryophytasStaff()
			? (int) Math.ceil(alchableQty * (14.0 / 15.0))
			: alchableQty;
		int fireRunesNeeded = costProfile.isHasUnlimitedFire() ? 0 : alchableQty * 5;

		long gross = (long) alchableQty * unitHa;
		long runeCost = (long) alchableQty * costProfile.getEffectiveCostPerCastGp();
		long net = gross - runeCost;
		double minutes = (alchableQty / CASTS_PER_HOUR) * 60.0;

		List<ShopPriceCalculator.ShopSaleSimulation> shopSims = shopPriceCalculator.compareShopsForItem(
			item, Math.max(1, Math.min(alchableQty, 50)), 0, costProfile.getEffectiveCostPerCastGp());
		long bestShopUnit = shopSims.isEmpty() ? 0L : shopSims.get(0).getFirstItemPriceGp();
		String bestShopName = shopSims.isEmpty() ? "None" : shopSims.get(0).getShop().getName();
		boolean shopBeatsAlch = bestShopUnit > (unitHa - costProfile.getEffectiveCostPerCastGp());

		return AlchemyItemAnalysis.builder()
			.item(item)
			.ownedQuantity(ownedQty)
			.reservedQuantity(prot.getReservedQuantity())
			.surplusQuantity(alchableQty)
			.highAlchUnitGp(unitHa)
			.natureRunesNeeded(natureRunesNeeded)
			.fireRunesNeeded(fireRunesNeeded)
			.runeCostPerCastGp(costProfile.getEffectiveCostPerCastGp())
			.grossRevenueGp(gross)
			.totalRuneCostGp(runeCost)
			.netRevenueGp(net)
			.estimatedMinutes(minutes)
			.bestShopName(bestShopName)
			.bestShopFirstUnitGp(bestShopUnit)
			.shopBeatsHighAlch(shopBeatsAlch)
			.protectedItem(prot.isProtectedItem())
			.warningMessage(prot.getWarningMessage())
			.build();
	}

	public List<AlchemyItemAnalysis> analyzeObservedItems(AccountSnapshot account, int natureRuneCostGp, int fireRuneCostGp)
	{
		RuneCostProfile profile = detectRuneCostProfile(account, natureRuneCostGp, fireRuneCostGp);
		Map<Integer, Integer> observed = account != null ? account.getAllObservedItems() : java.util.Collections.emptyMap();
		List<AlchemyItemAnalysis> list = new ArrayList<>();

		for (Map.Entry<Integer, Integer> entry : observed.entrySet())
		{
			if (entry.getValue() == null || entry.getValue() <= 0)
			{
				continue;
			}
			Optional<CatalogItem> opt = repository.findItemById(entry.getKey());
			if (opt.isPresent() && opt.get().isAlchable() && opt.get().getHighAlch() > 0)
			{
				AlchemyItemAnalysis analysis = analyzeItem(opt.get(), entry.getValue(), profile, null);
				if (analysis.getOwnedQuantity() > 0)
				{
					list.add(analysis);
				}
			}
		}

		list.sort(Comparator.comparingLong(AlchemyItemAnalysis::getNetRevenueGp).reversed());
		return list;
	}

	@Value
	public static class RuneCostProfile
	{
		boolean hasUnlimitedFire;
		boolean hasBryophytasStaff;
		String detectedEquipmentSummary;
		int effectiveCostPerCastGp;
		double effectiveNatureCostGp;
		double effectiveFireCostGp;
	}

	@Value
	@Builder
	public static class AlchemyItemAnalysis
	{
		CatalogItem item;
		int ownedQuantity;
		int reservedQuantity;
		int surplusQuantity;
		int highAlchUnitGp;
		int natureRunesNeeded;
		int fireRunesNeeded;
		int runeCostPerCastGp;
		long grossRevenueGp;
		long totalRuneCostGp;
		long netRevenueGp;
		double estimatedMinutes;
		String bestShopName;
		long bestShopFirstUnitGp;
		boolean shopBeatsHighAlch;
		boolean protectedItem;
		String warningMessage;
	}
}
