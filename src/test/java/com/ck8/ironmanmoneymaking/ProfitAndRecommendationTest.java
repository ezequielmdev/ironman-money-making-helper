package com.ck8.ironmanmoneymaking;

import com.ck8.ironmanmoneymaking.account.AccountMode;
import com.ck8.ironmanmoneymaking.account.AccountSnapshot;
import com.ck8.ironmanmoneymaking.account.AccountSnapshotService;
import com.ck8.ironmanmoneymaking.data.MoneyMakingMethod;
import com.ck8.ironmanmoneymaking.data.MoneyMakingRepository;
import net.runelite.api.gameval.VarbitID;
import com.ck8.ironmanmoneymaking.profit.ConversionRoute;
import com.ck8.ironmanmoneymaking.profit.IronmanProfitCalculator;
import com.ck8.ironmanmoneymaking.profit.ProfitBreakdown;
import com.ck8.ironmanmoneymaking.recommendation.MethodRecommendation;
import com.ck8.ironmanmoneymaking.recommendation.RankingWeights;
import com.ck8.ironmanmoneymaking.recommendation.RecommendationEngine;
import com.ck8.ironmanmoneymaking.recommendation.SortMode;
import com.ck8.ironmanmoneymaking.requirements.RequirementEvaluation;
import com.ck8.ironmanmoneymaking.requirements.RequirementEvaluator;
import com.ck8.ironmanmoneymaking.requirements.RequirementStatus;
import com.ck8.ironmanmoneymaking.validation.DataValidationService;
import com.google.gson.Gson;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * Tests Real Ironman Profit Engine, anti-double-counting batch math, GE reference separation,
 * RequirementEvaluator (all 8 states + unknown never satisfied), and Smart Money Finder ranking.
 */
public class ProfitAndRecommendationTest
{
	private MoneyMakingRepository repository;
	private IronmanProfitCalculator profitCalculator;
	private RequirementEvaluator requirementEvaluator;
	private RecommendationEngine recommendationEngine;

	@Before
	public void setUp()
	{
		repository = new MoneyMakingRepository(new Gson(), new DataValidationService());
		repository.loadBundledCatalog();
		profitCalculator = new IronmanProfitCalculator();
		requirementEvaluator = new RequirementEvaluator();
		recommendationEngine = new RecommendationEngine(requirementEvaluator, profitCalculator);
	}

	@Test
	public void testRealIronmanNetProfitFormulaAndSingleRouteAntiDoubleCounting()
	{
		Map<Integer, IronmanProfitCalculator.ItemConversionLine> routes = new HashMap<>();
		// Item 1127 (Rune platebody): High Alch 39,000 x 10 = 390,000 (cannot also be sold to NPC shop!)
		routes.put(1127, new IronmanProfitCalculator.ItemConversionLine(1127, 10, 39_000, ConversionRoute.HIGH_ALCHEMY));
		// Item 565 (Blood rune): Sold to Ali Morrisane 200 x 500 = 100,000
		routes.put(565, new IronmanProfitCalculator.ItemConversionLine(565, 500, 200, ConversionRoute.NPC_SHOP));
		// Item 21807 (Ancient emblem): Emblem trader 500,000 x 1
		routes.put(21807, new IronmanProfitCalculator.ItemConversionLine(21807, 1, 500_000, ConversionRoute.ARTEFACT_EXCHANGE));
		// Item 536 (Dragon bones): Resource only (0 spendable GP!)
		routes.put(536, new IronmanProfitCalculator.ItemConversionLine(536, 100, 2_500, ConversionRoute.RESERVE_RESOURCE_ONLY));

		ProfitBreakdown breakdown = profitCalculator.calculateSingleRouteBatch(
			50_000L, routes, 30_000L, 20_000L, 1_800_000L);

		assertEquals(50_000L, breakdown.getRawGp());
		assertEquals(390_000L, breakdown.getHighAlchGp());
		assertEquals(100_000L, breakdown.getNpcShopGp());
		assertEquals(500_000L, breakdown.getArtefactConversionGp());
		assertEquals(1_040_000L, breakdown.getGrossGp());
		assertEquals(50_000L, breakdown.getEffectiveCostsGp());
		assertEquals(990_000L, breakdown.getNetGp());
		assertEquals(250_000L, breakdown.getResourceSavingsGp());
		assertEquals(ProfitBreakdown.GE_REFERENCE_DISCLAIMER, breakdown.getGeDisclaimer());
	}

	@Test
	public void testOneTimeAndDailyMethodsNeverProduceFakeRepeatableHourlyRate()
	{
		MoneyMakingMethod stronghold = repository.findMethodById("stronghold_of_security").orElseThrow(AssertionError::new);
		ProfitBreakdown p1 = profitCalculator.calculateMethodProfit(stronghold);
		assertTrue(p1.isOneTime());
		assertEquals(0L, p1.getNetGp());
		assertEquals(10_000L, p1.getGpPerExecution());

		MoneyMakingMethod zaff = repository.findMethodById("zaffs_daily_battlestaves").orElseThrow(AssertionError::new);
		ProfitBreakdown p2 = profitCalculator.calculateMethodProfit(zaff);
		assertTrue(p2.isPassiveOrDaily());
		assertEquals(0L, p2.getNetGp());
		assertEquals(126_000L, p2.getGpPerDay());
	}

