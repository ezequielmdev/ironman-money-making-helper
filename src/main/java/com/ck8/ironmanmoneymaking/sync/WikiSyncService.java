package com.ck8.ironmanmoneymaking.sync;

import com.ck8.ironmanmoneymaking.data.CatalogManifest;
import com.ck8.ironmanmoneymaking.data.MoneyMakingRepository;
import com.ck8.ironmanmoneymaking.util.DomainGuard;
import com.ck8.ironmanmoneymaking.validation.DataValidationService;
import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.time.Instant;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

/**
 * Manages the Wiki Update Center status and strictly opt-in read-only HTTPS manifest checks.
 *
 * Compliance & Privacy:
 * - Offline-first by default: never initiates network traffic unless the user explicitly enables
 *   remote update checks in plugin settings (which carries RuneLite's IP warning).
 * - Uses injected OkHttpClient asynchronously via enqueue() (never blocks client thread).
 * - Strictly allowlists HTTPS domains via DomainGuard, caps response size (256 KB),
 *   and validates declarative JSON schema before updating status.
 * - Never downloads or executes remote code or scripts.
 * - Never transmits player username, bank, inventory, or account information.
 */
@Slf4j
@Singleton
public class WikiSyncService
{
	public static final String DEFAULT_MANIFEST_URL =
		"https://raw.githubusercontent.com/ezequielmdev/ironman-money-making-helper/main/src/main/resources/catalog/manifest.json";
	private static final long MAX_MANIFEST_BYTES = 256L * 1024L;
	private static final String USER_AGENT = "IronmanMoneyMakingHelper/1.0 (RuneLite Plugin; CK8)";

	private final OkHttpClient okHttpClient;
	private final Gson gson;
	private final MoneyMakingRepository repository;
	private final DataValidationService validationService;

	private volatile WikiSyncState currentState = WikiSyncState.builder().build();
	private volatile Call activeCall;

	@Inject
	public WikiSyncService(
		OkHttpClient okHttpClient,
		Gson gson,
		MoneyMakingRepository repository,
		DataValidationService validationService)
	{
		this.okHttpClient = okHttpClient;
		this.gson = gson;
		this.repository = repository;
		this.validationService = validationService;
	}

	public void initializeFromBundled()
	{
		CatalogManifest m = repository.getManifest();
		if (m != null)
		{
			currentState = WikiSyncState.builder()
				.status(WikiSyncStatus.USING_BUNDLED_DATABASE)
				.localCatalogVersion(m.getCatalogVersion())
				.localWikiRevision(m.getPrimaryWikiRevisionId())
				.lastSuccessfulSyncIso(m.getGeneratedAtUtc())
				.totalMethods(m.getTotalMethods())
				.newMethods(m.getNewMethodsCount())
				.updatedMethods(m.getUpdatedMethodsCount())
				.removedMethods(m.getRemovedMethodsCount())
				.detailMessage("Offline-first bundled catalog verified (SHA-256 OK).")
				.build();
		}
	}

	public WikiSyncState getState()
	{
		return currentState;
	}

