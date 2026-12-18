# Research Report — Ironman Money Making Helper (2026)

**Consultation Date:** 2026-12-17  
**Project:** Ironman Money Making Helper (RuneLite Plugin)  
**Author:** CK8  

---

## 1. Sources Consulted & Verification Metadata

All primary game mechanics, drop rates, shop multipliers, High Alchemy values, and skill/quest requirements were queried directly from the official **Old School RuneScape Wiki MediaWiki API** (`https://oldschool.runescape.wiki/api.php`) and **OSRS Wiki Prices Mapping API** (`https://prices.runescape.wiki/api/v1/osrs/mapping`) on **2026-12-17**.

### 1.1 Primary OSRS Wiki Pages Verified (Live Revision IDs)

| Page Title | Page ID | Revision ID | Revision Timestamp (UTC) | Scope Verified |
|---|---:|---:|---|---|
| `Ironman money making guide` | 240412 | 15427804 | 2026-12-07T08:31:06Z | Recommended, Low-req, and High-req Ironman GP tables |
| `Money making guide` | 12172 | 15318256 | 2026-08-24T20:24:44Z | General catalog & comparison against GE-centric valuations |
| `Ironman guide` | 46367 | 15382330 | 2026-10-26T02:17:05Z | Ironman progression context & resource priorities |
| `Ironman Mode` | 41881 | 15430731 | 2026-12-10T19:41:05Z | Account types (IM, HCIM, UIM, GIM, HCGIM) & shop/trade rules |
| `High Level Alchemy` | 11385 | 15411848 | 2026-11-22T08:46:31Z | 60% item value formula, 5-tick (3.0s) cast time, rune-saving staves |
| `Coins` | 9854 | 15433821 | 2026-12-14T11:33:53Z | Direct coin generation mechanics |
| `Shop` | 16123 | 15329432 | 2026-09-03T13:21:30Z | Buy multipliers, overstock delta decay, Ironman shop separation |
| `Ali's Discount Wares.` | — | 15355193 | 2026-09-xx | Fixed 50% buy multiplier (delta=0) for runes after Rogue Trader |
| `Martin Thwait's Lost and Found.` | — | 15318685 | 2026-08-xx | 60% initial buy multiplier (HA price), delta=20 (2%/item), 50 Agi+Thiev or 99 Thiev |
| `Moonrise Wines` | — | 15265547 | 2026-07-xx | Fixed 700 GP purchase of Eclipse Red wines in Aldarin |
| `Revenants` | 82822 | 15428603 | 2026-12-08T00:19:14Z | All 11 Revenants + Revenant Maledictus, skulled & Slayer task boosts |
| `Template:Revenants/Drops` | — | 15434812 | 2026-12-xx | Exact parametric Jagex drop formulas (`A`, `B`, rare/mediocre/coins/blighted tables) |
| `Revenants/Strategies` | 107082 | 15410929 | 2026-11-21T12:40:00Z | Ironman setups, Salve amulet (e)/(ei), Amulet of avarice, escapes |
| `Revenant Caves` | 106797 | 15397220 | 2026-11-09T03:22:33Z | 100k GP entry fee, singles-plus, 2-tick teleport delay (removed w/ Hard Wildy Diary), 25 Mar 2026 Ironman MvP update |
| `Ancient artefacts` | 112066 | 15419202 | 2026-11-29T19:08:53Z | Exact Emblem Trader GP values (500k–16M), BH-world restriction, always lost on death, Jul 2025 chisel-to-ether (1 ether / 500 GP) |
| `Emblem Trader` | 41582 | 15313266 | 2026-08-20T07:41:38Z | Revenant Caves BH-world exchange requirement |
| `Bracelet of ethereum` | 106775 | 15411950 | 2026-11-22T10:07:42Z | 75% damage reduction, 1 ether per attack absorbed, always lost on death |
| `Revenant ether` | 106791 | 15188549 | 2026-04-22T04:22:33Z | Guaranteed drop formula & ether economy |
| `Wilderness` | 12459 | 15414681 | 2026-11-25T03:32:03Z | Wilderness death & PvP rules |
| `Wilderness Agility Course` | 9428 | 15351989 | 2026-09-20T04:50:39Z | 52 Agility, 150k entry fee, open looting bag requirement, lap streak brackets (1–15, 16–30, 31–60, 61+), Jul 2026 BH fee change & Jun 2026 untradeable ticket retention |
| `Sailing` | 381841 | 15424929 | 2026-12-06T02:59:19Z | Sailing skill release & progression |
| `Ironman Guide/Sailing` | 632340 | 15383486 | 2026-10-27T02:22:24Z | Ironman Sailing unlocks, shipbuilding, Port Roberts, Charred Island Runite, Grimstone Island |
| `Shipwreck salvaging` | 613353 | 15428985 | 2026-12-08T08:00:29Z | All 8 shipwreck tiers (Lv 15–87), 4-tick player / 5-tick crewmate mechanics, Sep 2026 clue box update |
| All 11 individual Revenant pages | 106734–106812 | 15200030–15329309 | 2026-04 to 2026-09 | Individual combat level, HP, NPC IDs (7881, 7931–7940), coordinates |
| OSRS Wiki Mapping API | — | Live | 2026-12-17 | 4,682 official items with verified `id`, `value`, `highalch`, `lowalch` |

