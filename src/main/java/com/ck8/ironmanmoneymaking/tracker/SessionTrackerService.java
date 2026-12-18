package com.ck8.ironmanmoneymaking.tracker;

import com.ck8.ironmanmoneymaking.data.MoneyMakingMethod;
import com.ck8.ironmanmoneymaking.persistence.LocalStorageService;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.inject.Inject;
import javax.inject.Singleton;

/**
 * Live Money Making Session Tracker.
 * Strictly guards against:
 * 1. Counting bank withdrawals as profit or bank deposits as losses.
 * 2. Double-counting an alchable drop AND its subsequent High Alchemy coin conversion.
 * 3. Misclassifying unexplained balance changes (explicitly marks them as unclassifiedDeltaGp).
 */
@Singleton
public class SessionTrackerService
{
	private final LocalStorageService storageService;

	private volatile SessionRecord activeSession;
	private volatile long lastResumeEpochMs = 0L;
	private volatile boolean bankInterfaceOpen = false;

	@Inject
	public SessionTrackerService(LocalStorageService storageService)
	{
		this.storageService = storageService;
	}

	public synchronized SessionRecord startSession(MoneyMakingMethod method)
	{
		if (activeSession != null && activeSession.isActive())
		{
			stopSession();
		}
		long now = System.currentTimeMillis();
		SessionRecord rec = SessionRecord.builder()
			.sessionId(UUID.randomUUID().toString())
			.methodId(method != null ? method.getId() : "custom")
			.methodName(method != null ? method.getName() : "Custom Session")
			.startEpochMs(now)
			.active(true)
			.paused(false)
			.build();
		this.activeSession = rec;
		this.lastResumeEpochMs = now;
		return rec;
	}

	public synchronized void pauseSession()
	{
		if (activeSession == null || !activeSession.isActive() || activeSession.isPaused())
		{
			return;
		}
		accumulateElapsed(System.currentTimeMillis());
		activeSession.setPaused(true);
	}

	public synchronized void resumeSession()
	{
		if (activeSession == null || !activeSession.isActive() || !activeSession.isPaused())
		{
			return;
		}
		lastResumeEpochMs = System.currentTimeMillis();
		activeSession.setPaused(false);
	}

	public synchronized SessionRecord stopSession()
	{
		if (activeSession == null)
		{
			return null;
		}
		long now = System.currentTimeMillis();
		if (!activeSession.isPaused())
		{
			accumulateElapsed(now);
		}
		activeSession.setEndEpochMs(now);
		activeSession.setActive(false);
		activeSession.setPaused(false);

		SessionRecord finished = activeSession;
		activeSession = null;

		LocalStorageService.CharacterProfileData profile = storageService.getActiveData();
		if (profile != null)
		{
			profile.getSessionHistory().add(0, finished);
			storageService.saveActiveProfile();
		}
		return finished;
	}

	public void setBankInterfaceOpen(boolean open)
	{
		this.bankInterfaceOpen = open;
	}

	public boolean isBankInterfaceOpen()
	{
		return bankInterfaceOpen;
	}

	/**
	 * Records an inventory coin change. If the bank interface is open (or a matching bank delta occurred),
	 * the transfer is ignored so bank withdrawals are never counted as profit and deposits are never losses.
	 */
	public synchronized void recordInventoryCoinDelta(long inventoryCoinDelta, long bankCoinDelta, boolean causedByHighAlch)
	{
		if (activeSession == null || !activeSession.isActive() || activeSession.isPaused() || inventoryCoinDelta == 0)
		{
			return;
		}
		// Exact bank transfer cancellation: inv +X and bank -X (or bank UI open)
		if (bankInterfaceOpen || (bankCoinDelta != 0 && inventoryCoinDelta == -bankCoinDelta))
		{
			return;
		}

		if (causedByHighAlch && inventoryCoinDelta > 0)
		{
			// Moves GP from unrealized alch potential into realized alch coins without double-counting
			activeSession.setAlchCoinsConvertedGp(activeSession.getAlchCoinsConvertedGp() + inventoryCoinDelta);
		}
		else if (inventoryCoinDelta > 0)
		{
			activeSession.setRawCoinsGained(activeSession.getRawCoinsGained() + inventoryCoinDelta);
		}
		else
		{
			// Negative delta outside bank: record as supply cost or unclassified if unknown
			activeSession.setUnclassifiedDeltaGp(activeSession.getUnclassifiedDeltaGp() + inventoryCoinDelta);
		}
	}

