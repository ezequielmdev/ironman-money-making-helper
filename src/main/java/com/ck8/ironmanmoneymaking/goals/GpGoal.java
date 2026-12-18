package com.ck8.ironmanmoneymaking.goals;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GpGoal
{
	private String id;
	private String title;
	private String category; // CUSTOM, CONSTRUCTION, SMITHING, RUNES, SAILING_UPGRADES, GEAR
	private long targetGp;
	private boolean active;
	private long createdEpochMs;
}