### 1.2 Secondary & Technical References Consulted

- **Reference Article (Secondary Discovery Only):** `mypvm.com/blog/osrs-best-ironman-money-making-2026` — used solely to cross-check commonly recommended 2026 methods (High Alch pipeline, Miscellania, Herb/Birdhouse runs, Master Farmers, Elves/Vyres, Gargoyles, Barrows/Moons of Peril, Corrupted Gauntlet, Alchemical Hydra, CoX/ToA). Zero commercial links, boosting services, or unverified GP rates were imported.
- **RuneLite Reference Repositories:**
  - `github.com/runelite/example-plugin` (`build.gradle`, `AGENTS.md`, `runelite-plugin.properties`) — official Java 11 target, OkHttp/Gson injection, `Filepath` API requirement, `gameval` constants, and complete list of forbidden features.
  - `github.com/runelite/runelite/wiki/Plugin-Hub-Review` & `Rejected-or-Rolled-Back-Features`.
  - `github.com/ezequielmdev/ironman-helper` (BSD 2-Clause, CK8) — reference for dark-mode + gold visual identity, `FixedWidthPanel` + `DynamicGridLayout` 225px sidebar layout, `Filepath` local per-character persistence, `BankService` freshness model, and the exact 7 supported languages (`EN`, `ES`, `PT_BR`, `DE`, `FR`, `NL`, `JA`).

---

## 2. Discovered & Validated 2026 Ironman Money Making Methods

