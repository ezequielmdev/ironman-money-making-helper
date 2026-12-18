package com.ck8.ironmanmoneymaking.data;

public enum ConfidenceLevel
{
	HIGH("High"),
	MEDIUM("Medium"),
	LOW("Low"),
	EXPERIMENTAL("Experimental");

	private final String label;

	ConfidenceLevel(String label)
	{
		this.label = label;
	}

	public String getLabel()
	{
		return label;
	}
}
