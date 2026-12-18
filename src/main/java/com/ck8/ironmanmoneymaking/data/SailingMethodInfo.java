package com.ck8.ironmanmoneymaking.data;

import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Specialized Sailing (2025-2026) activity metadata for Shipwreck Salvaging,
 * island gathering, trawling, and maritime PvM.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SailingMethodInfo
{
	private String id;
	private String methodId;
	private String name;
	private String activityType; // SHIPWRECK_SALVAGING, ISLAND_SKILLING, TRAWLING, MARITIME_PVM, PORT_THIEVING
	private int requiredSailingLevel;
	private int recommendedConstructionLevel;
	private String boatTierRequired;
	@Builder.Default
	private List<String> shipUpgradesRequired = new ArrayList<>();
	@Builder.Default
	private List<String> recommendedFacilities = new ArrayList<>();
	@Builder.Default
	private List<String> oceanRegions = new ArrayList<>();
	private double salvagingXpPerAction;
	private double sortingXpPerAction;
	private String averageSpotDuration;
	private long directGpPerHour;
	private long highAlchGpPerHour;
	private long resourceValuePerHour;
	private long upkeepCostPerHour;
	private boolean profitableAlchingTier;
	@Builder.Default
	private List<String> notableDrops = new ArrayList<>();
	@Builder.Default
	private List<String> usefulGear = new ArrayList<>();
	private String notes;
	private String wikiUrl;
}