### 2.1 Early Game & One-Time
1. **Gathering Eclipse Red Wines (Varlamore)** — *Children of the Sun* (no skill reqs). Pick up Eclipse red (ID `29415`) at Hunter Guild, sell noted to Antonius at Moonrise Wines (Aldarin) for fixed 700 GP each. **160k–225k GP/hr** (Wiki rev 15427804). Superior to Stronghold for fresh accounts.
2. **Collecting Ruby Rings (Varrock West Bank Vault)** — First step of Crack the Clue III / Robes of Ruin. Sell to Grum (~250k GP/hr) or High Alch at 55 Magic (~310k–400k GP/hr net of nature runes).
3. **Stronghold of Security (One-Time)** — **10,000 raw GP** one-time reward (strictly classified as `ONE_TIME`, never repeatable GP/hr).
4. **Agility Pyramid** — 30 Agility (50–70+ recommended). 10,000 GP per Pyramid Top turned in to Simon Templeton (**100k–200k GP/hr** raw GP, UIM-friendly).
5. **Wealthy Citizens (Civitas illa Fortis, Varlamore)** — 50 Thieving, low intensity / semi-AFK. **100k GP/hr** base, **200k+ GP/hr** with Rogue equipment.
6. **H.A.M. Store Rooms** — 20 Thieving + partial *Death to the Dorgeshuun*. Jewellery for early alching/shop selling (~67k GP/hr).
7. **Giants' Foundry (Iron + Steel Alloys)** — *Sleeping Giants*, 15–30+ Smithing. Shop-bought platelegs/warhammers yield ~92k+ GP/hr profit + strong Smithing XP (UIM-viable).
8. **Cutting Gems at Gem Shops** — 20–27+ Crafting, ~90k GP/hr (limited by world stock).
9. **LMS Rune Arrows (High Alch)** — 55 Magic (+ 44 Runecraft recommended for self-made nature runes). 300 Rune arrows per 3 LMS points; HA = 240 GP each (~144k GP/hr).
10. **Growing Kittens for Death Runes (Passive/Resource Saving)** — *Gertrude's Cat* + Easy Ardougne Diary. 200 Death runes every ~3 hrs (~12k GP/hr equivalent resource savings, clearly labeled as resource value rather than raw spendable coins unless sold to Ali Morrisane).

