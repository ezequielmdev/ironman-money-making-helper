package com.ck8.ironmanmoneymaking;

import com.ck8.ironmanmoneymaking.account.AccountMode;
import com.ck8.ironmanmoneymaking.account.AccountSnapshot;
import com.ck8.ironmanmoneymaking.account.BankSnapshot;
import com.ck8.ironmanmoneymaking.alchemy.AlchemyCalculator;
import com.ck8.ironmanmoneymaking.bank.BankValuationService;
import com.ck8.ironmanmoneymaking.data.CatalogItem;
import com.ck8.ironmanmoneymaking.data.MoneyMakingRepository;
import com.ck8.ironmanmoneymaking.data.NpcShop;
import com.ck8.ironmanmoneymaking.persistence.LocalStorageService;
import com.ck8.ironmanmoneymaking.profit.ConversionRoute;
import com.ck8.ironmanmoneymaking.protection.ResourceProtectionService;
import com.ck8.ironmanmoneymaking.shops.ShopPriceCalculator;
import com.ck8.ironmanmoneymaking.validation.DataValidationService;
import com.google.gson.Gson;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * Tests Bank-to-GP valuation, Smart Alchemy rune-saving equipment detection,
 * NPC Shop price decay vs fixed-price shops, and Resource Protection custom reserves.
 */
public class BankAlchemyShopsProtectionTest
{
	private MoneyMakingRepository repository;
	private LocalStorageService storageService;
	private ResourceProtectionService protectionService;
	private ShopPriceCalculator shopCalculator;
	private AlchemyCalculator alchemyCalculator;
	private BankValuationService bankValuationService;

	@Before
	public void setUp()
	{
		Gson gson = new Gson();
		repository = new MoneyMakingRepository(gson, new DataValidationService());
		repository.loadBundledCatalog();
		storageService = new LocalStorageService(gson);
		protectionService = new ResourceProtectionService(repository, storageService);
		shopCalculator = new ShopPriceCalculator(repository);
		alchemyCalculator = new AlchemyCalculator(repository, protectionService, shopCalculator);
		bankValuationService = new BankValuationService(repository, protectionService, alchemyCalculator, shopCalculator);
	}

	@Test
	public void testResourceProtectionCustomReserveExample2000BarsReserve1500()
	{
		// Exact prompt scenario: player owns 2,000 bars and sets minimum reserve of 1,500 -> surplus = 500
		protectionService.setCustomReserve(2363, 1500);
		ResourceProtectionService.ProtectedAssetEvaluation eval = protectionService.evaluate(2363, 2000);
		assertEquals(2000, eval.getOwnedQuantity());
		assertEquals(1500, eval.getReservedQuantity());
		assertEquals(500, eval.getAvailableSurplus());

		// Unique endgame drop (Enhanced crystal weapon seed) defaults to 0 liquidatable surplus
		ResourceProtectionService.ProtectedAssetEvaluation enh = protectionService.evaluate(25859, 1);
		assertEquals(0, enh.getAvailableSurplus());
		assertTrue(enh.isUniqueOrHardToReplace());
	}

	@Test
	public void testSmartAlchemyDetectsFireStaffAndBryophytasStaff()
	{
		Map<Integer, Integer> worn = new HashMap<>();
		worn.put(1387, 1);  // Staff of fire
		worn.put(22370, 1); // Bryophyta's staff (charged)
		AccountSnapshot snap = AccountSnapshot.builder().loggedIn(true).equipmentCounts(worn).build();

		AlchemyCalculator.RuneCostProfile profile = alchemyCalculator.detectRuneCostProfile(snap, 180, 5);
		assertTrue(profile.isHasUnlimitedFire());
		assertTrue(profile.isHasBryophytasStaff());
		// 180 * 14/15 = 168 GP per cast, 0 fire runes
		assertEquals(168, profile.getEffectiveCostPerCastGp());
	}

	@Test
	public void testNpcShopFixedPriceVsOverstockDecay()
	{
		CatalogItem bloodRune = repository.findItemById(565).orElseThrow(AssertionError::new);
		NpcShop ali = repository.getShops().stream()
			.filter(s -> "alis_discount_wares_runes".equals(s.getId())).findFirst().orElseThrow(AssertionError::new);

		ShopPriceCalculator.ShopSaleSimulation aliSim = shopCalculator.simulateSale(ali, bloodRune, 1000, 50, 180);
		assertEquals(200, aliSim.getFirstItemPriceGp());
		assertEquals(200, aliSim.getLastItemPriceGp());
		assertEquals(200_000L, aliSim.getTotalShopRevenueGp());

		// Martin Thwait starts at 60% (HA) and drops 2% (20 permille) per item overstock
		CatalogItem runeFullHelm = repository.findItemById(1163).orElseThrow(AssertionError::new);
		NpcShop martin = repository.getShops().stream()
			.filter(s -> "martin_thwait_rogues_den".equals(s.getId())).findFirst().orElseThrow(AssertionError::new);
		ShopPriceCalculator.ShopSaleSimulation martinSim = shopCalculator.simulateSale(martin, runeFullHelm, 5, 0, 180);
		assertEquals(21_120, martinSim.getFirstItemPriceGp());
		assertTrue("Overstock decay must lower last item price", martinSim.getLastItemPriceGp() < martinSim.getFirstItemPriceGp());
	}

	@Test
	public void testBankToGpSeparatesLiquidCashFromPotentialAndPicksBestSingleRoute()
	{
		Map<Integer, Integer> bankItems = new HashMap<>();
		bankItems.put(995, 250_000);   // Liquid cash
		bankItems.put(1127, 10);       // 10x Rune platebody -> Direct HA
		bankItems.put(1391, 50);       // 50x Battlestaff -> Process into Air battlestaff + HA beats raw HA
		bankItems.put(21807, 1);       // 1x Ancient emblem -> Emblem Trader 500k
		bankItems.put(25859, 1);       // 1x Enhanced crystal weapon seed -> Reserved (0 GP!)

		long oldEpoch = System.currentTimeMillis() - (60L * 60L * 1000L); // 1 hour ago (stale)
		BankSnapshot staleBank = new BankSnapshot(bankItems, oldEpoch, false, "CK8");
		assertTrue(staleBank.isStale(System.currentTimeMillis()));

		AccountSnapshot snap = AccountSnapshot.builder()
			.loggedIn(true)
			.accountMode(AccountMode.IRONMAN)
			.skillLevels(Collections.singletonMap("Crafting", 70))
			.equipmentCounts(Collections.singletonMap(1387, 1))
			.bankSnapshot(staleBank)
			.build();

		BankValuationService.BankValuationSummary summary = bankValuationService.evaluate(snap, 180, 5);
		assertEquals(250_000L, summary.getLiquidCashStackGp());
		assertFalse("Stale snapshot must not report fresh", summary.isBankFresh());
		assertEquals(500_000L, summary.getUnconvertedArtefactsGp());
		assertTrue(summary.getPotentialNetGp() > 1_200_000L);

		// Verify battlestaves selected PROCESS_THEN_ALCH over direct HA
		BankValuationService.BankItemValuation bstaff = summary.getItems().stream()
			.filter(i -> i.getItem().getItemId() == 1391).findFirst().orElseThrow(AssertionError::new);
		assertEquals(ConversionRoute.PROCESS_THEN_ALCH, bstaff.getRecommendedRoute());
	}
}
