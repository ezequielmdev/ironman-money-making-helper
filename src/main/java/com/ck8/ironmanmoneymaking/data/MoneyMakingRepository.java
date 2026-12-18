package com.ck8.ironmanmoneymaking.data;

import com.ck8.ironmanmoneymaking.validation.DataValidationService;
import com.ck8.ironmanmoneymaking.validation.ValidationResult;
import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.extern.slf4j.Slf4j;

/**
 * Loads and serves all 11 bundled declarative JSON catalogs offline-first from the JAR.
 * Validates integrity on load and never replaces valid data with corrupted data.
 */
@Slf4j
@Singleton
public class MoneyMakingRepository
{
	private static final String BASE_PATH = "/catalog/";

	private final Gson gson;
	private final DataValidationService validationService;

	private volatile CatalogManifest manifest;
	private volatile List<MoneyMakingMethod> methods = Collections.emptyList();
	private volatile Map<String, MoneyMakingMethod> methodsById = Collections.emptyMap();
	private volatile List<CatalogItem> items = Collections.emptyList();
	private volatile Map<Integer, CatalogItem> itemsById = Collections.emptyMap();
	private volatile List<NpcShop> shops = Collections.emptyList();
	private volatile RevenantsCatalog revenantsCatalog = new RevenantsCatalog();
	private volatile List<SailingMethodInfo> sailingMethods = Collections.emptyList();
	private volatile List<WildernessMethodInfo> wildernessMethods = Collections.emptyList();
	private volatile List<ProtectedItemRule> protectedItems = Collections.emptyList();
	private volatile Map<Integer, ProtectedItemRule> protectedByItemId = Collections.emptyMap();
	private volatile List<SourceRecord> sources = Collections.emptyList();
	private volatile ValidationResult lastValidation = ValidationResult.ok(Collections.emptyList());
	private volatile boolean loaded = false;

	@Inject
	public MoneyMakingRepository(Gson gson, DataValidationService validationService)
	{
		this.gson = gson;
		this.validationService = validationService;
	}

	public synchronized void loadBundledCatalog()
	{
		if (loaded)
		{
			return;
		}
		try
		{
			Map<String, byte[]> rawBytes = new HashMap<>();
			CatalogManifest loadedManifest = loadObject("manifest.json", CatalogManifest.class, rawBytes);
			List<MoneyMakingMethod> loadedMethods = loadList("methods.json", new TypeToken<List<MoneyMakingMethod>>() {}.getType(), rawBytes);
			List<CatalogItem> loadedItems = loadList("items.json", new TypeToken<List<CatalogItem>>() {}.getType(), rawBytes);
			List<NpcShop> loadedShops = loadList("shops.json", new TypeToken<List<NpcShop>>() {}.getType(), rawBytes);
			RevenantsCatalog loadedRevs = loadObject("revenants.json", RevenantsCatalog.class, rawBytes);
			List<SailingMethodInfo> loadedSailing = loadList("sailing.json", new TypeToken<List<SailingMethodInfo>>() {}.getType(), rawBytes);
			List<WildernessMethodInfo> loadedWild = loadList("wilderness.json", new TypeToken<List<WildernessMethodInfo>>() {}.getType(), rawBytes);
			List<ProtectedItemRule> loadedProtected = loadList("protected-items.json", new TypeToken<List<ProtectedItemRule>>() {}.getType(), rawBytes);
			List<SourceRecord> loadedSources = loadList("sources.json", new TypeToken<List<SourceRecord>>() {}.getType(), rawBytes);

			// Also verify remaining files exist in rawBytes for SHA-256 verification
			readResourceBytes("requirements.json", rawBytes);
			readResourceBytes("drop-tables.json", rawBytes);

			ValidationResult result = validationService.validateCatalog(
				loadedManifest, loadedMethods, loadedItems, loadedShops,
				loadedRevs, loadedSailing, loadedWild, rawBytes
			);
			this.lastValidation = result;
			if (!result.isValid())
			{
				log.warn("Bundled catalog reported validation warnings/errors: {}", result.getErrors());
			}

			Map<String, MoneyMakingMethod> mMap = new HashMap<>();
			for (MoneyMakingMethod m : loadedMethods)
			{
				mMap.put(m.getId(), m);
			}
			Map<Integer, CatalogItem> iMap = new HashMap<>();
			for (CatalogItem it : loadedItems)
			{
				iMap.put(it.getItemId(), it);
			}
			Map<Integer, ProtectedItemRule> pMap = new HashMap<>();
			for (ProtectedItemRule rule : loadedProtected)
			{
				pMap.put(rule.getItemId(), rule);
			}

			this.manifest = loadedManifest;
			this.methods = Collections.unmodifiableList(loadedMethods);
			this.methodsById = Collections.unmodifiableMap(mMap);
			this.items = Collections.unmodifiableList(loadedItems);
			this.itemsById = Collections.unmodifiableMap(iMap);
			this.shops = Collections.unmodifiableList(loadedShops);
			this.revenantsCatalog = loadedRevs != null ? loadedRevs : new RevenantsCatalog();
			this.sailingMethods = Collections.unmodifiableList(loadedSailing);
			this.wildernessMethods = Collections.unmodifiableList(loadedWild);
			this.protectedItems = Collections.unmodifiableList(loadedProtected);
			this.protectedByItemId = Collections.unmodifiableMap(pMap);
			this.sources = Collections.unmodifiableList(loadedSources);
			this.loaded = true;

			log.info("Loaded bundled Ironman Money Making catalog v{} ({} methods, {} items, {} shops, {} revenants, {} sailing)",
				manifest != null ? manifest.getCatalogVersion() : "unknown",
				methods.size(), items.size(), shops.size(),
				revenantsCatalog.getRevenants().size(), sailingMethods.size());
		}
		catch (IOException | JsonParseException ex)
		{
			log.error("Failed to load bundled Ironman Money Making catalog", ex);
			this.lastValidation = ValidationResult.fail(Collections.singletonList(ex.getMessage()), Collections.emptyList());
		}
	}