### 2.2 Mid Game
11. **Wilderness Agility Course** — 52 Agility, **150,000 GP entry fee**, open Looting Bag required. Up to **2,000,000 GP/hr** in noted alchables + blighted supplies at 61+ lap streak; break-even ~20 laps. High Wilderness risk (Singles-plus, lv 50–56 Wildy).
12. **Zombie Pirates (Wilderness)** — 37 Prayer (+ Medium Wilderness Diary; drops reduced 70% without diary). **100k GP/hr** (no diary) to **650k GP/hr** (with Medium Diary) in alchables + blighted supplies + runes.
13. **Blackjacking (Menaphite Thugs)** — 45+ Thieving, *The Feud*, Rogue equipment. **127k GP/hr** (50 Thieving) to **220k GP/hr** (99 Thieving) raw GP.
14. **Ardougne Knights** — 55 Thieving (95+ + Medium Ardougne Diary + Rogue equipment recommended). **270k–280k GP/hr** raw GP.
15. **Elemental Battlestaves (Shop-bought & Monster Drops)** — *Desert Treasure I* + *Lunar Diplomacy* (or Zaff's daily Varrock Diary staves). **928k GP/hr** (shop-bought + air orbs) to **2,057k GP/hr** (PvM-dropped battlestaves), HA = 9,300 GP per elemental battlestaff.
16. **Green Dragons (Wilderness)** — Basic melee + Thralls. **265k–496k GP/hr** (crafting & alching green d'hide bodies + dragon bones for Prayer).
17. **Hallowed Sepulchre (Floors 3, 4, 5)** — *Sins of the Father*, 72 / 77 / 87+ Agility. **94k / 181k / 990k GP/hr** in alchables, runes, and prayer supplies.
18. **ZMI / Ourania Altar Runecrafting** — *Lunar Diplomacy*, 71 Magic, Colossal pouch, Raiments of the Eye. **510k–1,470k GP/hr** when selling surplus runes to Ali Morrisane.
19. **Zeah Blood Runecrafting** — 77 Runecraft, 73 Agility. Sell Blood runes to Ali Morrisane at fixed 200 GP each (**330k–460k GP/hr**).
20. **Gargoyles (75 Slayer)** — Relaxed mid-game Slayer staple dropping steady coins, rune/adamant alchables, and gold/mithril bars (~400k–600k net GP/hr).
21. **Guardians of the Rift** — *Temple of the Eye*, 27+ Runecraft. Generates catalytic/elemental runes (resource savings + surplus rune sales to Ali Morrisane).
22. **Three-Tick Gem Mining (Shilo Village)** — *Shilo Village*, Medium Karamja Diary, charged Amulet of glory. **165k GP/hr** + banked Crafting XP.
23. **Moons of Peril / Barrows (Mid-Game PvM)** — Supplies, runes, and gear progression (explicitly separating spendable coin value from non-monetary gear upgrades).

### 2.3 Sailing (2025–2026 Content)
24. **Shipwreck Salvaging — Early (Small / Fisherman's / Barracuda, Lv 15–35 Sailing)** — Primarily AFK Sailing XP, sawmill coupons (resource savings), Sailors' amulet unlock, clue scrolls. Low direct GP.
25. **Shipwreck Salvaging — Large & Pirate Shipwrecks (Lv 53–64 Sailing, 55 Magic)** — Wiki confirms profitable High Alchemy starts at **53 Sailing** (alching salvage loot on-boat with a Salvaging station built at 42 Sailing / 34 Construction).
26. **Shipwreck Salvaging — Mercenary, Fremennik & Merchant Shipwrecks (Lv 73 / 80 / 87 Sailing)** — Wiki confirms **double alch profit at 73 Sailing**, scaling through Fremennik (80) and Merchant/Opulent salvage (87), where Facility bottles (empty, HA **34,615 GP**) and Ironwood repair kits (HA **2,400 GP**) plus gems and alchables generate **~200k–350k+ net Ironman GP/hr** AFK alongside high Sailing XP and dragon ship parts.
27. **Port Roberts Stall Thieving (50 Sailing, 20–87 Thieving)** — Gems, ores, and cannonballs convertible into alchables/resources.
28. **Charred Island Runite Mining (62 Sailing, 85 Mining)** — 4 Runite rock spots (~150 Runite ore/hr), enabling high-yield Runite bar → Rune shortsword → High Alch processing (**~1.1M–1.5M+ sustainable GP/hr** when combined with Blast Furnace & High Alch).
29. **Grimstone Island Frost Dragons (87 Sailing)** — High-tier combat drops, Prayer XP, and double-speed cannonball smelting.
30. **Deep Sea Trawling (65–78 Sailing, 83–91 Fishing)** — Halibut & Marlin; classified primarily as **high-value food/resource savings** for Ironmen (NOT 1.5M spendable GP/hr as GE-centric main-account guides claim!).

### 2.4 Revenants & Wilderness PvM
31. **Revenants (All 11 Types: Imp Lv 7 through Dragon Lv 135)** — 100k GP cave entry fee, Singles-plus Wilderness (Lv 17–40). **25 March 2026 update:** other players attacking a Revenant no longer invalidate Ironman loot eligibility (MvP receives drop). Exact Jagex drop table modeled mathematically across unskulled/skulled & off-task/on-task, separating:
    - Guaranteed Revenant ether + common High Alch & coin drops;
    - Ancient artefacts (500k–16M at Emblem Trader on Bounty Hunter worlds, or 60% High Alch, or 1 ether / 500 GP via chisel);
    - Wilderness weapons (5x rate on Krystilia Revenants task).
32. **Wilderness Singles Bosses (Calvar'ion, Spindel, Artio) & Multi Variants (Vet'ion, Venenatis, Callisto)** — Strong alchables, raw GP drops, dragon pickaxe/voidwaker upgrades, and skilling supplies, paired with explicit Wilderness risk analysis.
33. **Wilderness Slayer (Krystilia)** — Larran's keys, Slayer's enchantment, and 5x Revenant weapon task synergy.

### 2.5 Late Game & Endgame
34. **Corrupted Gauntlet** — *Song of the Elves*. Zero supply cost; **~900k+ GP/hr** in raw coins, rune/dragon alchables, battlestaves, and gems alongside Bowfa/armour progression.
35. **Vorkath** — *Dragon Slayer II*. **~1.5M GP/hr** in dragonhide/rune/dragon alchables + Prayer/Cooking/Crafting supplies.
36. **Alchemical Hydra** — 95 Slayer (Konar task). One of the highest raw GP + alchable PvM methods for Ironmen (**1.5M–2.5M+ GP/hr** in coins, mystic battlestaves, rune/dragon alchables).
37. **Rune Dragons** — *Dragon Slayer II*. Low-effort **~1.0M+ GP/hr** in alchables and runite bars.
38. **Zulrah / Phantom Muspah / Dagannoth Kings / Nex / Raids (CoX & ToA)** — Evaluated strictly on **real spendable Ironman GP** (coins + alchables + sellable surplus runes), with GE value clearly separated as non-spendable reference.
39. **Double Nature Runes (Achievement Diary Cape)** — 91+ Runecraft, Achievement Diary Cape, Colossal pouch, Raiments of the Eye. Up to **2,376,000 GP/hr** (excluding shop-selling time at Ali Morrisane).
40. **Blast Mining + Runite Smithing / Amethyst Javelin Tips / Banked Adamantite & Runite Processing** — Distinguishing **immediate processing GP/hr** (e.g., 3.15M/hr banked adamantite, 15.77M/hr banked runite) from **sustainable end-to-end GP/hr** (225k/hr mining+smithing adamantite, 875k/hr mining+smithing runite).

### 2.6 Daily & Passive
41. **Zaff's Daily Battlestaves (Varrock Diary Easy–Elite)** — 15 / 30 / 60 / 120 battlestaves/day at 7,000 GP each → crafted into elemental battlestaves (HA 9,300 GP) for ~2,100 GP net profit per staff (shown per day/execution, NEVER inflated into misleading GP/hr).
42. **Managing Miscellania** — *Throne of Miscellania* / *Royal Trouble*. 75,000 GP/day upkeep; generates logs, herbs, coal, and flax (primarily resource savings + fletching/smithing inputs, NOT direct raw GP).

---

## 3. Existing RuneLite Plugin Hub Competitors & Gaps

| Competitor / Existing Plugin | What It Does | Key Gaps Addressed by Ironman Money Making Helper |
|---|---|---|
| **Loot Tracker (Core RuneLite)** | Records drops per kill using GE/HA values | Does not recommend methods, evaluate account requirements, separate Ironman spendable GP from GE value, or analyze bank conversion routes. |
| **Bank Value / Bank Memory** | Tracks total bank value (GE/HA) | Does not protect quest/skilling resources with reserve thresholds, compare Processing vs. High Alch vs. NPC Shop routes, or detect rune-saving staves. |
| **WikiSync / OSRS Wiki Plugin** | Opens Wiki pages & syncs unlocks | Passive browser lookup; still forces players to manually compare guides and calculate real Ironman net GP. |
| **Flipping Utilities / GE Plugins** | Main-account Grand Exchange trading | Completely unusable for Ironman accounts. |
| **Ironman Helper (CK8)** | Step-by-step progression guide | Focuses on overall account route rather than dedicated dynamic Ironman GP generation, Revenants/Wilderness/Sailing profit math, or live GP session benchmarking. |

---

## 4. Conflicting Information Identified & Resolution Criteria

1. **Main-Account GE GP/hr vs. Ironman Real GP/hr:** Many 2026 articles (e.g. Deep Sea Trawling for Marlin at "1.57M GP/hr", or Revenants GE loot averages) quote Grand Exchange sell prices. For Ironmen, fish and untradeable/kept supplies produce **0 spendable GP** unless alched or sold to NPC shops. **Resolution:** The plugin enforces a strict **Real Ironman Profit Engine** (`Net GP = Raw Coins + High Alch + NPC Shop + Artefact Conversion - Effective Costs`). GE value is strictly opt-in and labeled `GE reference value — not spendable Ironman GP`.
2. **Immediate vs. Sustainable Processing Rates:** Wiki lists processing banked Runite ore at `15,774,000 GP/hr` vs. `875,000 GP/hr` when mining the ore yourself. **Resolution:** Every method explicitly stores and surfaces both `immediateGpPerHour` and `sustainableGpPerHour`, plus a `sustainability` rating.
3. **Daily Activities Inflated to GP/hr:** Some guides divide daily battlestaff profit by 2 minutes to advertise "10M GP/hr". **Resolution:** Daily/passive methods display `gpPerExecution` and `gpPerDay` alongside active time and cooldown frequency, never falsely extrapolating to continuous hourly rates.
4. **Revenants Skulled vs. Unskulled & Ancient Artefacts Risk:** Skulled kills boost most artefacts and Wilderness weapons by ~45% (`22` denominator vs. `40`), *decrease* Ancient emblem rate (`1/22A` vs `6/40A`), and *remove* Dragon med helm entirely. Furthermore, artefacts can only be exchanged for full GP on **Bounty Hunter worlds** inside Revenant Caves and are **always lost on death**. **Resolution:** The Revenants engine models exact Jagex formulas and clearly separates guaranteed/common GP from rare artefact/weapon EV and high-variance risk.

---

## 5. Technical & RuneLite Compliance Limitations

1. **Plugin Hub Compliance (`AGENTS.md` & Jagex Guidelines):**
   - **No gameplay automation** (no auto-alch, auto-hop, input injection, menu entry modification to send server actions).
   - **No PvP / PKer detection** (no attackable player counts, level-range player indicators, scouting, or escape automation). Wilderness risk analysis is strictly offline/informative using user-configured replacement cost and loss frequency scenarios.
   - **No reflection, no `ProcessBuilder`, no dynamic code loading, no Java serialization.**
   - **Java 11 bytecode target** (`options.release.set(11)`).
   - **File I/O via `net.runelite.client.util.Filepath`** and `Plugin.getPluginDirectory()`.
   - **HTTP via injected `OkHttpClient` (off client thread)** and **JSON via injected `Gson`**.
   - **Remote data fetching:** Any third-party HTTP feature (such as optional remote catalog manifest check) MUST be **disabled by default (opt-in)** with RuneLite's mandatory IP-address privacy warning in `@ConfigItem(warning = ...)`. Therefore, the plugin ships **100% offline-first** with the full validated catalog bundled inside the JAR, and GitHub Actions handles automated 6-hourly Wiki synchronization and PR creation.
2. **Account State Visibility Limits:**
   - Bank contents are only readable when the player legitimately opens the bank (`InventoryID.BANK`). Snapshots are persisted locally with timestamps and clearly marked stale/unscanned when unavailable.
   - Group Ironman shared storage is never assumed accessible.
   - Ultimate Ironman evaluation uses inventory, equipment, and optional user-declared storage items.
   - Quest/Diary/Slayer task states use only legitimate RuneLite `Client` APIs (`Quest.getState(client)`, `Varbits`, `Skill`, `ItemContainer`); unknown requirements evaluate to `UNKNOWN_REQUIREMENTS` and are NEVER assumed satisfied.
3. **Sailing Skill API Compatibility:**
   - Verified whether `Skill.SAILING` exists in the resolved `net.runelite:client:latest.release` at compile time, with safe lookup so the plugin never breaks across client versions.

---

## 6. Validation Criteria

Every entry in the JSON catalog must pass automated schema & integrity validation before release:
1. Unique non-empty `id`, valid category, non-empty primary source URL + `wikiRevisionId` + ISO-8601 `lastUpdated`.
2. Valid positive OSRS `itemId` matching official mapping for all referenced items/drops/alchables.
3. Single conversion route per item in profit formulas (no double-counting HA + Shop, or Drop + Conversion).
4. `minGpPerHour <= typicalGpPerHour <= maxGpPerHour` and non-negative costs.
5. `ONE_TIME` methods cannot advertise continuous repeatable `typicalGpPerHour` as repeatable income; `DAILY`/`PASSIVE` methods must declare frequency and cooldown.
6. Strict declarative JSON only — zero executable scripts, expressions, or remote code.
