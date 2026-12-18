package com.ck8.ironmanmoneymaking.data;

import java.util.ArrayList;
import java.util.List;
import lombok.Data;

@Data
public class RevenantsCatalog
{
	private long entryFeeGp = 100_000L;
	private String caveWildernessRange = "17-40";
	private String combatZone = "SINGLES_PLUS";
	private int teleportDelayTicksWithoutHardDiary = 2;
	private String ironmanMvpUpdateDate = "2026-03-25";
	private long wikiRevisionId;
	private List<RevenantProfile> revenants = new ArrayList<>();
	private List<AncientArtefact> ancientArtefacts = new ArrayList<>();
}
