# Architecture — Ironman Money Making Helper

## 1. High-Level Overview

**Ironman Money Making Helper** is a modular, offline-first, declarative-data RuneLite plugin targeting **Java 11** and the official **RuneLite Plugin Hub** architecture.

```mermaid
flowchart TD
    subgraph Layer1["Layer 1: Wiki Data Collector (GitHub Actions / Offline CLI)"]
        MW["OSRS Wiki MediaWiki API"]
        MAP["OSRS Wiki Item Mapping API"]
        SYNC["tools/wiki-sync Python Collector"]
        MW --> SYNC
        MAP --> SYNC
    end

    subgraph Layer2["Layer 2: Data Validation Pipeline (CI + Java Validator)"]
        VAL["Schema & Integrity Validator"]
        TESTS["JUnit Automated Test Suite"]
        PR["Automated PR / Change Report"]
        SYNC --> VAL
        VAL --> TESTS
        TESTS --> PR
    end

    subgraph Layer3["Layer 3: Plugin Data Repository (Bundled JAR + Optional Opt-In Check)"]
        CAT["Bundled JSON Catalogs (11 files)"]
        MANIFEST["manifest.json + SHA-256 checksums"]
        PR --> CAT
        CAT --> MANIFEST
    end

    subgraph Runtime["RuneLite Client Runtime (100% Local Analysis)"]
        ACC["Account Intelligence Engine"]
        REQ["Requirement Evaluator"]
        PROFIT["Real Ironman Profit Engine"]
        REC["Smart Money Finder (Recommendation Engine)"]
        SPEC["Specialized Modules: Revenants | Wilderness | Sailing | Bank-to-GP | Alchemy | Shops | Protection | Goals | Tracker | Guides"]
        UI["Swing Sidebar Panel (Dark/Gold, 7 Languages)"]
        PERSIST["Local Filepath Persistence (Per-Account Snapshots, Reserves, Sessions, Goals)"]

        MANIFEST --> PROFIT
        ACC --> REQ
        REQ --> REC
        PROFIT --> REC
        SPEC --> UI
        REC --> UI
        PERSIST --> ACC
        PERSIST --> SPEC
    end
```

---

## 2. Package & Module Organization (`com.ck8.ironmanmoneymaking`)

