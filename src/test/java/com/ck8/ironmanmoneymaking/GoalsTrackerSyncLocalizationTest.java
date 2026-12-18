package com.ck8.ironmanmoneymaking;

import com.ck8.ironmanmoneymaking.account.AccountMode;
import com.ck8.ironmanmoneymaking.account.AccountSnapshot;
import com.ck8.ironmanmoneymaking.bank.BankValuationService;
import com.ck8.ironmanmoneymaking.data.MoneyMakingMethod;
import com.ck8.ironmanmoneymaking.data.MoneyMakingRepository;
import com.ck8.ironmanmoneymaking.goals.GoalPlannerService;
import com.ck8.ironmanmoneymaking.goals.GpGoal;
import com.ck8.ironmanmoneymaking.localization.LocalizationService;
import com.ck8.ironmanmoneymaking.localization.PluginLanguage;
import com.ck8.ironmanmoneymaking.persistence.LocalStorageService;
import com.ck8.ironmanmoneymaking.profit.IronmanProfitCalculator;
import com.ck8.ironmanmoneymaking.recommendation.RecommendationEngine;
import com.ck8.ironmanmoneymaking.requirements.RequirementEvaluator;
import com.ck8.ironmanmoneymaking.sync.WikiSyncService;
import com.ck8.ironmanmoneymaking.sync.WikiSyncState;
import com.ck8.ironmanmoneymaking.sync.WikiSyncStatus;
import com.ck8.ironmanmoneymaking.tracker.PersonalBenchmarkService;
import com.ck8.ironmanmoneymaking.tracker.SessionRecord;
import com.ck8.ironmanmoneymaking.tracker.SessionTrackerService;
import com.ck8.ironmanmoneymaking.util.DomainGuard;
import com.ck8.ironmanmoneymaking.validation.DataValidationService;
import com.google.gson.Gson;
import java.util.Collections;
import java.util.Set;
import okhttp3.OkHttpClient;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * Tests GP Goal Planner, Live Tracker (bank transfer exclusion + anti-double-counting),
 * Personal vs Wiki Benchmark, WikiSyncService offline/invalid-JSON resilience,
 * DomainGuard HTTPS security, and all 7 localization bundles.
 */
public class GoalsTrackerSyncLocalizationTest
{
	private MoneyMakingRepository repository;
	private LocalStorageService storageService;
	private SessionTrackerService trackerService;
	private PersonalBenchmarkService benchmarkService;
	private GoalPlannerService goalPlannerService;
	private WikiSyncService wikiSyncService;
	private LocalizationService localizationService;

	@Before
	public void setUp()
	{
		Gson gson = new Gson();
		DataValidationService validator = new DataValidationService();
		repository = new MoneyMakingRepository(gson, validator);
		repository.loadBundledCatalog();
		storageService = new LocalStorageService(gson);
		trackerService = new SessionTrackerService(storageService);
		benchmarkService = new PersonalBenchmarkService();
		RecommendationEngine recEngine = new RecommendationEngine(new RequirementEvaluator(), new IronmanProfitCalculator());
		goalPlannerService = new GoalPlannerService(repository, recEngine);
		wikiSyncService = new WikiSyncService(new OkHttpClient(), gson, repository, validator);
		wikiSyncService.initializeFromBundled();
		localizationService = new LocalizationService();
	}

