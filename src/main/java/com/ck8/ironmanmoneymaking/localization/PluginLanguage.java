package com.ck8.ironmanmoneymaking.localization;

import java.util.Locale;

/**
 * Same 7 languages supported by CK8's Ironman Helper, preserving official English OSRS game terms.
 */
public enum PluginLanguage
{
	EN("English (US / UK / AU)", "/com/ck8/ironmanmoneymaking/flag_us.png", Locale.ENGLISH, false),
	ES("Español", "/com/ck8/ironmanmoneymaking/flag_es.png", new Locale("es"), false),
	PT_BR("Português (BR)", "/com/ck8/ironmanmoneymaking/flag_br.png", new Locale("pt", "BR"), false),
	DE("Deutsch", "/com/ck8/ironmanmoneymaking/flag_de.png", Locale.GERMAN, false),
	FR("Français", "/com/ck8/ironmanmoneymaking/flag_fr.png", Locale.FRENCH, false),
	NL("Nederlands", "/com/ck8/ironmanmoneymaking/flag_nl.png", new Locale("nl"), false),
	JA("日本語 (Japanese)", "/com/ck8/ironmanmoneymaking/flag_jp.png", Locale.JAPANESE, true);

	private final String displayName;
	private final String flagResourcePath;
	private final Locale locale;
	private final boolean nonLatinScript;

	PluginLanguage(String displayName, String flagResourcePath, Locale locale, boolean nonLatinScript)
	{
		this.displayName = displayName;
		this.flagResourcePath = flagResourcePath;
		this.locale = locale;
		this.nonLatinScript = nonLatinScript;
	}

	public String getDisplayName()
	{
		return displayName;
	}

	public String getFlagResourcePath()
	{
		return flagResourcePath;
	}

	public Locale getLocale()
	{
		return locale;
	}

	public boolean usesNonLatinScript()
	{
		return nonLatinScript;
	}
}