	@Test
	public void testUnknownRequirementsAreNeverTreatedAsAvailable()
	{
		MoneyMakingMethod eclipse = repository.findMethodById("eclipse_red_wines").orElseThrow(AssertionError::new);

		// Logged out -> UNKNOWN_REQUIREMENTS
		RequirementEvaluation evalLoggedOut = requirementEvaluator.evaluate(eclipse, AccountSnapshot.loggedOut());
		assertEquals(RequirementStatus.UNKNOWN_REQUIREMENTS, evalLoggedOut.getStatus());

		// Logged in but quest state absent -> UNKNOWN_REQUIREMENTS (never assumed done!)
		AccountSnapshot missingQuestData = AccountSnapshot.builder()
			.loggedIn(true)
			.accountMode(AccountMode.IRONMAN)
			.inventoryCounts(Collections.singletonMap(995, 100))
			.build();
		RequirementEvaluation evalUnknownQuest = requirementEvaluator.evaluate(eclipse, missingQuestData);
		assertEquals(RequirementStatus.UNKNOWN_REQUIREMENTS, evalUnknownQuest.getStatus());
	}

	@Test
	public void testAccountModeAndAlmostUnlockedAndMissingCapitalStates()
	{
		MoneyMakingMethod wildAgility = repository.findMethodById("wilderness_agility_course").orElseThrow(AssertionError::new);

		// HCIM -> NOT_RECOMMENDED_FOR_ACCOUNT_MODE
		AccountSnapshot hcim = AccountSnapshot.builder()
			.loggedIn(true)
			.accountMode(AccountMode.HARDCORE_IRONMAN)
			.skillLevels(Collections.singletonMap("Agility", 70))
			.inventoryCounts(Collections.singletonMap(995, 500_000))
			.build();
		assertEquals(RequirementStatus.NOT_RECOMMENDED_FOR_ACCOUNT_MODE,
			requirementEvaluator.evaluate(wildAgility, hcim).getStatus());

		// Standard Ironman 48 Agility (4 levels away from 52) -> ALMOST_UNLOCKED
		AccountSnapshot almost = AccountSnapshot.builder()
			.loggedIn(true)
			.accountMode(AccountMode.IRONMAN)
			.skillLevels(Collections.singletonMap("Agility", 48))
			.inventoryCounts(Collections.singletonMap(995, 500_000))
			.build();
		assertEquals(RequirementStatus.ALMOST_UNLOCKED,
			requirementEvaluator.evaluate(wildAgility, almost).getStatus());

		// Standard Ironman 60 Agility but only 50k cash (needs 150k) -> MISSING_CAPITAL
		AccountSnapshot lowCash = AccountSnapshot.builder()
			.loggedIn(true)
			.accountMode(AccountMode.IRONMAN)
			.skillLevels(Collections.singletonMap("Agility", 60))
			.inventoryCounts(Collections.singletonMap(995, 50_000))
			.build();
		RequirementEvaluation capEval = requirementEvaluator.evaluate(wildAgility, lowCash);
		assertEquals(RequirementStatus.MISSING_CAPITAL, capEval.getStatus());
		assertEquals(100_000L, capEval.getMissingCapitalGp());
	}

	@Test
	public void testSmartMoneyFinderHidesWildernessAndExplainsRecommendations()
	{
		Map<String, Integer> skills = new HashMap<>();
		skills.put("Agility", 75);
		skills.put("Thieving", 70);
		skills.put("Magic", 75);
		skills.put("Slayer", 75);
		skills.put("Sailing", 60);
		Map<String, Boolean> quests = new HashMap<>();
		quests.put("Children of the Sun", true);
		quests.put("Pandemonium", true);

		AccountSnapshot midIron = AccountSnapshot.builder()
			.loggedIn(true)
			.accountMode(AccountMode.HARDCORE_IRONMAN)
			.skillLevels(skills)
			.completedQuests(quests)
			.inventoryCounts(Collections.singletonMap(995, 300_000))
			.build();

		List<MethodRecommendation> safeOnly = recommendationEngine.rankMethods(
			repository.getMethods(), midIron, SortMode.BEST_OVERALL, RankingWeights.defaults(), true, null, "");
		assertFalse(safeOnly.isEmpty());
		for (MethodRecommendation r : safeOnly)
		{
			assertFalse("Wilderness method leaked when hideWilderness=true", r.getMethod().isWilderness());
			assertFalse("Every recommendation must include explanation reasons", r.getReasons().isEmpty());
		}
	}

