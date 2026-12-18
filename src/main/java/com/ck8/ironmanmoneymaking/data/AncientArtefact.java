package com.ck8.ironmanmoneymaking.data;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Verified Ancient Artefact specification from OSRS Wiki (rev 15419202).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AncientArtefact
{
	private int itemId;
	private String name;
	private long emblemTraderGp;
	private long highAlchGp;
	private int chiselEtherYield;
	private double unskulledWeightOutOf40;
	private double skulledWeightOutOf22;
	private String exchangeNpc;
	private String exchangeLocation;
	private String exchangeRequirement;
	@Builder.Default
	private boolean alwaysLostOnDeath = true;
}
