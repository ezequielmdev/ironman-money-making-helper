package com.ck8.ironmanmoneymaking.data;

import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Verified profile of an individual Revenant monster in the Revenant Caves.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RevenantProfile
{
	private String id;
	private String name;
	private int npcId;
	private int combatLevel;
	private int hitpoints;
	private int defenceLevel;
	private int magicLevel;
	private int maxHit;
	private int spawnCount;
	private int minWildernessLevel;
	private int maxWildernessLevel;
	private int respawnTicks;
	private String caveLocation;
	private int iconItemId;

	private int estimatedKillsPerHourBudget;
	private int estimatedKillsPerHourMid;
	private int estimatedKillsPerHourHigh;
	private long supplyCostPerHourBudget;
	private long supplyCostPerHourMid;

	@Builder.Default
	private List<String> recommendedGear = new ArrayList<>();
	@Builder.Default
	private List<String> budgetGear = new ArrayList<>();
	@Builder.Default
	private List<String> supplies = new ArrayList<>();
	private String notes;
	private String wikiUrl;
	private long wikiRevisionId;
}
