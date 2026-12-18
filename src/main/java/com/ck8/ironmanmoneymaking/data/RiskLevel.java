package com.ck8.ironmanmoneymaking.data;

public enum RiskLevel
{
	SAFE("Safe", 0),
	LOW("Low", 1),
	MEDIUM("Medium", 2),
	HIGH("High", 3),
	EXTREME_WILDERNESS("Wilderness PvP", 4);

	private final String label;
	private final int severity;

	RiskLevel(String label, int severity)
	{
		this.label = label;
		this.severity = severity;
	}

	public String getLabel()
	{
		return label;
	}

	public int getSeverity()
	{
		return severity;
	}

	public boolean isDangerousForHcim()
	{
		return severity >= MEDIUM.severity;
	}

	public boolean isWilderness()
	{
		return this == EXTREME_WILDERNESS;
	}
}
