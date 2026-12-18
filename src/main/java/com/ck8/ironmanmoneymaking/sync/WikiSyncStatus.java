package com.ck8.ironmanmoneymaking.sync;

public enum WikiSyncStatus
{
	USING_BUNDLED_DATABASE("Using bundled database"),
	UP_TO_DATE("Up to date"),
	UPDATE_AVAILABLE("Update available"),
	SYNCHRONIZING("Synchronizing..."),
	VALIDATION_PENDING("Validation pending"),
	OFFLINE("Offline"),
	UPDATE_FAILED("Update failed");

	private final String defaultLabel;

	WikiSyncStatus(String defaultLabel)
	{
		this.defaultLabel = defaultLabel;
	}

	public String getDefaultLabel()
	{
		return defaultLabel;
	}
}
