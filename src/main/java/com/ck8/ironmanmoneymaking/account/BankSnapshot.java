package com.ck8.ironmanmoneymaking.account;

import java.time.Instant;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Locally persisted snapshot of observed bank contents with explicit timestamp and freshness metadata.
 * Stale bank snapshots are never presented as real-time live data.
 */
@Data
@NoArgsConstructor
public class BankSnapshot
{
	public static final long DEFAULT_FRESHNESS_WINDOW_MS = 15L * 60L * 1000L; // 15 minutes

	private Map<Integer, Integer> itemCounts = new HashMap<>();
	private long observedEpochMs = 0L;
	private boolean observedInCurrentSession = false;
	private String characterName = "";

	public BankSnapshot(Map<Integer, Integer> itemCounts, long observedEpochMs, boolean observedInCurrentSession, String characterName)
	{
		this.itemCounts = itemCounts != null ? new HashMap<>(itemCounts) : new HashMap<>();
		this.observedEpochMs = observedEpochMs;
		this.observedInCurrentSession = observedInCurrentSession;
		this.characterName = characterName != null ? characterName : "";
	}

	public static BankSnapshot empty()
	{
		return new BankSnapshot(Collections.emptyMap(), 0L, false, "");
	}

	public boolean hasData()
	{
		return observedEpochMs > 0L && itemCounts != null && !itemCounts.isEmpty();
	}

	public boolean isFresh(long nowEpochMs)
	{
		if (!observedInCurrentSession || observedEpochMs <= 0L)
		{
			return false;
		}
		return (nowEpochMs - observedEpochMs) <= DEFAULT_FRESHNESS_WINDOW_MS;
	}

	public boolean isStale(long nowEpochMs)
	{
		return observedEpochMs > 0L && !isFresh(nowEpochMs);
	}

	public int getCount(int itemId)
	{
		if (itemCounts == null || itemId <= 0)
		{
			return 0;
		}
		return itemCounts.getOrDefault(itemId, 0);
	}

	public String getObservedIsoTimestamp()
	{
		if (observedEpochMs <= 0L)
		{
			return "Never";
		}
		return Instant.ofEpochMilli(observedEpochMs).toString();
	}
}
