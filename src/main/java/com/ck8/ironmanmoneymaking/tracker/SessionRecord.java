package com.ck8.ironmanmoneymaking.tracker;

import java.util.HashMap;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SessionRecord
{
	private String sessionId;
	private String methodId;
	private String methodName;
	private long startEpochMs;
	private long endEpochMs;
	private long activeDurationMs;
	private long rawCoinsGained;
	private long alchLootPotentialGp;
	private long alchCoinsConvertedGp;
	private long artefactPotentialGp;
	private long supplyCostsGp;
	private long unclassifiedDeltaGp;
	private int killsRecorded;
	private int itemsProduced;
	private long xpGained;
	@Builder.Default
	private Map<Integer, Integer> lootCounts = new HashMap<>();
	private boolean active;
	private boolean paused;

	/**
	 * Anti-double-counting net revenue:
	 * When an alchable drop is later alched into coins during the same session,
	 * `alchCoinsConvertedGp` moves from potential into realized coins without counting twice!
	 */
	public long getNetRealizedAndUnrealizedGp()
	{
		long unconvertedAlchPotential = Math.max(0L, alchLootPotentialGp - alchCoinsConvertedGp);
		return (rawCoinsGained + alchCoinsConvertedGp + unconvertedAlchPotential + artefactPotentialGp) - supplyCostsGp;
	}

	public long getObservedGpPerHour()
	{
		if (activeDurationMs <= 0)
		{
			return 0L;
		}
		double hours = activeDurationMs / 3_600_000.0;
		return hours > 0 ? Math.round(getNetRealizedAndUnrealizedGp() / hours) : 0L;
	}

	public long getObservedXpPerHour()
	{
		if (activeDurationMs <= 0)
		{
			return 0L;
		}
		double hours = activeDurationMs / 3_600_000.0;
		return hours > 0 ? Math.round(xpGained / hours) : 0L;
	}

	public double getObservedKillsPerHour()
	{
		if (activeDurationMs <= 0)
		{
			return 0.0;
		}
		double hours = activeDurationMs / 3_600_000.0;
		return hours > 0 ? killsRecorded / hours : 0.0;
	}
}