	@Test
	public void testLiveTrackerIgnoresBankTransfersAndPreventsAlchDoubleCounting()
	{
		MoneyMakingMethod gargoyles = repository.findMethodById("gargoyles_slayer").orElseThrow(AssertionError::new);
		trackerService.startSession(gargoyles);

		// 1. Bank withdrawal while bank is open -> MUST NOT count as profit
		trackerService.setBankInterfaceOpen(true);
		trackerService.recordInventoryCoinDelta(+500_000L, -500_000L, false);
		trackerService.recordInventoryCoinDelta(-200_000L, +200_000L, false);
		trackerService.setBankInterfaceOpen(false);
		assertEquals(0L, trackerService.getLiveSessionSnapshot().getNetRealizedAndUnrealizedGp());

		// 2. Receive Rune full helm drop (HA 21,120) -> then High Alch it for 21,120 coins -> MUST equal 21,120 total, NOT 42,240!
		trackerService.recordAlchableLootDrop(1163, 1, 21_120L);
		assertEquals(21_120L, trackerService.getLiveSessionSnapshot().getNetRealizedAndUnrealizedGp());
		trackerService.recordInventoryCoinDelta(21_120L, 0L, true);
		assertEquals("Alching a tracked drop must NOT double-count", 21_120L,
			trackerService.getLiveSessionSnapshot().getNetRealizedAndUnrealizedGp());

		// 3. Raw coin drop + supply cost
		trackerService.recordInventoryCoinDelta(10_000L, 0L, false);
		trackerService.recordSupplyCost(1_120L);
		assertEquals(30_000L, trackerService.getLiveSessionSnapshot().getNetRealizedAndUnrealizedGp());
	}

	@Test
	public void testPersonalBenchmarkComparesObservedToWikiRate()
	{
		MoneyMakingMethod gargoyles = repository.findMethodById("gargoyles_slayer").orElseThrow(AssertionError::new);
		SessionRecord oneHour = SessionRecord.builder()
			.sessionId("s1")
			.methodId("gargoyles_slayer")
			.methodName(gargoyles.getName())
			.activeDurationMs(3_600_000L)
			.rawCoinsGained(400_000L)
			.build();

		PersonalBenchmarkService.PersonalBenchmark bench = benchmarkService.compare(
			gargoyles, Collections.singletonList(oneHour), AccountSnapshot.loggedOut());
		assertEquals(500_000L, bench.getWikiEstimatedGpPerHour());
		assertEquals(400_000L, bench.getPersonalObservedGpPerHour());
		assertEquals(-100_000L, bench.getDeltaGpPerHour());
		assertFalse(bench.getPossibleFactors().isEmpty());
	}

	@Test
	public void testGoalPlannerSeparatesLiquidAndPotentialBankGp()
	{
		GpGoal goal = GpGoal.builder().id("g1").title("1M Goal").targetGp(1_000_000L).active(true).build();
		AccountSnapshot snap = AccountSnapshot.builder()
			.loggedIn(true)
			.accountMode(AccountMode.IRONMAN)
			.completedQuests(Collections.singletonMap("Children of the Sun", true))
			.inventoryCounts(Collections.singletonMap(995, 200_000))
			.build();
		BankValuationService.BankValuationSummary bankSum = BankValuationService.BankValuationSummary.builder()
			.liquidCashStackGp(200_000L)
			.potentialNetGp(300_000L)
			.build();

		GoalPlannerService.GoalPlanResult plan = goalPlannerService.buildPlan(goal, snap, bankSum, true);
		assertEquals(800_000L, plan.getMissingLiquidGp());
		assertEquals(500_000L, plan.getMissingAfterBankConversionGp());
		assertFalse(plan.getRecommendedOptions().isEmpty());
	}

	@Test
	public void testWikiSyncOfflineDefaultAndInvalidRemoteJsonSafety()
	{
		assertEquals(WikiSyncStatus.USING_BUNDLED_DATABASE, wikiSyncService.getState().getStatus());

		// Calling with remoteChecksEnabled=false stays offline without making network calls
		wikiSyncService.checkForUpdatesAsync(false, null);
		assertEquals(WikiSyncStatus.USING_BUNDLED_DATABASE, wikiSyncService.getState().getStatus());

		// Invalid remote schema must fail safely and preserve bundled database
		WikiSyncState bad = wikiSyncService.processRemoteManifestJson("{\"catalogVersion\":\"\",\"schemaVersion\":\"9.9.9\"}");
		assertEquals(WikiSyncStatus.UPDATE_FAILED, bad.getStatus());

		// Valid newer remote manifest reports UPDATE_AVAILABLE
		WikiSyncState newer = wikiSyncService.processRemoteManifestJson(
			"{\"catalogVersion\":\"2026.12.25\",\"schemaVersion\":\"1.0.0\",\"primaryWikiRevisionId\":16000000,\"totalMethods\":50}");
		assertEquals(WikiSyncStatus.UPDATE_AVAILABLE, newer.getStatus());
	}

