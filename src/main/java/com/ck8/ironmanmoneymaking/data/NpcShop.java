package com.ck8.ironmanmoneymaking.data;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Declarative NPC shop specification for Ironman selling & price-decay calculations.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NpcShop
{
	private String id;
	private String name;
	private String ownerNpc;
	private String location;
	private String shopType; // SPECIALIZED, GENERAL, RUNE_SHOP, FIXED_PRICE
	private boolean generalStore;

	/**
	 * Initial buy multiplier in permille (e.g., 600 = 60% = High Alch price, 550 = 55%, 500 = 50%, 400 = 40% = Low Alch).
	 */
	private int buyMultiplierPermille;

	/**
	 * Price drop per item above base stock in permille (e.g., 20 = 2% per item, 10 = 1% per item, 0 = fixed price).
	 */
	private int deltaPermille;

	/**
	 * Minimum buy multiplier floor in permille (typically 100 = 10% of item value).
	 */
	@Builder.Default
	private int minBuyMultiplierPermille = 100;

	/**
	 * Fixed override buy prices by item ID (e.g., Eclipse Red = 700 GP at Moonrise Wines).
	 */
	@Builder.Default
	private Map<Integer, Integer> fixedBuyPrices = new HashMap<>();

	/**
	 * Item IDs accepted by specialized shops (empty if generalStore == true).
	 */
	@Builder.Default
	private List<Integer> acceptedItemIds = new ArrayList<>();

	/**
	 * Default base stock per item ID for specialized shops.
	 */
	@Builder.Default
	private Map<Integer, Integer> baseStockByItemId = new HashMap<>();

	@Builder.Default
	private Map<String, Integer> requiredSkills = new HashMap<>();
	@Builder.Default
	private List<String> requiredQuests = new ArrayList<>();
	@Builder.Default
	private List<String> requiredDiaries = new ArrayList<>();
	private String ironmanRules;
	private String notes;
	private String sourceUrl;
}
