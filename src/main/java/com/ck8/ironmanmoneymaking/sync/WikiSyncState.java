package com.ck8.ironmanmoneymaking.sync;

import lombok.Builder;
import lombok.Value;

@Value
@Builder(toBuilder = true)
public class WikiSyncState
{
	@Builder.Default
	WikiSyncStatus status = WikiSyncStatus.USING_BUNDLED_DATABASE;
	@Builder.Default
	String localCatalogVersion = "2026.12.17";
	@Builder.Default
	String remoteCatalogVersion = "";
	@Builder.Default
	long localWikiRevision = 0L;
	@Builder.Default
	long remoteWikiRevision = 0L;
	@Builder.Default
	String lastSyncAttemptIso = "Never";
	@Builder.Default
	String lastSuccessfulSyncIso = "Bundled";
	@Builder.Default
	int totalMethods = 0;
	@Builder.Default
	int newMethods = 0;
	@Builder.Default
	int updatedMethods = 0;
	@Builder.Default
	int removedMethods = 0;
	@Builder.Default
	String detailMessage = "Offline-first bundled database active.";
}
