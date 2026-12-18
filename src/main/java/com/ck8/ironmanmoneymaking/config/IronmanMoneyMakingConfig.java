package com.ck8.ironmanmoneymaking.config;

import com.ck8.ironmanmoneymaking.localization.PluginLanguage;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Range;

@ConfigGroup(IronmanMoneyMakingConfig.GROUP)
public interface IronmanMoneyMakingConfig extends Config
{
	String GROUP = "ironman-money-making-helper";

	@ConfigSection(
		name = "General & Display",
		description = "Language, Wilderness visibility, and optional reference values.",
		position = 0
	)
	String generalSection = "general";

	@ConfigSection(
		name = "Alchemy & Costs",
		description = "Rune cost assumptions used for High Alchemy & Bank-to-GP net calculations.",
		position = 1
	)
	String alchemySection = "alchemy";

	@ConfigSection(
		name = "Smart Finder Weights",
		description = "Adjust how the Smart Money Finder prioritizes GP, availability, sustainability, AFK, XP, and safety.",
		position = 2,
		closedByDefault = true
	)
	String weightsSection = "weights";

	@ConfigSection(
		name = "Wiki Update Center",
		description = "Offline-first bundled catalog settings and optional read-only manifest checks.",
		position = 3,
		closedByDefault = true
	)
	String syncSection = "sync";

	@ConfigItem(
		keyName = "language",
		name = "Language",
		description = "UI language (official OSRS item, NPC, and quest names remain in English).",
		section = generalSection,
		position = 0
	)
	default PluginLanguage language()
	{
		return PluginLanguage.EN;
	}

	@ConfigItem(
		keyName = "hideWildernessMethods",
		name = "Hide Wilderness Methods",
		description = "Hide all Wilderness and Revenants methods (especially useful for Hardcore Ironman accounts).",
		section = generalSection,
		position = 1
	)
	default boolean hideWildernessMethods()
	{
		return false;
	}

	@ConfigItem(
		keyName = "showGeReferenceValues",
		name = "Show GE Reference Values",
		description = "Optionally display Grand Exchange values strictly as non-spendable secondary references.",
		section = generalSection,
		position = 2
	)
	default boolean showGeReferenceValues()
	{
		return false;
	}

	@ConfigItem(
		keyName = "natureRuneCostGp",
		name = "Nature Rune Cost (GP)",
		description = "Effective cost per Nature rune (default 180 GP shop price; set 0 if self-crafted).",
		section = alchemySection,
		position = 0
	)
	@Range(min = 0, max = 500)
	default int natureRuneCostGp()
	{
		return 180;
	}

	@ConfigItem(
		keyName = "fireRuneCostGp",
		name = "Fire Rune Cost (GP)",
		description = "Cost per Fire rune when no Fire staff or Tome of fire is detected.",
		section = alchemySection,
		position = 1
	)
	@Range(min = 0, max = 50)
	default int fireRuneCostGp()
	{
		return 5;
	}

	@ConfigItem(
		keyName = "weightNetGp",
		name = "Weight: Net GP/hr",
		description = "Relative importance of Real Ironman Net GP/hr in Smart Money Finder.",
		section = weightsSection,
		position = 0
	)
	@Range(min = 0, max = 100)
	default int weightNetGp()
	{
		return 55;
	}

	@ConfigItem(
		keyName = "weightAvailability",
		name = "Weight: Account Availability",
		description = "Relative importance of currently unlocked requirements.",
		section = weightsSection,
		position = 1
	)
	@Range(min = 0, max = 100)
	default int weightAvailability()
	{
		return 22;
	}

	@ConfigItem(
		keyName = "weightSustainability",
		name = "Weight: Sustainability",
		description = "Relative importance of self-sustaining methods vs. banked/limited-stock methods.",
		section = weightsSection,
		position = 2
	)
	@Range(min = 0, max = 100)
	default int weightSustainability()
	{
		return 10;
	}

	@ConfigItem(
		keyName = "weightLowIntensity",
		name = "Weight: Low Intensity (AFK)",
		description = "Relative preference for lower click-intensity / AFK methods.",
		section = weightsSection,
		position = 3
	)
	@Range(min = 0, max = 100)
	default int weightLowIntensity()
	{
		return 4;
	}

	@ConfigItem(
		keyName = "weightXpSynergy",
		name = "Weight: XP Synergy",
		description = "Relative preference for methods that also grant strong skill XP.",
		section = weightsSection,
		position = 4
	)
	@Range(min = 0, max = 100)
	default int weightXpSynergy()
	{
		return 5;
	}

	@ConfigItem(
		keyName = "weightSafety",
		name = "Weight: Safety",
		description = "Relative preference for safe non-Wilderness / HCIM-safe methods.",
		section = weightsSection,
		position = 5
	)
	@Range(min = 0, max = 100)
	default int weightSafety()
	{
		return 4;
	}

	@ConfigItem(
		keyName = "enableRemoteManifestCheck",
		name = "Enable Remote Catalog Version Check",
		description = "Opt-in read-only HTTPS check against GitHub manifest.json to see if a newer Wiki catalog version exists. Never downloads code or sends account data.",
		warning = "This feature submits your IP address to a 3rd-party server not controlled or verified by RuneLite developers",
		section = syncSection,
		position = 0
	)
	default boolean enableRemoteManifestCheck()
	{
		return false;
	}
}
