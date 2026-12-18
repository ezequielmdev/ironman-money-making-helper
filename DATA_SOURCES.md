# Data Sources & Schema Documentation

## 1. Official Primary Sources

All game data bundled in `src/main/resources/catalog/` is derived from publicly accessible, community-maintained Old School RuneScape Wiki endpoints:

1. **OSRS Wiki MediaWiki API:** `https://oldschool.runescape.wiki/api.php`
   - Used by `tools/wiki-sync/wiki_sync.py` in GitHub Actions to track Page IDs, Revision IDs, timestamps, and wikitext tables/templates.
   - License: **CC BY-SA 4.0** (Old School RuneScape Wiki contributors).
2. **OSRS Wiki Prices Mapping API:** `https://prices.runescape.wiki/api/v1/osrs/mapping`
   - Used strictly to verify official OSRS `itemId`, `name`, `value`, `highalch`, `lowalch`, and `members` flags.

## 2. Catalog Files (`src/main/resources/catalog/`)

| File | Purpose | Schema |
|---|---|---|
| `methods.json` | 48 verified 2026 Ironman money making methods (Early through Endgame, Revenants, Wilderness, Sailing, Passive, One-Time) | `schemas/methods.schema.json` |
| `items.json` | 91 verified OSRS items with exact IDs, store values, High/Low Alchemy values, and processing recipes | `schemas/items.schema.json` |
| `shops.json` | 9 Ironman-relevant NPC shops with exact buy multipliers, overstock deltas, and fixed prices | `schemas/shops.schema.json` |
| `requirements.json` | Structured skill, quest, diary, capital, and account-mode prerequisite index | — |
| `drop-tables.json` | Verified Revenant mediocre drop weights (198 total) & Wilderness Agility lap brackets | — |
| `revenants.json` | All 11 documented Revenants + 6 Ancient Artefacts (500k–16M GP) | `schemas/revenants.schema.json` |
| `sailing.json` | All 8 Shipwreck Salvaging tiers (Lv 15–87) + Port Roberts, Charred Island, Deep Sea Trawling, Grimstone Island | — |
| `wilderness.json` | 10 Wilderness methods with entry fees, singles-plus/multi tags, HCIM warnings, and safe alternatives | — |
| `sources.json` | 14 monitored OSRS Wiki pages with live Page IDs and Revision IDs | — |
| `protected-items.json` | 30 Ironman Resource Protection rules with default reserves and severity warnings | — |
| `manifest.json` | Catalog version (`2026.12.17`), schema version (`1.0.0`), totals, and SHA-256 checksums for all 10 data files | `schemas/manifest.schema.json` |

## 3. Secondary Reference Policy

External community blogs (e.g., 2026 Ironman guides) and Reddit discussions (`r/ironscape`, `r/2007scape`) are used exclusively for **method discovery**. Every requirement, item ID, High Alchemy value, shop multiplier, and GP rate is cross-checked against the OSRS Wiki before inclusion. Commercial services, boosting, or RWT links are strictly prohibited.
