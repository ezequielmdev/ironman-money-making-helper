package com.ck8.ironmanmoneymaking;

import com.ck8.ironmanmoneymaking.account.AccountMode;
import com.ck8.ironmanmoneymaking.account.AccountSnapshot;
import com.ck8.ironmanmoneymaking.data.MoneyMakingRepository;
import com.ck8.ironmanmoneymaking.data.RevenantProfile;
import com.ck8.ironmanmoneymaking.data.WildernessMethodInfo;
import com.ck8.ironmanmoneymaking.profit.IronmanProfitCalculator;
import com.ck8.ironmanmoneymaking.revenants.RevenantCalculationInput;
import com.ck8.ironmanmoneymaking.revenants.RevenantCalculationResult;
import com.ck8.ironmanmoneymaking.revenants.RevenantProfitCalculator;
import com.ck8.ironmanmoneymaking.sailing.SailingMoneyMakingService;
import com.ck8.ironmanmoneymaking.validation.DataValidationService;
import com.ck8.ironmanmoneymaking.wilderness.WildernessRiskAssessment;
import com.ck8.ironmanmoneymaking.wilderness.WildernessRiskCalculator;
import com.ck8.ironmanmoneymaking.wilderness.WildernessRiskScenario;
import com.google.gson.Gson;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * Verifies exact Jagex Revenant drop formulas, skulled & Slayer task multipliers,
 * Ancient Artefacts audit, Wilderness Risk simulator, and 2026 Sailing module.
 */
public class RevenantsWildernessSailingTest
{
	private MoneyMakingRepository repository;
	private RevenantProfitCalculator revenantCalculator;
	private WildernessRiskCalculator wildernessCalculator;
	private SailingMoneyMakingService sailingService;

	@Before
	public void setUp()
	{
		repository = new MoneyMakingRepository(new Gson(), new DataValidationService());
		repository.loadBundledCatalog();
		revenantCalculator = new RevenantProfitCalculator(repository);
		wildernessCalculator = new WildernessRiskCalculator(repository, new IronmanProfitCalculator());
		sailingService = new SailingMoneyMakingService(repository);
	}

	@Test
	public void testRevenantDragonExactFormulaAndSkulledTaskBoosts()
	{
		RevenantProfile dragon = repository.getRevenantsCatalog().getRevenants().stream()
			.filter(r -> "rev_dragon".equals(r.getId()))
			.findFirst()
			.orElseThrow(AssertionError::new);

		RevenantCalculationResult unskulledOffTask = revenantCalculator.calculate(dragon,
			RevenantCalculationInput.builder().revenantId("rev_dragon").killsPerHour(65).skulled(false).onRevenantsSlayerTask(false).build());
		RevenantCalculationResult skulledOnTask = revenantCalculator.calculate(dragon,
			RevenantCalculationInput.builder().revenantId("rev_dragon").killsPerHour(65).skulled(true).onRevenantsSlayerTask(true).build());

		// For combat 135: floor(sqrt(135))=11 -> A = floor(2200/11) = 200; B = 15 + floor(195^2/200) = 205 -> 0% coins!
		assertEquals(200, unskulledOffTask.getFormulaA());
		assertEquals(205, unskulledOffTask.getFormulaB());
		assertEquals(0.0, unskulledOffTask.getCoinsTableChancePerKill(), 0.0001);

		// Skulled + Slayer task increases rare artefact EV and boosts weapon odds (~9.09x combined)
		assertTrue(skulledOnTask.getRareArtefactEvPerHour() > unskulledOffTask.getRareArtefactEvPerHour());
		assertTrue(skulledOnTask.getAnyWildernessWeaponChancePerKill() > unskulledOffTask.getAnyWildernessWeaponChancePerKill() * 8.0);
		assertTrue("Rare artefact EV must be explicitly separated from common reliable GP",
			unskulledOffTask.getNetExpectedIncludingRaresGpPerHour() > unskulledOffTask.getNetReliableGpPerHour());
	}

