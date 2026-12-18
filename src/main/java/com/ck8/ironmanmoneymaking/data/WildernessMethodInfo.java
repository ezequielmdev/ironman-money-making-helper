package com.ck8.ironmanmoneymaking.data;

import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Wilderness-specific activity profile including entry fees, Wilderness depth,
 * and safe non-Wilderness comparison method IDs.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WildernessMethodInfo
{
	private String id;
	private String methodId;
	private String name;
	private int minWildernessLevel;
	private int maxWildernessLevel;
	private String combatZoneType; // SINGLES_PLUS, MULTI, SINGLES
	private long entryFeeGp;
	private boolean requiresLootingBag;
	private boolean teleportDelayWithoutHardDiary;
	private long typicalGrossGpPerHour;
	private long typicalAlchGpPerHour;
	private long typicalRawGpPerHour;
	private long typicalSupplyCostPerHour;
	private long typicalRiskGearGp;
	private String hcimWarning;
	@Builder.Default
	private List<String> safeAlternativeMethodIds = new ArrayList<>();
	private String wikiUrl;
}