	@Test
	public void testKaramjaLegacyDiaryVarbitThresholdRequiresTwoNotOne()
	{
		// Karamja Easy/Medium/Hard (ATJUN_*_DONE): 0 = not started, 1 = started, 2 = completed
		assertFalse(AccountSnapshotService.isDiaryVarbitCompleted(VarbitID.ATJUN_EASY_DONE, 0));
		assertFalse(AccountSnapshotService.isDiaryVarbitCompleted(VarbitID.ATJUN_EASY_DONE, 1));
		assertTrue(AccountSnapshotService.isDiaryVarbitCompleted(VarbitID.ATJUN_EASY_DONE, 2));

		assertFalse(AccountSnapshotService.isDiaryVarbitCompleted(VarbitID.ATJUN_MED_DONE, 1));
		assertTrue(AccountSnapshotService.isDiaryVarbitCompleted(VarbitID.ATJUN_MED_DONE, 2));

		assertFalse(AccountSnapshotService.isDiaryVarbitCompleted(VarbitID.ATJUN_HARD_DONE, 1));
		assertTrue(AccountSnapshotService.isDiaryVarbitCompleted(VarbitID.ATJUN_HARD_DONE, 2));

		// Karamja Elite & all other Achievement Diaries: 1 = completed
		assertFalse(AccountSnapshotService.isDiaryVarbitCompleted(VarbitID.KARAMJA_DIARY_ELITE_COMPLETE, 0));
		assertTrue(AccountSnapshotService.isDiaryVarbitCompleted(VarbitID.KARAMJA_DIARY_ELITE_COMPLETE, 1));
		assertTrue(AccountSnapshotService.isDiaryVarbitCompleted(VarbitID.ARDOUGNE_DIARY_MEDIUM_COMPLETE, 1));
	}

	@Test
	public void testDashboardTop5PrioritizesEndgameHighGpAndDetectsGear()
	{
		Map<String, Integer> maxSkills = new HashMap<>();
		for (String sk : new String[]{"Attack", "Strength", "Defence", "Hitpoints", "Ranged", "Magic", "Prayer",
			"Slayer", "Thieving", "Agility", "Mining", "Smithing", "Runecraft", "Crafting", "Construction", "Sailing", "Fishing", "Fletching"})
		{
			maxSkills.put(sk, 99);
		}
		Map<String, Boolean> allQuests = new HashMap<>();
		for (MoneyMakingMethod m : repository.getMethods())
		{
			if (m.getRequiredQuests() != null)
			{
				for (String q : m.getRequiredQuests())
				{
					allQuests.put(q, true);
				}
			}
		}
		Map<String, Boolean> allDiaries = new HashMap<>();
		for (String region : new String[]{"ardougne", "desert", "falador", "fremennik", "kandarin", "karamja",
			"kourend", "lumbridge", "morytania", "varrock", "western", "wilderness"})
		{
			for (String tier : new String[]{"easy", "medium", "hard", "elite"})
			{
				allDiaries.put(region + "_" + tier, true);
			}
		}
		Map<Integer, Integer> gear = new HashMap<>();
		gear.put(22978, 1); // Dragon hunter lance
		gear.put(12018, 1); // Salve amulet (ei)
		gear.put(25867, 1); // Bow of faerdhinen (c)
		gear.put(995, 5_000_000);

		AccountSnapshot maxedIron = AccountSnapshot.builder()
			.loggedIn(true)
			.accountMode(AccountMode.IRONMAN)
			.skillLevels(maxSkills)
			.completedQuests(allQuests)
			.completedDiaries(allDiaries)
			.inventoryCounts(gear)
			.build();

		List<MethodRecommendation> top5 = recommendationEngine.selectDashboardTop5(
			repository.getMethods(), maxedIron, RankingWeights.defaults(), false);

		assertEquals("Dashboard must return Top 5 methods", 5, top5.size());
		for (MethodRecommendation r : top5)
		{
			assertNotEquals("Ardougne Knights (270k/hr) must not occupy Top 5 on a maxed Ironman",
				"ardougne_knights", r.getMethod().getId());
			assertTrue("Every Top 5 method on a maxed Ironman must be >= 1M GP/hr, got "
				+ r.getMethod().getId() + "=" + r.getProfit().getNetGp(),
				r.getProfit().getNetGp() >= 1_000_000L);
		}

		// Verify gear detection populated on Vorkath
		MethodRecommendation vorkath = top5.stream()
			.filter(r -> "vorkath_pvm".equals(r.getMethod().getId()))
			.findFirst()
			.orElse(null);
		assertNotNull("Vorkath with DHL + Salve (ei) should appear in maxed Top 5", vorkath);
		assertTrue("Dragon hunter lance must be detected", vorkath.getMatchedGear().contains("Dragon hunter lance"));
		assertTrue("Salve amulet (ei) must be detected", vorkath.getMatchedGear().contains("Salve amulet (ei)"));
	}
}
