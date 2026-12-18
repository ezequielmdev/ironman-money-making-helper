package com.ck8.ironmanmoneymaking;

import com.ck8.ironmanmoneymaking.data.CatalogManifest;
import com.ck8.ironmanmoneymaking.data.MethodCategory;
import com.ck8.ironmanmoneymaking.data.MoneyMakingMethod;
import com.ck8.ironmanmoneymaking.data.MoneyMakingRepository;
import com.ck8.ironmanmoneymaking.validation.DataValidationService;
import com.ck8.ironmanmoneymaking.validation.ValidationResult;
import com.google.gson.Gson;
import java.util.Collections;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * Validates all 11 bundled declarative JSON catalogs, SHA-256 manifest hashes,
 * schema error rejection, and anti-inflation/security constraints.
 */
public class CatalogAndValidationTest
{
	private DataValidationService validationService;
	private MoneyMakingRepository repository;

	@Before
	public void setUp()
	{
		validationService = new DataValidationService();
		repository = new MoneyMakingRepository(new Gson(), validationService);
		repository.loadBundledCatalog();
	}

	@Test
	public void testBundledCatalogLoadsAndPassesIntegrityChecks()
	{
		assertTrue("Repository must load bundled catalog", repository.isLoaded());
		assertTrue("Bundled catalog validation must pass: " + repository.getLastValidation().getErrors(),
			repository.getLastValidation().isValid());
		assertNotNull(repository.getManifest());
		assertTrue("Should contain at least 35 methods", repository.getMethods().size() >= 35);
		assertEquals("Must contain all 11 documented Revenants", 11, repository.getRevenantsCatalog().getRevenants().size());
		assertEquals("Must contain all 6 Ancient Artefacts", 6, repository.getRevenantsCatalog().getAncientArtefacts().size());
		assertTrue("Must contain all 8 Shipwreck Salvaging tiers + more", repository.getSailingMethods().size() >= 10);
		assertTrue("Must contain Wilderness methods", repository.getWildernessMethods().size() >= 8);
		assertTrue("Must contain NPC shops", repository.getShops().size() >= 8);
		assertTrue("Must contain verified OSRS items", repository.getItems().size() >= 80);
	}

	@Test
	public void testValidationRejectsOneTimeRepeatableRateInflation()
	{
		MoneyMakingMethod invalidOneTime = MoneyMakingMethod.builder()
			.id("fixture_bad_one_time")
			.name("Fixture Bad One-Time")
			.primaryCategory(MethodCategory.ONE_TIME)
			.primarySourceUrl("https://oldschool.runescape.wiki/w/Stronghold_of_Security")
			.oneTime(true)
			.gpPerExecution(10_000L)
			.minGpPerHour(0L)
			.typicalGpPerHour(120_000L)
			.maxGpPerHour(120_000L)
			.build();

		ValidationResult res = validationService.validateCatalog(
			repository.getManifest(),
			Collections.singletonList(invalidOneTime),
			repository.getItems(),
			repository.getShops(),
			repository.getRevenantsCatalog(),
			repository.getSailingMethods(),
			repository.getWildernessMethods(),
			Collections.emptyMap()
		);
		assertFalse("One-time method with repeatable typicalGpPerHour must fail validation", res.isValid());
	}

	@Test
	public void testValidationRejectsUntrustedDomainAndInvalidBounds()
	{
		MoneyMakingMethod untrusted = MoneyMakingMethod.builder()
			.id("fixture_bad_domain")
			.name("Fixture Untrusted")
			.primaryCategory(MethodCategory.EARLY_GAME)
			.primarySourceUrl("http://evil.example.com/script")
			.minGpPerHour(500_000L)
			.typicalGpPerHour(200_000L)
			.maxGpPerHour(100_000L)
			.supplyCostsPerHour(-500L)
			.build();

		ValidationResult res = validationService.validateCatalog(
			repository.getManifest(),
			Collections.singletonList(untrusted),
			repository.getItems(),
			repository.getShops(),
			repository.getRevenantsCatalog(),
			repository.getSailingMethods(),
			repository.getWildernessMethods(),
			Collections.emptyMap()
		);
		assertFalse(res.isValid());
		assertTrue(res.getErrors().size() >= 3);
	}

	@Test
	public void testRemoteManifestSchemaValidation()
	{
		CatalogManifest valid = CatalogManifest.builder()
			.catalogVersion("2026.12.18")
			.schemaVersion("1.0.0")
			.primaryWikiRevisionId(15430000L)
			.totalMethods(48)
			.build();
		assertTrue(validationService.isValidRemoteManifest(valid));

		CatalogManifest incompatibleSchema = CatalogManifest.builder()
			.catalogVersion("2026.12.18")
			.schemaVersion("2.0.0")
			.primaryWikiRevisionId(15430000L)
			.totalMethods(48)
			.build();
		assertFalse("Breaking schema v2 must be rejected safely", validationService.isValidRemoteManifest(incompatibleSchema));
		assertFalse(validationService.isValidRemoteManifest(null));
	}
}