| Package | Responsibility |
|---|---|
| `plugin` | `IronmanMoneyMakingPlugin` — RuneLite lifecycle, event subscriptions (`GameTick`, `ItemContainerChanged`, `StatChanged`, `GameStateChanged`, `ChatMessage`, `ConfigChanged`, `RuneScapeProfileChanged`), debounced evaluation, thread isolation. |
| `config` | `IronmanMoneyMakingConfig` — RuneLite `@ConfigGroup("ironman-money-making-helper")` settings, opt-in remote check toggle (disabled by default with mandatory RuneLite IP warning), Wilderness/HCIM safety toggles, ranking weights, language selector. |
| `account` | `AccountMode`, `AccountSnapshot`, `AccountSnapshotService`, `BankSnapshot` — Legitimate RuneLite API detection (skills incl. Sailing, combat/total level, quests, diaries, inventory, equipment, observed bank with timestamp, cash stack, spellbook, Slayer task). |
| `data` | Declarative domain models (`MoneyMakingMethod`, `CatalogItem`, `NpcShop`, `DropEntry`, `RevenantProfile`, `AncientArtefact`, `SailingMethodInfo`, `WildernessMethodInfo`, `ProtectedItemRule`, `SourceRecord`, `CatalogManifest`) & `MoneyMakingRepository` (bundled JAR loading + safe fallback). |
| `validation` | `DataValidationService`, `ValidationResult` — Structural, numeric, ID, route-exclusivity, and integrity validation for catalogs and remote payloads. |
| `sync` | `WikiSyncService`, `WikiSyncState`, `WikiSyncStatus` — Offline-first Update Center status tracking, opt-in HTTPS manifest check via injected `OkHttpClient` with domain allowlist, timeouts, size cap, backoff, and SHA-256 verification. |
| `requirements` | `RequirementStatus`, `RequirementEvaluation`, `RequirementEvaluator` — Evaluates `AVAILABLE`, `ALMOST_UNLOCKED`, `LOCKED`, `MISSING_SUPPLIES`, `MISSING_CAPITAL`, `MISSING_EQUIPMENT`, `UNKNOWN_REQUIREMENTS`, `NOT_RECOMMENDED_FOR_ACCOUNT_MODE`. |
| `profit` | `ConversionRoute`, `ProfitBreakdown`, `IronmanProfitCalculator` — Enforces `Net GP = Raw + HighAlch + NpcShop + Artefact - EffectiveCosts`, single conversion route per item, immediate vs. sustainable vs. passive separation, optional opt-in GE reference. |
| `recommendation` | `SortMode`, `RankingWeights`, `MethodRecommendation`, `RecommendationEngine` — Documented weighted scoring algorithm with human-readable explanation of why each method was selected. |
| `revenants` | `RevenantCalculationInput`, `RevenantCalculationResult`, `RevenantProfitCalculator`, `RevenantDropRepository` — Exact Jagex/Wiki parametric drop table (`A`, `B`, unskulled/skulled, off-task/on-task), Ancient Artefacts tracker, common vs. rare EV separation. |
| `wilderness` | `WildernessRiskScenario`, `WildernessRiskAssessment`, `WildernessRiskCalculator` — Purely informative loss/replacement cost modeling, HCIM death warnings, Wilderness vs. Safe comparison. |
| `sailing` | `SailingMoneyMakingService`, `SailingUpgradeCheck` — Shipwreck salvaging (Lv 15–87), boat facility requirements, crewmate modifiers, Charred Island / Grimstone Island / Port Roberts, separating spendable GP from Sailing supplies. |
| `alchemy` | `AlchemyItemAnalysis`, `AlchemyCalculator` — Rune cost calculation with equipped/banked fire-staff & Bryophyta's staff detection, High Alch vs. NPC shop comparison, cast-time estimation (5 ticks / 1,200 casts/hr). |
| `shops` | `ShopSaleSimulation`, `ShopPriceCalculator` — Exact OSRS shop buy multiplier & overstock delta decay simulation, fixed-price shop handling (Ali Morrisane, Moonrise Wines), Ironman shop rules, manual initial-stock input. |
| `protection` | `ProtectionReason`, `ProtectedAssetEvaluation`, `ResourceProtectionService` — Protects quest/diary/clue/skilling/Sailing/PvM items with configurable minimum reserves (`availableSurplus = max(0, owned - reserve)`). |
| `bank` | `BankItemValuation`, `BankValuationSummary`, `BankValuationService` — Analyzes bank snapshot across Direct HA, NPC Shop, Process-then-Convert, and Reserve routes without ever double-counting or presenting potential GP as liquid cash. |
| `goals` | `GpGoal`, `GoalPlanResult`, `GoalPlannerService` — Financial goal planner calculating missing GP, estimated hours, required capital, and best available methods/combinations. |
| `tracker` | `SessionRecord`, `SessionState`, `SessionTrackerService`, `PersonalBenchmark`, `PersonalBenchmarkService` — Live manual session tracking with bank-transfer exclusion (no fake profits on withdrawals or fake losses on deposits), single-route drop/conversion accounting, and Wiki vs. Personal rate benchmarking. |
| `guides` | `GuideChecklistState`, `GuideService` — Interactive per-method preparation & manual execution checklists with legitimate auto-detection of completed prerequisites. |
| `localization` | `PluginLanguage`, `LocalizationService` — 7 languages (`EN`, `ES`, `PT_BR`, `DE`, `FR`, `NL`, `JA`) loaded from UTF-8 `.properties` `ResourceBundle`s with automatic English fallback and non-Latin font support for Japanese. |
| `persistence` | `LocalStorageService` — Per-character local JSON persistence strictly via RuneLite `Filepath` (zero credentials, zero cloud telemetry). |
| `ui` | `FixedWidthPanel`, `Theme`, `MoneyMakingPanel`, plus modular tab views (Dashboard, Methods w/ Revenants/Wilderness/Sailing/All categories, Bank to GP, Smart Alchemy, NPC Shops, Goals, Live Tracker, Unlocks, Settings & Wiki Update Center). |
| `util` | `GpFormatter`, `DomainGuard`, `HashUtil` — Compact GP formatting (`1.5M`, `250k`), HTTPS domain allowlisting, SHA-256 verification. |

---

## 3. Threading, Performance & Safety Guarantees

1. **Client Thread Isolation:** All `Client` reads happen exclusively on RuneLite's client thread (`@Subscribe` handlers or `clientThread.invokeLater()`).
2. **Off-Thread Networking:** All optional HTTPS requests use injected `OkHttpClient.newCall(...).enqueue(...)` — never blocking the client thread or Swing EDT.
3. **Swing EDT Safety:** All UI updates dispatch via `SwingUtilities.invokeLater(...)` with dirty-state debouncing so scrolling and interactions stay silky-smooth at 60+ FPS.
4. **Offline-First & Zero Telemetry:** No account username, bank contents, inventory, or gameplay telemetry ever leaves the user's machine.
5. **Clean Shutdown:** All listeners, scheduled tasks, and toolbar navigation buttons are torn down cleanly in `shutDown()`.
