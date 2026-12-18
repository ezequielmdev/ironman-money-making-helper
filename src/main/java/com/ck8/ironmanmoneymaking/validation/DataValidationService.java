package com.ck8.ironmanmoneymaking.validation;

import com.ck8.ironmanmoneymaking.data.AncientArtefact;
import com.ck8.ironmanmoneymaking.data.CatalogItem;
import com.ck8.ironmanmoneymaking.data.CatalogManifest;
import com.ck8.ironmanmoneymaking.data.MoneyMakingMethod;
import com.ck8.ironmanmoneymaking.data.NpcShop;
import com.ck8.ironmanmoneymaking.data.RevenantProfile;
import com.ck8.ironmanmoneymaking.data.RevenantsCatalog;
import com.ck8.ironmanmoneymaking.data.SailingMethodInfo;
import com.ck8.ironmanmoneymaking.data.WildernessMethodInfo;
import com.ck8.ironmanmoneymaking.util.DomainGuard;
import com.ck8.ironmanmoneymaking.util.HashUtil;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.inject.Singleton;

/**
 * Validates declarative catalog payloads against schema, numeric consistency,
 * anti-inflation, security, and SHA-256 integrity rules.
 * Never allows corrupted or incomplete remote data to overwrite valid bundled data.
 */
@Singleton
public class DataValidationService
{
	public ValidationResult validateCatalog(
		CatalogManifest manifest,
		List<MoneyMakingMethod> methods,
		List<CatalogItem> items,
		List<NpcShop> shops,
		RevenantsCatalog revenantsCatalog,
		List<SailingMethodInfo> sailingMethods,
		List<WildernessMethodInfo> wildernessMethods,
		Map<String, byte[]> rawFileBytes)
	{
		List<String> errors = new ArrayList<>();
		List<String> warnings = new ArrayList<>();

		if (manifest == null)
		{
			errors.add("Manifest is missing.");
		}
		if (methods == null || methods.isEmpty())
		{
			errors.add("Methods catalog is empty.");
		}
		else
		{
			Set<String> ids = new HashSet<>();
			for (MoneyMakingMethod m : methods)
			{
				if (m == null || m.getId() == null || m.getId().trim().isEmpty())
				{
					errors.add("Method with empty ID encountered.");
					continue;
				}
				if (!ids.add(m.getId()))
				{
					errors.add("Duplicate method ID: " + m.getId());
				}
				if (m.getName() == null || m.getName().trim().isEmpty())
				{
					errors.add("Method missing name: " + m.getId());
				}
				if (m.getPrimaryCategory() == null)
				{
					errors.add("Method missing primaryCategory: " + m.getId());
				}
				if (!DomainGuard.isAllowedHttpsUrl(m.getPrimarySourceUrl()))
				{
					errors.add("Method primarySourceUrl rejected by DomainGuard: " + m.getId());
				}
				if (m.getMinGpPerHour() > m.getTypicalGpPerHour() || m.getTypicalGpPerHour() > m.getMaxGpPerHour())
				{
					errors.add("Invalid GP/hr bounds for method: " + m.getId());
				}
				if (m.getSupplyCostsPerHour() < 0 || m.getReplacementCostsPerHour() < 0 || m.getInitialCapitalGp() < 0)
				{
					errors.add("Negative cost or capital for method: " + m.getId());
				}
				if (m.isOneTime() && m.getTypicalGpPerHour() > 0)
				{
					errors.add("One-time method must not declare repeatable typicalGpPerHour: " + m.getId());
				}
				if (m.isPassiveOrDaily() && (m.getFrequencyLabel() == null || m.getFrequencyLabel().isEmpty()))
				{
					errors.add("Passive/daily method missing frequencyLabel: " + m.getId());
				}
			}
		}

		if (items == null || items.isEmpty())
		{
			errors.add("Items catalog is empty.");
		}
		else
		{
			Set<Integer> itemIds = new HashSet<>();
			for (CatalogItem it : items)
			{
				if (it.getItemId() <= 0)
				{
					errors.add("Invalid itemId: " + it.getName());
				}
				else if (!itemIds.add(it.getItemId()))
				{
					errors.add("Duplicate itemId: " + it.getItemId());
				}
				if (it.getHighAlch() < 0 || it.getLowAlch() < 0 || it.getStoreValue() < 0)
				{
					errors.add("Negative item value for itemId: " + it.getItemId());
				}
			}
		}

		if (shops != null)
		{
			Set<String> shopIds = new HashSet<>();
			for (NpcShop shop : shops)
			{
				if (shop.getId() == null || !shopIds.add(shop.getId()))
				{
					errors.add("Missing or duplicate shop ID: " + shop.getId());
				}
				if (shop.getBuyMultiplierPermille() < 0 || shop.getBuyMultiplierPermille() > 1000)
				{
					errors.add("Invalid buyMultiplierPermille for shop: " + shop.getId());
				}
				if (shop.getDeltaPermille() < 0)
				{
					errors.add("Negative deltaPermille for shop: " + shop.getId());
				}
			}
		}

		if (revenantsCatalog == null || revenantsCatalog.getRevenants() == null || revenantsCatalog.getRevenants().size() < 11)
		{
			errors.add("Revenants catalog must contain all 11 documented Revenants.");
		}
		else
		{
			for (RevenantProfile r : revenantsCatalog.getRevenants())
			{
				if (r.getCombatLevel() <= 0 || r.getHitpoints() <= 0 || r.getNpcId() <= 0)
				{
					errors.add("Invalid Revenant profile: " + r.getId());
				}
			}
			if (revenantsCatalog.getAncientArtefacts() == null || revenantsCatalog.getAncientArtefacts().size() < 6)
			{
				errors.add("Revenants catalog must contain all 6 Ancient Artefacts.");
			}
			else
			{
				for (AncientArtefact a : revenantsCatalog.getAncientArtefacts())
				{
					if (a.getEmblemTraderGp() <= 0 || !a.isAlwaysLostOnDeath())
					{
						errors.add("Invalid Ancient Artefact entry: " + a.getName());
					}
				}
			}
		}

		if (sailingMethods == null || sailingMethods.size() < 8)
		{
			errors.add("Sailing catalog must include at least all 8 Shipwreck Salvaging tiers.");
		}

		if (wildernessMethods == null || wildernessMethods.isEmpty())
		{
			warnings.add("Wilderness metadata list is empty.");
		}

		if (manifest != null && rawFileBytes != null && !rawFileBytes.isEmpty() && manifest.getFileSha256() != null)
		{
			for (Map.Entry<String, String> entry : manifest.getFileSha256().entrySet())
			{
				byte[] raw = rawFileBytes.get(entry.getKey());
				if (raw != null)
				{
					String actual = HashUtil.sha256Hex(raw);
					if (!actual.equalsIgnoreCase(entry.getValue()))
					{
						errors.add("SHA-256 integrity mismatch for " + entry.getKey());
					}
				}
			}
		}

		return errors.isEmpty() ? ValidationResult.ok(warnings) : ValidationResult.fail(errors, warnings);
	}

	public boolean isValidRemoteManifest(CatalogManifest manifest)
	{
		if (manifest == null)
		{
			return false;
		}
		if (manifest.getCatalogVersion() == null || manifest.getCatalogVersion().trim().isEmpty())
		{
			return false;
		}
		if (manifest.getSchemaVersion() == null || !manifest.getSchemaVersion().startsWith("1."))
		{
			return false;
		}
		return manifest.getTotalMethods() > 0 && manifest.getPrimaryWikiRevisionId() > 0;
	}
}
