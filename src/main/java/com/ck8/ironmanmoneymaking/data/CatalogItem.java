package com.ck8.ironmanmoneymaking.data;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Verified OSRS item metadata from the OSRS Wiki item mapping API.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CatalogItem
{
	private int itemId;
	private String name;
	private int storeValue;
	private int highAlch;
	private int lowAlch;
	private int geReferencePrice;
	private boolean members;
	private boolean alchable;
	private boolean tradeable;
	private String category;
	private String processingOutputName;
	private int processingOutputItemId;
	private int processingInputQuantity;
	private String processingSkill;
	private int processingLevel;
	private int processingExtraCostGp;
	private String notes;
}
