package com.ck8.ironmanmoneymaking.bank;

import com.ck8.ironmanmoneymaking.account.AccountSnapshot;
import com.ck8.ironmanmoneymaking.account.BankSnapshot;
import com.ck8.ironmanmoneymaking.alchemy.AlchemyCalculator;
import com.ck8.ironmanmoneymaking.data.AncientArtefact;
import com.ck8.ironmanmoneymaking.data.CatalogItem;
import com.ck8.ironmanmoneymaking.data.MoneyMakingRepository;
import com.ck8.ironmanmoneymaking.profit.ConversionRoute;
import com.ck8.ironmanmoneymaking.protection.ResourceProtectionService;
import com.ck8.ironmanmoneymaking.shops.ShopPriceCalculator;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.Builder;
import lombok.Value;

/**
 * Bank-to-GP Valuation Service.
 * Evaluates observed bank & inventory surplus across 4 mutually exclusive conversion routes:
 *   1. Direct High Alchemy
 *   2. NPC Shop Sale
 *   3. Process-then-Convert (e.g. Battlestaff -> Air battlestaff, Onyx bolt tips -> Onyx bolts (e), Runite bar -> Rune shortsword)
 *   4. Reserve for future goals
 *
 * Strictly guarantees:
 * - Each item enters total potential GP via AT MOST ONE route (zero double-counting).
 * - Potential GP is NEVER presented as spendable liquid cash.
 * - Stale bank timestamps are explicitly surfaced.
 */
@Singleton
public class BankValuationService
{
	private final MoneyMakingRepository repository;
	private final ResourceProtectionService protectionService;
	private final AlchemyCalculator alchemyCalculator;
	private final ShopPriceCalculator shopPriceCalculator;

	@Inject
	public BankValuationService(
		MoneyMakingRepository repository,
		ResourceProtectionService protectionService,
		AlchemyCalculator alchemyCalculator,
		ShopPriceCalculator shopPriceCalculator)
	{
		this.repository = repository;
		this.protectionService = protectionService;
		this.alchemyCalculator = alchemyCalculator;
		this.shopPriceCalculator = shopPriceCalculator;
	}

