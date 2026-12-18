package com.ck8.ironmanmoneymaking.persistence;

import com.ck8.ironmanmoneymaking.account.BankSnapshot;
import com.ck8.ironmanmoneymaking.goals.GpGoal;
import com.ck8.ironmanmoneymaking.tracker.SessionRecord;
import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import net.runelite.client.util.Filepath;

/**
 * Per-character local JSON persistence built strictly on RuneLite's Filepath API.
 * Stores zero credentials and never transmits data externally.
 */
@Slf4j
@Singleton
public class LocalStorageService
{
	private final Gson gson;
	private volatile Filepath storageRoot;
	private volatile String activeProfileKey = "default";
	private volatile CharacterProfileData activeData = new CharacterProfileData();

	@Inject
	public LocalStorageService(Gson gson)
	{
		this.gson = gson.newBuilder().setPrettyPrinting().create();
	}

	public void setStorageRoot(Filepath storageRoot)
	{
		this.storageRoot = storageRoot;
	}

	public synchronized CharacterProfileData loadProfile(String profileKey, String characterName)
	{
		String safeKey = sanitizeProfileKey(profileKey);
		this.activeProfileKey = safeKey;
		if (storageRoot == null)
		{
			this.activeData = new CharacterProfileData();
			this.activeData.setCharacterName(characterName != null ? characterName : "");
			return this.activeData;
		}

		try
		{
			storageRoot.createDirectories();
			Filepath file = storageRoot.joinSegment(safeKey + ".json");
			if (file.exists() && file.isFile())
			{
				try (Reader reader = file.openBufferedReader())
				{
					CharacterProfileData loaded = gson.fromJson(reader, CharacterProfileData.class);
					if (loaded != null)
					{
						// Loaded bank snapshot from disk is NOT from current live session until bank is reopened
						if (loaded.getLastBankSnapshot() != null)
						{
							loaded.getLastBankSnapshot().setObservedInCurrentSession(false);
						}
						this.activeData = loaded;
						if (characterName != null && !characterName.isEmpty())
						{
							this.activeData.setCharacterName(characterName);
						}
						return this.activeData;
					}
				}
			}
		}
		catch (IOException | JsonParseException ex)
		{
			log.debug("Could not load local profile {}: {}", safeKey, ex.getMessage());
		}

		this.activeData = new CharacterProfileData();
		this.activeData.setCharacterName(characterName != null ? characterName : "");
		return this.activeData;
	}

	public synchronized void saveActiveProfile()
	{
		if (storageRoot == null || activeData == null)
		{
			return;
		}
		try
		{
			storageRoot.createDirectories();
			Filepath file = storageRoot.joinSegment(activeProfileKey + ".json");
			try (Writer writer = file.openBufferedWriter())
			{
				gson.toJson(activeData, writer);
			}
		}
		catch (IOException ex)
		{
			log.debug("Failed saving local profile {}: {}", activeProfileKey, ex.getMessage());
		}
	}

	public synchronized boolean exportSessions(Filepath targetFile)
	{
		if (targetFile == null || activeData == null)
		{
			return false;
		}
		try (Writer writer = targetFile.openBufferedWriter())
		{
			gson.toJson(activeData.getSessionHistory(), writer);
			return true;
		}
		catch (IOException ex)
		{
			log.debug("Failed exporting session history: {}", ex.getMessage());
			return false;
		}
	}

	public CharacterProfileData getActiveData()
	{
		return activeData;
	}

	public String getActiveProfileKey()
	{
		return activeProfileKey;
	}

	public static String sanitizeProfileKey(String raw)
	{
		if (raw == null || raw.trim().isEmpty())
		{
			return "default";
		}
		String cleaned = raw.trim().toLowerCase().replaceAll("[^a-z0-9_-]", "_");
		return cleaned.isEmpty() ? "default" : cleaned;
	}

	@Data
	public static class CharacterProfileData
	{
		private String characterName = "";
		private BankSnapshot lastBankSnapshot = BankSnapshot.empty();
		private Map<Integer, Integer> customItemReserves = new HashMap<>();
		private Map<Integer, Integer> uimManualStorage = new HashMap<>();
		private Set<String> favoriteMethodIds = new HashSet<>();
		private List<String> recentMethodIds = new ArrayList<>();
		private Set<String> completedOneTimeMethodIds = new HashSet<>();
		private Map<String, Set<String>> guideCheckedSteps = new HashMap<>();
		private List<GpGoal> goals = new ArrayList<>();
		private List<SessionRecord> sessionHistory = new ArrayList<>();
		private long manualWildernessLossesGp = 0L;
	}
}
