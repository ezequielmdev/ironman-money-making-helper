package com.ck8.ironmanmoneymaking.data;

import java.util.HashMap;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Independent catalog version manifest with SHA-256 checksums for every JSON file.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CatalogManifest
{
	private String catalogVersion;
	private String schemaVersion;
	private String generatedAtUtc;
	private long primaryWikiRevisionId;
	private int totalMethods;
	private int totalItems;
	private int totalShops;
	private int totalRevenants;
	private int totalSailingMethods;
	private int totalWildernessMethods;
	private int newMethodsCount;
	private int updatedMethodsCount;
	private int removedMethodsCount;
	@Builder.Default
	private Map<String, String> fileSha256 = new HashMap<>();
	private String license;
	private String notes;
}