	public BankValuationSummary evaluate(AccountSnapshot account, int natureRuneCostGp, int fireRuneCostGp)
	{
		long now = System.currentTimeMillis();
		BankSnapshot bank = account != null ? account.getBankSnapshot() : BankSnapshot.empty();
		boolean hasBankData = bank != null && bank.hasData();
		boolean bankFresh = bank != null && bank.isFresh(now);

		AlchemyCalculator.RuneCostProfile runeProfile = alchemyCalculator.detectRuneCostProfile(account, natureRuneCostGp, fireRuneCostGp);
		Map<Integer, Integer> observed = account != null ? account.getAllObservedItems() : java.util.Collections.emptyMap();

		Map<Integer, AncientArtefact> artefactById = new HashMap<>();
		for (AncientArtefact a : repository.getRevenantsCatalog().getAncientArtefacts())
		{
			artefactById.put(a.getItemId(), a);
		}

		List<BankItemValuation> valuations = new ArrayList<>();
		long totalPotentialGross = 0L;
		long totalConversionCosts = 0L;
		long totalPotentialNet = 0L;
		long totalArtefactPotential = 0L;
		double totalEstimatedMinutes = 0.0;

		for (Map.Entry<Integer, Integer> entry : observed.entrySet())
		{
			int itemId = entry.getKey();
			int owned = entry.getValue() != null ? entry.getValue() : 0;
			if (owned <= 0 || itemId == AccountSnapshot.COINS_ITEM_ID)
			{
				continue;
			}

			Optional<CatalogItem> itemOpt = repository.findItemById(itemId);
			if (!itemOpt.isPresent())
			{
				continue;
			}
			CatalogItem item = itemOpt.get();
			ResourceProtectionService.ProtectedAssetEvaluation prot = protectionService.evaluate(itemId, owned);
			int surplus = prot.getAvailableSurplus();
			if (surplus <= 0)
			{
				valuations.add(BankItemValuation.builder()
					.item(item)
					.ownedQuantity(owned)
					.reservedQuantity(prot.getReservedQuantity())
					.surplusQuantity(0)
					.recommendedRoute(ConversionRoute.RESERVE_RESOURCE_ONLY)
					.potentialGrossGp(0L)
					.conversionCostGp(0L)
					.potentialNetGp(0L)
					.estimatedMinutes(0.0)
					.missingRequirementNote(prot.getWarningMessage())
					.build());
				continue;
			}

			// Route A: Ancient Artefact (Emblem Trader 100% vs safe HA 60%)
			if (artefactById.containsKey(itemId))
			{
				AncientArtefact art = artefactById.get(itemId);
				long artGp = (long) surplus * art.getEmblemTraderGp();
				totalPotentialGross += artGp;
				totalPotentialNet += artGp;
				totalArtefactPotential += artGp;
				valuations.add(BankItemValuation.builder()
					.item(item)
					.ownedQuantity(owned)
					.reservedQuantity(prot.getReservedQuantity())
					.surplusQuantity(surplus)
					.recommendedRoute(ConversionRoute.ARTEFACT_EXCHANGE)
					.potentialGrossGp(artGp)
					.conversionCostGp(0L)
					.potentialNetGp(artGp)
					.estimatedMinutes(5.0)
					.missingRequirementNote("Exchange at Emblem Trader in Revenant Caves (BH world) or HA for 60% safely.")
					.build());
				continue;
			}

			// Compare Direct High Alch vs NPC Shop vs Process-then-Alch (SINGLE winning route!)
			long directHaGross = item.isAlchable() ? (long) surplus * item.getHighAlch() : 0L;
			long directHaCost = item.isAlchable() ? (long) surplus * runeProfile.getEffectiveCostPerCastGp() : 0L;
			long directHaNet = Math.max(0L, directHaGross - directHaCost);

			List<ShopPriceCalculator.ShopSaleSimulation> shops = shopPriceCalculator.compareShopsForItem(
				item, Math.min(surplus, 100), 0, runeProfile.getEffectiveCostPerCastGp());
			long shopNet = 0L;
			String bestShopLabel = "";
			if (!shops.isEmpty())
			{
				ShopPriceCalculator.ShopSaleSimulation topShop = shops.get(0);
				// For fixed-price shops (delta=0), scale cleanly across full surplus
				shopNet = topShop.getShop().getDeltaPermille() == 0
					? (long) surplus * topShop.getFirstItemPriceGp()
					: Math.round(topShop.getAveragePriceGp() * surplus);
				bestShopLabel = topShop.getShop().getName();
			}

			long procGross = 0L;
			long procCost = 0L;
			long procNet = 0L;
			String procMissing = "";
			if (item.getProcessingOutputItemId() > 0 && item.getProcessingInputQuantity() > 0)
			{
				Optional<CatalogItem> outOpt = repository.findItemById(item.getProcessingOutputItemId());
				if (outOpt.isPresent())
				{
					int outputs = surplus / item.getProcessingInputQuantity();
					if (outputs > 0)
					{
						procGross = (long) outputs * outOpt.get().getHighAlch();
						procCost = (long) outputs * (runeProfile.getEffectiveCostPerCastGp() + Math.max(0, item.getProcessingExtraCostGp()));
						procNet = Math.max(0L, procGross - procCost);
						if (account != null && account.isLoggedIn() && item.getProcessingLevel() > 0)
						{
							int playerLvl = account.getSkillLevel(item.getProcessingSkill());
							if (playerLvl >= 0 && playerLvl < item.getProcessingLevel())
							{
								procMissing = "Needs " + item.getProcessingLevel() + " " + item.getProcessingSkill()
									+ " (you: " + playerLvl + ") to process into " + outOpt.get().getName();
							}
						}
					}
				}
			}

			// Pick single highest-net route
			ConversionRoute winner = ConversionRoute.RESERVE_RESOURCE_ONLY;
			long winGross = 0L;
			long winCost = 0L;
			long winNet = 0L;
			double winMinutes = 0.0;
			String note = prot.getWarningMessage();

			if (procNet >= directHaNet && procNet >= shopNet && procNet > 0)
			{
				winner = ConversionRoute.PROCESS_THEN_ALCH;
				winGross = procGross;
				winCost = procCost;
				winNet = procNet;
				int outputs = surplus / Math.max(1, item.getProcessingInputQuantity());
				winMinutes = (outputs / AlchemyCalculator.CASTS_PER_HOUR) * 60.0 + (outputs / 1000.0) * 15.0;
				note = !procMissing.isEmpty() ? procMissing : "Process into " + item.getProcessingOutputName() + " then High Alch";
			}
			else if (directHaNet >= shopNet && directHaNet > 0)
			{
				winner = ConversionRoute.HIGH_ALCHEMY;
				winGross = directHaGross;
				winCost = directHaCost;
				winNet = directHaNet;
				winMinutes = (surplus / AlchemyCalculator.CASTS_PER_HOUR) * 60.0;
			}
			else if (shopNet > 0)
			{
				winner = ConversionRoute.NPC_SHOP;
				winGross = shopNet;
				winCost = 0L;
				winNet = shopNet;
				winMinutes = Math.max(1.0, surplus / 500.0);
				note = "Sell to " + bestShopLabel;
			}

			if (winNet > 0)
			{
				totalPotentialGross += winGross;
				totalConversionCosts += winCost;
				totalPotentialNet += winNet;
				totalEstimatedMinutes += winMinutes;
			}

			valuations.add(BankItemValuation.builder()
				.item(item)
				.ownedQuantity(owned)
				.reservedQuantity(prot.getReservedQuantity())
				.surplusQuantity(surplus)
				.recommendedRoute(winner)
				.directHighAlchNetGp(directHaNet)
				.npcShopNetGp(shopNet)
				.processThenAlchNetGp(procNet)
				.potentialGrossGp(winGross)
				.conversionCostGp(winCost)
				.potentialNetGp(winNet)
				.estimatedMinutes(winMinutes)
				.missingRequirementNote(note)
				.build());
		}

		valuations.sort(Comparator.comparingLong(BankItemValuation::getPotentialNetGp).reversed());

		return BankValuationSummary.builder()
			.liquidCashStackGp(account != null ? account.getLiquidCashStack() : 0L)
			.potentialGrossGp(totalPotentialGross)
			.totalConversionCostsGp(totalConversionCosts)
			.potentialNetGp(totalPotentialNet)
			.unconvertedArtefactsGp(totalArtefactPotential)
			.totalEstimatedConversionMinutes(totalEstimatedMinutes)
			.bankObserved(hasBankData)
			.bankFresh(bankFresh)
			.bankObservedTimestamp(bank != null ? bank.getObservedIsoTimestamp() : "Never")
			.items(valuations)
			.build();
	}

	@Value
	@Builder
	public static class BankItemValuation
	{
		CatalogItem item;
		int ownedQuantity;
		int reservedQuantity;
		int surplusQuantity;
		ConversionRoute recommendedRoute;
		long directHighAlchNetGp;
		long npcShopNetGp;
		long processThenAlchNetGp;
		long potentialGrossGp;
		long conversionCostGp;
		long potentialNetGp;
		double estimatedMinutes;
		String missingRequirementNote;
	}

	@Value
	@Builder
	public static class BankValuationSummary
	{
		long liquidCashStackGp;
		long potentialGrossGp;
		long totalConversionCostsGp;
		long potentialNetGp;
		long unconvertedArtefactsGp;
		double totalEstimatedConversionMinutes;
		boolean bankObserved;
		boolean bankFresh;
		String bankObservedTimestamp;
		List<BankItemValuation> items;
	}
}