	@Test
	public void testDomainGuardAllowsOnlyHttpsAllowlistedHosts()
	{
		assertTrue(DomainGuard.isAllowedHttpsUrl("https://oldschool.runescape.wiki/w/Ironman_money_making_guide"));
		assertTrue(DomainGuard.isAllowedHttpsUrl("https://raw.githubusercontent.com/ezequielmdev/repo/main/manifest.json"));
		assertFalse("Plain HTTP must be rejected", DomainGuard.isAllowedHttpsUrl("http://oldschool.runescape.wiki/api.php"));
		assertFalse("Arbitrary domain must be rejected", DomainGuard.isAllowedHttpsUrl("https://evil.example.org/payload.json"));
	}

	@Test
	public void testAllSevenLanguagesHaveCompleteKeyCoverageAndEnglishFallback()
	{
		Set<String> enKeys = localizationService.getEnglishKeys();
		assertTrue("English bundle must have at least 60 keys", enKeys.size() >= 60);

		for (PluginLanguage lang : PluginLanguage.values())
		{
			for (String key : enKeys)
			{
				assertTrue("Missing key '" + key + "' in language " + lang, localizationService.hasKey(lang, key));
				String translated = localizationService.t(lang, key);
				assertNotNull(translated);
				assertFalse("Empty translation for '" + key + "' in " + lang, translated.trim().isEmpty());
			}
		}

		// Unknown key falls back cleanly without throwing
		assertEquals("unknown.missing.key", localizationService.t(PluginLanguage.JA, "unknown.missing.key"));
	}

	@Test
	public void testCatalogTranslationsCoverAllMethodsAndPreserveOsrsProperNouns()
	{
		Set<String> ptKeys = localizationService.getCatalogKeys(PluginLanguage.PT_BR);
		assertTrue("Expected full catalog overlay keys", ptKeys.size() >= 300);

		for (PluginLanguage lang : PluginLanguage.values())
		{
			if (lang == PluginLanguage.EN)
			{
				continue;
			}
			assertEquals("Catalog key parity mismatch in " + lang, ptKeys, localizationService.getCatalogKeys(lang));

			for (MoneyMakingMethod m : repository.getMethods())
			{
				String desc = localizationService.translateCatalog(lang, "method." + m.getId() + ".desc", m.getDescription());
				assertNotNull(desc);
				assertFalse("Missing translated description for " + m.getId() + " in " + lang, desc.trim().isEmpty());
				assertNotEquals("Method description not translated for " + m.getId() + " in " + lang, m.getDescription(), desc);
			}

			// Verify OSRS cities, locations, items, and spells stay in English across every language
			String eclipseDesc = localizationService.translateCatalog(lang, "method.eclipse_red_wines.desc", "");
			assertTrue("Varlamore must remain in English in " + lang, eclipseDesc.contains("Varlamore"));
			assertTrue("Aldarin must remain in English in " + lang, eclipseDesc.contains("Aldarin"));
			assertTrue("Eclipse red must remain in English in " + lang, eclipseDesc.contains("Eclipse red"));

			String gargDesc = localizationService.translateCatalog(lang, "method.gargoyles_slayer.exec.0", "");
			assertTrue("Slayer Tower must remain in English in " + lang, gargDesc.contains("Slayer Tower"));

			String revDesc = localizationService.translateCatalog(lang, "method.revenants_orks_mid.desc", "");
			assertTrue("Revenant Caves must remain in English in " + lang, revDesc.contains("Revenant Caves"));
			assertTrue("High Alch must remain in English in " + lang, revDesc.contains("High Alch"));

			String runiteDesc = localizationService.translateCatalog(lang, "method.processing_runite_ore.desc", "");
			assertTrue("Blast Furnace must remain in English in " + lang, runiteDesc.contains("Blast Furnace"));
		}

		// English mode returns original catalog text verbatim
		assertEquals("Fallback text", localizationService.translateCatalog(PluginLanguage.EN, "method.vorkath_pvm.desc", "Fallback text"));
	}
}
