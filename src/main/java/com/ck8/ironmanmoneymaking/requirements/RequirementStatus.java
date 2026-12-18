package com.ck8.ironmanmoneymaking.requirements;

/**
 * Exhaustive requirement availability states for an Ironman money making method.
 * Unknown requirements are never treated as satisfied.
 */
public enum RequirementStatus
{
	AVAILABLE("Available", true),
	ALMOST_UNLOCKED("Almost Unlocked", false),
	LOCKED("Locked", false),
	MISSING_SUPPLIES("Missing Supplies", false),
	MISSING_CAPITAL("Missing Capital", false),
	MISSING_EQUIPMENT("Missing Equipment", false),
	UNKNOWN_REQUIREMENTS("Unknown Requirements", false),
	NOT_RECOMMENDED_FOR_ACCOUNT_MODE("Not Recommended for Account Mode", false);

	private final String defaultLabel;
	private final boolean runnableNow;

	RequirementStatus(String defaultLabel, boolean runnableNow)
	{
		this.defaultLabel = defaultLabel;
		this.runnableNow = runnableNow;
	}

	public String getDefaultLabel()
	{
		return defaultLabel;
	}

	public boolean isRunnableNow()
	{
		return runnableNow;
	}
}
