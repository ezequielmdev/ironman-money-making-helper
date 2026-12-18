package com.ck8.ironmanmoneymaking.recommendation;

public enum SortMode
{
	BEST_OVERALL("Best Overall"),
	HIGHEST_RAW_GP("Highest Raw GP/hr"),
	HIGHEST_NET_GP("Highest Net GP/hr"),
	HIGHEST_SUSTAINABLE_GP("Highest Sustainable GP/hr"),
	HIGHEST_IMMEDIATE_GP("Highest Immediate GP"),
	LOWEST_REQUIREMENTS("Lowest Requirements"),
	LOWEST_CAPITAL("Lowest Capital"),
	LOWEST_INTENSITY("Lowest Intensity (AFK)"),
	BEST_PASSIVE("Best Passive / Daily"),
	BEST_XP_AND_GP("Best XP + GP"),
	BEST_PVM("Best PvM"),
	BEST_SKILLING("Best Skilling"),
	BEST_WILDERNESS("Best Wilderness"),
	BEST_NON_WILDERNESS("Best Non-Wilderness");

	private final String label;

	SortMode(String label)
	{
		this.label = label;
	}

	public String getLabel()
	{
		return label;
	}
}
