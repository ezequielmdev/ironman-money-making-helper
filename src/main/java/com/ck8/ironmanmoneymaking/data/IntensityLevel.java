package com.ck8.ironmanmoneymaking.data;

public enum IntensityLevel
{
	AFK("AFK", 1),
	LOW("Low", 2),
	MEDIUM("Medium", 3),
	HIGH("High", 4),
	VERY_HIGH("Very High", 5);

	private final String label;
	private final int score;

	IntensityLevel(String label, int score)
	{
		this.label = label;
		this.score = score;
	}

	public String getLabel()
	{
		return label;
	}

	public int getScore()
	{
		return score;
	}
}
