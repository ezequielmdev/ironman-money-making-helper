package com.ck8.ironmanmoneymaking.data;

/**
 * Categories for organizing and filtering Ironman money making methods.
 */
public enum MethodCategory
{
	EARLY_GAME("cat.early_game", "Early Game"),
	MID_GAME("cat.mid_game", "Mid Game"),
	LATE_GAME("cat.late_game", "Late Game"),
	ENDGAME("cat.endgame", "Endgame"),
	SKILLING("cat.skilling", "Skilling"),
	PVM("cat.pvm", "PvM"),
	REVENANTS("cat.revenants", "Revenants"),
	WILDERNESS("cat.wilderness", "Wilderness"),
	SAILING("cat.sailing", "Sailing"),
	THIEVING("cat.thieving", "Thieving"),
	SLAYER("cat.slayer", "Slayer"),
	HIGH_ALCHEMY("cat.high_alchemy", "High Alchemy"),
	SHOPS("cat.shops", "Shops"),
	PASSIVE("cat.passive", "Passive / Daily"),
	LOW_INTENSITY("cat.low_intensity", "Low Intensity"),
	ONE_TIME("cat.one_time", "One-Time");

	private final String i18nKey;
	private final String defaultLabel;

	MethodCategory(String i18nKey, String defaultLabel)
	{
		this.i18nKey = i18nKey;
		this.defaultLabel = defaultLabel;
	}

	public String getI18nKey()
	{
		return i18nKey;
	}

	public String getDefaultLabel()
	{
		return defaultLabel;
	}
}