	@Test
	public void testAncientArtefactsAuditCountsExactValuesWithoutDoubleCounting()
	{
		Map<Integer, Integer> inv = new HashMap<>();
		inv.put(21807, 2); // 2x Ancient emblem = 1,000,000 GP (HA 600,000; 2,000 ether)
		inv.put(22305, 1); // 1x Ancient relic = 16,000,000 GP (HA 9,600,000; 32,000 ether)

		AccountSnapshot snap = AccountSnapshot.builder().loggedIn(true).inventoryCounts(inv).build();
		RevenantProfitCalculator.ArtefactHoldingsSummary audit = revenantCalculator.auditOwnedArtefacts(snap);

		assertEquals(3, audit.getTotalArtefactsOwned());
		assertEquals(17_000_000L, audit.getTotalPotentialEmblemTraderGp());
		assertEquals(10_200_000L, audit.getTotalSafeHighAlchGp());
		assertEquals(34_000L, audit.getTotalChiselEther());
	}

	@Test
	public void testWildernessRiskReducesNetProfitAndFlagsHcim()
	{
		WildernessMethodInfo wildAgility = repository.getWildernessMethods().stream()
			.filter(w -> "wild_agility".equals(w.getId()))
			.findFirst()
			.orElseThrow(AssertionError::new);

		WildernessRiskScenario zeroDeaths = WildernessRiskScenario.builder()
			.gearReplacementCostGp(200_000L).entryFeeGp(150_000L).averageLootCarriedBeforeBankingGp(200_000L)
			.expectedDeathsPerHour(0.0).replacementTimeMinutesPerDeath(5.0).build();
		WildernessRiskScenario heavyDeaths = WildernessRiskScenario.builder()
			.gearReplacementCostGp(200_000L).entryFeeGp(150_000L).averageLootCarriedBeforeBankingGp(200_000L)
			.expectedDeathsPerHour(2.0).replacementTimeMinutesPerDeath(6.0).build();

		WildernessRiskAssessment calm = wildernessCalculator.assess(wildAgility, zeroDeaths, AccountMode.IRONMAN);
		WildernessRiskAssessment rough = wildernessCalculator.assess(wildAgility, heavyDeaths, AccountMode.HARDCORE_IRONMAN);

		assertTrue(calm.getNetRiskAdjustedGpPerHour() > rough.getNetRiskAdjustedGpPerHour());
		assertEquals(1_100_000L, rough.getExpectedDeathLossPerHour());
		assertTrue(rough.isHcimCriticalWarning());
		assertFalse(rough.getSafeAlternativeNames().isEmpty());
	}

	@Test
	public void testSailingModuleEvaluatesShipwrecksAndSeparatesTrawlingSupplies()
	{
		Map<String, Integer> skills = new HashMap<>();
		skills.put("Sailing", 75);
		skills.put("Construction", 65);
		skills.put("Magic", 70);
		AccountSnapshot sailor = AccountSnapshot.builder()
			.loggedIn(true)
			.accountMode(AccountMode.IRONMAN)
			.skillLevels(skills)
			.completedQuests(java.util.Collections.singletonMap("Pandemonium", true))
			.build();

		List<SailingMoneyMakingService.SailingEvaluation> evals = sailingService.evaluateForAccount(sailor);
		assertTrue(evals.size() >= 10);

		SailingMoneyMakingService.SailingEvaluation merc = evals.stream()
			.filter(e -> "sailing_mercenary_shipwreck".equals(e.getInfo().getId())).findFirst().orElseThrow(AssertionError::new);
		assertTrue("Lv 75 Sailing should unlock Mercenary Shipwrecks (Lv 73)", merc.isUnlocked());
		assertTrue(merc.getSpendableNetGpPerHour() > 150_000L);

		SailingMoneyMakingService.SailingEvaluation merchant = evals.stream()
			.filter(e -> "sailing_merchant_shipwreck".equals(e.getInfo().getId())).findFirst().orElseThrow(AssertionError::new);
		assertFalse("Lv 75 Sailing must NOT unlock Merchant Shipwrecks (Lv 87)", merchant.isUnlocked());
		assertEquals(12, merchant.getSailingLevelGap());

		SailingMoneyMakingService.SailingEvaluation trawling = evals.stream()
			.filter(e -> "sailing_deep_sea_trawling".equals(e.getInfo().getId())).findFirst().orElseThrow(AssertionError::new);
		assertEquals("Deep Sea Trawling is food savings, not spendable liquid GP", 0L, trawling.getSpendableNetGpPerHour());
		assertTrue(trawling.getNonMonetaryResourceValuePerHour() > 0L);
	}
}
