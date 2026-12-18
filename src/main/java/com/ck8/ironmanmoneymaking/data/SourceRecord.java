package com.ck8.ironmanmoneymaking.data;

import java.util.HashMap;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Tracks monitored OSRS Wiki pages, revision IDs, and license attribution.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SourceRecord
{
	private String id;
	private String pageTitle;
	private long pageId;
	private long revisionId;
	private String revisionTimestamp;
	private String url;
	private String license;
	private String category;
}