	private byte[] readResourceBytes(String filename, Map<String, byte[]> sink) throws IOException
	{
		String path = BASE_PATH + filename;
		try (InputStream in = MoneyMakingRepository.class.getResourceAsStream(path))
		{
			if (in == null)
			{
				throw new IOException("Missing bundled resource: " + path);
			}
			ByteArrayOutputStream out = new ByteArrayOutputStream();
			byte[] buf = new byte[8192];
			int read;
			while ((read = in.read(buf)) != -1)
			{
				out.write(buf, 0, read);
			}
			byte[] bytes = out.toByteArray();
			sink.put(filename, bytes);
			return bytes;
		}
	}

	private <T> T loadObject(String filename, Class<T> clazz, Map<String, byte[]> sink) throws IOException
	{
		byte[] bytes = readResourceBytes(filename, sink);
		return gson.fromJson(new String(bytes, StandardCharsets.UTF_8), clazz);
	}

	private <T> List<T> loadList(String filename, Type listType, Map<String, byte[]> sink) throws IOException
	{
		byte[] bytes = readResourceBytes(filename, sink);
		List<T> result = gson.fromJson(new String(bytes, StandardCharsets.UTF_8), listType);
		return result != null ? result : Collections.emptyList();
	}

	public boolean isLoaded()
	{
		return loaded;
	}

	public CatalogManifest getManifest()
	{
		return manifest;
	}

	public List<MoneyMakingMethod> getMethods()
	{
		return methods;
	}

	public Optional<MoneyMakingMethod> findMethodById(String id)
	{
		return Optional.ofNullable(methodsById.get(id));
	}

	public List<CatalogItem> getItems()
	{
		return items;
	}

	public Optional<CatalogItem> findItemById(int itemId)
	{
		return Optional.ofNullable(itemsById.get(itemId));
	}

	public List<NpcShop> getShops()
	{
		return shops;
	}

	public RevenantsCatalog getRevenantsCatalog()
	{
		return revenantsCatalog;
	}

	public List<SailingMethodInfo> getSailingMethods()
	{
		return sailingMethods;
	}

	public List<WildernessMethodInfo> getWildernessMethods()
	{
		return wildernessMethods;
	}

	public List<ProtectedItemRule> getProtectedItems()
	{
		return protectedItems;
	}

	public Optional<ProtectedItemRule> findProtectionRule(int itemId)
	{
		return Optional.ofNullable(protectedByItemId.get(itemId));
	}

	public List<SourceRecord> getSources()
	{
		return sources;
	}

	public ValidationResult getLastValidation()
	{
		return lastValidation;
	}
}
