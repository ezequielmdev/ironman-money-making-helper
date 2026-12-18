package com.ck8.ironmanmoneymaking.profit;

/**
 * Mutually exclusive conversion route for an item in a single Ironman profit calculation.
 * Enforces the anti-double-counting rule: an item can only convert via ONE route at a time.
 */
public enum ConversionRoute
{
	RAW_COINS,
	HIGH_ALCHEMY,
	NPC_SHOP,
	ARTEFACT_EXCHANGE,
	PROCESS_THEN_ALCH,
	RESERVE_RESOURCE_ONLY
}
