# Wiki Auto Synchronization Architecture (`WIKI_SYNC.md`)

## 1. Three-Layer Design

### Layer 1 — Wiki Data Collector (`tools/wiki-sync/wiki_sync.py`)
- Executes automatically on GitHub Actions every 6 hours (`.github/workflows/wiki-sync.yml`) and daily via `.github/workflows/source-monitor.yml`.
- Queries `https://oldschool.runescape.wiki/api.php` using a descriptive `User-Agent` header and respects MediaWiki rate limits by batching page title requests.
- Compares live `revid` and `timestamp` against `src/main/resources/catalog/sources.json`.
- Optionally syncs official `highalch`, `lowalch`, and `value` updates from `https://prices.runescape.wiki/api/v1/osrs/mapping`.
- Never executes wikitext, Lua templates, or remote expressions — treats all API responses as untrusted declarative text.

### Layer 2 — Data Validation Pipeline (`tools/wiki-sync/validate_catalog.py` + `DataValidationService`)
- Verifies all 11 files exist and parse cleanly as JSON.
- Checks unique IDs, allowlisted Wiki URLs, GP/hr bounds (`min <= typical <= max`), non-negative costs, anti-inflation rules for `ONE_TIME` / `PASSIVE` methods, completeness of all 11 Revenants / 6 Ancient Artefacts / 8 Shipwreck tiers, and exact SHA-256 checksums in `manifest.json`.
- Runs the full JUnit test suite (`./gradlew test`) before opening a Pull Request.
- Core formula/table pages (`Ironman money making guide`, `Template:Revenants/Drops`, `Shipwreck salvaging`, `Wilderness Agility Course`) automatically flag `Requires Human Review: YES` on the generated PR.

### Layer 3 — Plugin Data Repository (`MoneyMakingRepository` + `WikiSyncService`)
- All 11 validated JSON files are bundled directly inside the plugin JAR so the plugin works **100% offline**.
- Inside RuneLite, the **Wiki Update Center** defaults to `USING_BUNDLED_DATABASE` with zero outgoing HTTP traffic.
- If the user explicitly opts in via **Settings → Enable Remote Catalog Version Check** (carrying RuneLite's mandatory third-party IP notice), clicking **Check for updates** performs a bounded, read-only HTTPS GET via injected `OkHttpClient` (off client thread, 256 KB cap, 10s timeout, strict `DomainGuard` allowlist) against `manifest.json` to notify whether a newer verified catalog version is available through the RuneLite Plugin Hub.
- Corrupted, unreachable, or schema-incompatible remote responses never overwrite bundled data.