	public synchronized void recordAlchableLootDrop(int itemId, int quantity, long unitHighAlchGp)
	{
		if (activeSession == null || !activeSession.isActive() || activeSession.isPaused() || quantity <= 0)
		{
			return;
		}
		activeSession.getLootCounts().merge(itemId, quantity, Integer::sum);
		activeSession.setAlchLootPotentialGp(activeSession.getAlchLootPotentialGp() + (quantity * Math.max(0L, unitHighAlchGp)));
	}

	public synchronized void recordArtefactDrop(int itemId, long emblemTraderGp)
	{
		if (activeSession == null || !activeSession.isActive() || activeSession.isPaused())
		{
			return;
		}
		activeSession.getLootCounts().merge(itemId, 1, Integer::sum);
		activeSession.setArtefactPotentialGp(activeSession.getArtefactPotentialGp() + Math.max(0L, emblemTraderGp));
	}

	public synchronized void recordSupplyCost(long costGp)
	{
		if (activeSession == null || !activeSession.isActive() || activeSession.isPaused() || costGp <= 0)
		{
			return;
		}
		activeSession.setSupplyCostsGp(activeSession.getSupplyCostsGp() + costGp);
	}

	public synchronized void recordKill()
	{
		if (activeSession != null && activeSession.isActive() && !activeSession.isPaused())
		{
			activeSession.setKillsRecorded(activeSession.getKillsRecorded() + 1);
		}
	}

	public synchronized void recordXpGain(long xpDelta)
	{
		if (activeSession != null && activeSession.isActive() && !activeSession.isPaused() && xpDelta > 0)
		{
			activeSession.setXpGained(activeSession.getXpGained() + xpDelta);
		}
	}

	public synchronized void applyManualCorrection(long deltaRawCoins, long deltaSupplyCosts)
	{
		if (activeSession != null)
		{
			activeSession.setRawCoinsGained(Math.max(0L, activeSession.getRawCoinsGained() + deltaRawCoins));
			activeSession.setSupplyCostsGp(Math.max(0L, activeSession.getSupplyCostsGp() + deltaSupplyCosts));
		}
	}

	public synchronized void deleteHistorySession(String sessionId)
	{
		LocalStorageService.CharacterProfileData profile = storageService.getActiveData();
		if (profile != null && sessionId != null)
		{
			profile.getSessionHistory().removeIf(s -> sessionId.equals(s.getSessionId()));
			storageService.saveActiveProfile();
		}
	}

	public synchronized SessionRecord getLiveSessionSnapshot()
	{
		if (activeSession == null)
		{
			return null;
		}
		if (!activeSession.isPaused())
		{
			long now = System.currentTimeMillis();
			accumulateElapsed(now);
		}
		return activeSession;
	}

	public List<SessionRecord> getHistory()
	{
		LocalStorageService.CharacterProfileData profile = storageService.getActiveData();
		return profile != null ? new ArrayList<>(profile.getSessionHistory()) : new ArrayList<>();
	}

	private void accumulateElapsed(long now)
	{
		if (lastResumeEpochMs > 0 && now > lastResumeEpochMs)
		{
			activeSession.setActiveDurationMs(activeSession.getActiveDurationMs() + (now - lastResumeEpochMs));
		}
		lastResumeEpochMs = now;
	}
}