	/**
	 * Checks the read-only remote catalog manifest if the user opted in via settings.
	 * Never runs on the client thread.
	 */
	public void checkForUpdatesAsync(boolean remoteChecksEnabled, Consumer<WikiSyncState> onComplete)
	{
		if (!remoteChecksEnabled)
		{
			CatalogManifest m = repository.getManifest();
			currentState = currentState.toBuilder()
				.status(WikiSyncStatus.USING_BUNDLED_DATABASE)
				.localCatalogVersion(m != null ? m.getCatalogVersion() : "bundled")
				.detailMessage("Remote update checks are disabled (offline-first). Enable opt-in remote check in Settings or update via RuneLite Plugin Hub.")
				.build();
			if (onComplete != null)
			{
				onComplete.accept(currentState);
			}
			return;
		}

		if (!DomainGuard.isAllowedHttpsUrl(DEFAULT_MANIFEST_URL))
		{
			currentState = currentState.toBuilder()
				.status(WikiSyncStatus.UPDATE_FAILED)
				.detailMessage("Manifest URL rejected by HTTPS domain allowlist.")
				.build();
			if (onComplete != null)
			{
				onComplete.accept(currentState);
			}
			return;
		}

		String attemptTs = Instant.now().toString();
		currentState = currentState.toBuilder()
			.status(WikiSyncStatus.SYNCHRONIZING)
			.lastSyncAttemptIso(attemptTs)
			.detailMessage("Checking read-only catalog manifest...")
			.build();
		if (onComplete != null)
		{
			onComplete.accept(currentState);
		}

		OkHttpClient boundedClient = okHttpClient.newBuilder()
			.connectTimeout(10, TimeUnit.SECONDS)
			.readTimeout(10, TimeUnit.SECONDS)
			.callTimeout(15, TimeUnit.SECONDS)
			.build();

		Request request = new Request.Builder()
			.url(DEFAULT_MANIFEST_URL)
			.header("User-Agent", USER_AGENT)
			.header("Accept", "application/json")
			.get()
			.build();

		Call call = boundedClient.newCall(request);
		activeCall = call;
		call.enqueue(new Callback()
		{
			@Override
			public void onFailure(Call c, IOException e)
			{
				if (c.isCanceled())
				{
					return;
				}
				log.debug("Manifest check failed (offline fallback active): {}", e.getMessage());
				currentState = currentState.toBuilder()
					.status(WikiSyncStatus.OFFLINE)
					.detailMessage("Could not reach manifest endpoint. Continuing safely with bundled database.")
					.build();
				if (onComplete != null)
				{
					onComplete.accept(currentState);
				}
			}

			@Override
			public void onResponse(Call c, Response response)
			{
				try (Response res = response)
				{
					if (!res.isSuccessful())
					{
						currentState = currentState.toBuilder()
							.status(WikiSyncStatus.UPDATE_FAILED)
							.detailMessage("HTTP " + res.code() + " while checking catalog manifest; bundled catalog remains active.")
							.build();
					}
					else
					{
						ResponseBody body = res.body();
						if (body == null || body.contentLength() > MAX_MANIFEST_BYTES)
						{
							currentState = currentState.toBuilder()
								.status(WikiSyncStatus.UPDATE_FAILED)
								.detailMessage("Remote manifest missing or exceeded 256 KB safety cap.")
								.build();
						}
						else
						{
							String raw = body.string();
							if (raw.length() > MAX_MANIFEST_BYTES)
							{
								currentState = currentState.toBuilder()
									.status(WikiSyncStatus.UPDATE_FAILED)
									.detailMessage("Remote manifest exceeded 256 KB safety cap.")
									.build();
							}
							else
							{
								processRemoteManifestJson(raw);
							}
						}
					}
				}
				catch (IOException | JsonParseException ex)
				{
					log.debug("Manifest parsing error: {}", ex.getMessage());
					currentState = currentState.toBuilder()
						.status(WikiSyncStatus.UPDATE_FAILED)
						.detailMessage("Invalid remote manifest payload; bundled database preserved.")
						.build();
				}
				if (onComplete != null)
				{
					onComplete.accept(currentState);
				}
			}
		});
	}

	/**
	 * Parses and compares a remote declarative manifest JSON string without executing any content.
	 */
	public WikiSyncState processRemoteManifestJson(String json)
	{
		CatalogManifest remote = gson.fromJson(json, CatalogManifest.class);
		if (!validationService.isValidRemoteManifest(remote))
		{
			currentState = currentState.toBuilder()
				.status(WikiSyncStatus.UPDATE_FAILED)
				.detailMessage("Remote manifest failed schema validation; bundled database preserved.")
				.build();
			return currentState;
		}

		CatalogManifest local = repository.getManifest();
		long localRev = local != null ? local.getPrimaryWikiRevisionId() : 0L;
		String localVer = local != null ? local.getCatalogVersion() : "";
		boolean newer = remote.getPrimaryWikiRevisionId() > localRev
			|| (remote.getCatalogVersion() != null && !remote.getCatalogVersion().equals(localVer));

		currentState = currentState.toBuilder()
			.status(newer ? WikiSyncStatus.UPDATE_AVAILABLE : WikiSyncStatus.UP_TO_DATE)
			.remoteCatalogVersion(remote.getCatalogVersion())
			.remoteWikiRevision(remote.getPrimaryWikiRevisionId())
			.lastSuccessfulSyncIso(Instant.now().toString())
			.totalMethods(remote.getTotalMethods())
			.newMethods(remote.getNewMethodsCount())
			.updatedMethods(remote.getUpdatedMethodsCount())
			.removedMethods(remote.getRemovedMethodsCount())
			.detailMessage(newer
				? "New verified catalog v" + remote.getCatalogVersion() + " (Wiki rev " + remote.getPrimaryWikiRevisionId() + ") available via official RuneLite Plugin Hub update."
				: "Bundled catalog v" + localVer + " matches latest verified Wiki revision (" + localRev + ").")
			.build();
		return currentState;
	}

	public void cancelActiveCheck()
	{
		Call call = activeCall;
		if (call != null)
		{
			call.cancel();
			activeCall = null;
		}
	}
}
