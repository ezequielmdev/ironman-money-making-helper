package com.ck8.ironmanmoneymaking.localization;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import javax.inject.Singleton;
import lombok.extern.slf4j.Slf4j;

/**
 * Loads UTF-8 localized UI bundles for all 7 supported languages with automatic English fallback.
 */
@Slf4j
@Singleton
public class LocalizationService
{
	private final Map<PluginLanguage, Properties> bundles = new EnumMap<>(PluginLanguage.class);
	private final Map<PluginLanguage, Properties> catalogBundles = new EnumMap<>(PluginLanguage.class);

	public LocalizationService()
	{
		loadBundle(PluginLanguage.EN, "/i18n/messages_en.properties");
		loadBundle(PluginLanguage.ES, "/i18n/messages_es.properties");
		loadBundle(PluginLanguage.PT_BR, "/i18n/messages_pt_BR.properties");
		loadBundle(PluginLanguage.DE, "/i18n/messages_de.properties");
		loadBundle(PluginLanguage.FR, "/i18n/messages_fr.properties");
		loadBundle(PluginLanguage.NL, "/i18n/messages_nl.properties");
		loadBundle(PluginLanguage.JA, "/i18n/messages_ja.properties");

		loadCatalogBundle(PluginLanguage.ES, "/i18n/catalog_es.properties");
		loadCatalogBundle(PluginLanguage.PT_BR, "/i18n/catalog_pt_BR.properties");
		loadCatalogBundle(PluginLanguage.DE, "/i18n/catalog_de.properties");
		loadCatalogBundle(PluginLanguage.FR, "/i18n/catalog_fr.properties");
		loadCatalogBundle(PluginLanguage.NL, "/i18n/catalog_nl.properties");
		loadCatalogBundle(PluginLanguage.JA, "/i18n/catalog_ja.properties");
	}

	private void loadBundle(PluginLanguage language, String resourcePath)
	{
		bundles.put(language, readUtf8Properties(resourcePath));
	}

	private void loadCatalogBundle(PluginLanguage language, String resourcePath)
	{
		catalogBundles.put(language, readUtf8Properties(resourcePath));
	}

	private Properties readUtf8Properties(String resourcePath)
	{
		Properties props = new Properties();
		try (InputStream in = LocalizationService.class.getResourceAsStream(resourcePath))
		{
			if (in != null)
			{
				try (InputStreamReader reader = new InputStreamReader(in, StandardCharsets.UTF_8))
				{
					props.load(reader);
				}
			}
			else
			{
				log.warn("Missing localization bundle: {}", resourcePath);
			}
		}
		catch (IOException ex)
		{
			log.warn("Failed reading localization bundle {}: {}", resourcePath, ex.getMessage());
		}
		return props;
	}

	/**
	 * Translates a declarative catalog field (method description, guide step, limitation, shop rule,
	 * sailing note, or protected item warning) while preserving OSRS proper nouns in English.
	 * Automatically falls back to the original English catalog text for EN or newly synced methods.
	 */
	public String translateCatalog(PluginLanguage language, String catalogKey, String englishFallback)
	{
		if (language == null || language == PluginLanguage.EN || catalogKey == null)
		{
			return englishFallback != null ? englishFallback : "";
		}
		Properties props = catalogBundles.get(language);
		if (props != null)
		{
			String val = props.getProperty(catalogKey);
			if (val != null && !val.isEmpty())
			{
				return val;
			}
		}
		return englishFallback != null ? englishFallback : "";
	}

	public Set<String> getCatalogKeys(PluginLanguage language)
	{
		Properties props = catalogBundles.get(language);
		return props != null ? props.stringPropertyNames() : Collections.emptySet();
	}

	public String t(PluginLanguage language, String key)
	{
		PluginLanguage resolved = language != null ? language : PluginLanguage.EN;
		Properties langProps = bundles.get(resolved);
		if (langProps != null)
		{
			String val = langProps.getProperty(key);
			if (val != null && !val.isEmpty())
			{
				return val;
			}
		}
		Properties fallback = bundles.get(PluginLanguage.EN);
		if (fallback != null)
		{
			String val = fallback.getProperty(key);
			if (val != null)
			{
				return val;
			}
		}
		return key;
	}

	public String tf(PluginLanguage language, String key, Object... args)
	{
		String template = t(language, key);
		try
		{
			return String.format(language != null ? language.getLocale() : java.util.Locale.ENGLISH, template, args);
		}
		catch (Exception ex)
		{
			return template;
		}
	}

	public Set<String> getEnglishKeys()
	{
		Properties en = bundles.get(PluginLanguage.EN);
		return en != null ? en.stringPropertyNames() : Collections.emptySet();
	}

	public boolean hasKey(PluginLanguage language, String key)
	{
		Properties props = bundles.get(language);
		return props != null && props.containsKey(key);
	}
}
