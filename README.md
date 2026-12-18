# Ironman Money Making Helper — RuneLite Plugin (2026)

> **What is the best way to make money on MY Ironman account, right now?**

**Ironman Money Making Helper** is an open-source, modular, offline-first RuneLite plugin built by **CK8** that turns Old School RuneScape's Ironman money making guides into an intelligent, personalized GP assistant — from a brand-new Tutorial Island account to endgame raids, Revenants, Wilderness, and Sailing.

---

## Key Features

- **Account Intelligence Engine:** Legitimately reads account mode (Ironman, HCIM, UIM, GIM, HCGIM, UGIM), skills (including **Sailing**), quests, diaries, inventory, equipment, timestamped bank snapshots, liquid cash stack, spellbook, and Slayer tasks — never assuming unknown requirements are met.
- **Real Ironman Profit Engine:** Strictly separates spendable Ironman GP (`Raw Coins + High Alchemy + NPC Shop + Artefact Conversion - Effective Costs`) from non-monetary resource savings and Grand Exchange prices. Single conversion route per item (zero double-counting).
- **Smart Money Finder:** Transparent, weighted scoring algorithm across 14 sort modes with customizable ranking weights and clear per-method explanations.
- **Revenants Money Making Engine:** Models all **11 documented Revenants** using exact Jagex/OSRS Wiki `Template:Revenants/Drops` math (unskulled vs. skulled, off-task vs. 5× Krystilia Slayer task boost) plus all **6 Ancient Artefacts** (`500k`–`16M GP`), separating reliable common GP from high-variance rare EV.
- **Wilderness Module & Informative Risk Simulator:** Compares Wilderness methods (Revenants, Wilderness Agility Course, Zombie Pirates, Singles/Multi bosses) against safe non-Wilderness alternatives using user-configured death/regear scenarios, with dedicated HCIM warnings and a one-click *Hide Wilderness Methods* toggle.
- **Sailing Money Making Module (2026):** Covers all **8 Shipwreck Salvaging tiers** (Lv 15–87), Port Roberts stall thieving, Charred Island Runite mining, Grimstone Island Frost Dragons, and Deep Sea Trawling (explicitly separated as PvM food supplies rather than GE coins).
- **Bank to GP & Resource Protection:** Audits observed bank items across Direct High Alchemy, NPC Shops, Process-then-Alch, and Reserve routes with configurable per-item minimum reserves (e.g., reserve 1,500 of 2,000 bars → only 500 enter surplus).
- **Smart High Alchemy:** Auto-detects fire-rune-saving staves/Tome of fire and Bryophyta's staff, computes nature/fire rune totals and cast duration (1,200 casts/hr), and compares High Alchemy against NPC shops.
- **NPC Shop Intelligence:** Simulates fixed-price shops (Moonrise Wines `700 GP`, Ali Morrisane `200 GP` Blood runes) and overstock price decay (Martin Thwait, Void Knight, Karamja Gloves) with manual initial-overstock input.
- **GP Goal Planner, Live Session Tracker & Personal Benchmark:** Set GP milestones, track sessions with automatic bank-transfer exclusion and anti-double-counting, export JSON logs, and benchmark your real GP/hr against OSRS Wiki estimates.
- **Full Interactive Method Guides:** Per-method preparation and manual execution checklists persisted locally per character.
- **Wiki Auto Synchronization & Offline-First Update Center:** 3-layer automated GitHub Actions pipeline (every 6 hours) + bundled SHA-256 verified JSON catalog (`v2026.12.17`, 48 verified methods).
- **7 Languages:** English, Español, Português (BR), Deutsch, Français, Nederlands, and 日本語 (Japanese).

---

## Supported Account Modes

- Ironman (IM)
- Hardcore Ironman (HCIM) — with explicit dangerous-death & Wilderness warnings
- Ultimate Ironman (UIM) — inventory, equipment, and optional manual storage evaluation
- Group Ironman (GIM) & Unranked Group Ironman (never assumes shared storage access)
- Hardcore Group Ironman (HCGIM)

---

## Compliance & Privacy

- **100% Informative & QoL:** Zero gameplay automation, zero auto-alching/banking/hopping, zero input injection, zero PvP/PKer scouting.
- **100% Local Analysis:** Zero credentials, zero cloud backend, zero telemetry. Your username, bank, inventory, and gear never leave your computer.
- **Offline-First:** Full validated catalog bundled inside the JAR. Optional remote catalog version check is **disabled by default** and carries RuneLite's standard third-party IP notice.
- See [PRIVACY.md](PRIVACY.md), [RESEARCH.md](RESEARCH.md), [ARCHITECTURE.md](ARCHITECTURE.md), [PROFIT_FORMULAS.md](PROFIT_FORMULAS.md), [WIKI_SYNC.md](WIKI_SYNC.md), [DATA_SOURCES.md](DATA_SOURCES.md), and [ATTRIBUTION.md](ATTRIBUTION.md).

---

## Development, Build & Publication Guide

### 1. Open in IntelliJ IDEA
1. Open IntelliJ IDEA → **File → Open** → select this repository's `build.gradle`.
2. Let Gradle sync `net.runelite:client:latest.release` (targets Java 11 bytecode via `options.release.set(11)`).
3. Enable Annotation Processing (**Settings → Build, Execution, Deployment → Compiler → Annotation Processors**) for Lombok.

### 2. Compile & Run Automated Tests
```bash
./gradlew clean build test
```
Validate all 11 JSON catalogs and SHA-256 checksums:
```bash
python3 tools/wiki-sync/validate_catalog.py src/main/resources/catalog
```

### 3. Run Locally in RuneLite Developer Mode
```bash
./gradlew run
```
Follow RuneLite's official **Using Jagex Accounts** guide (`https://github.com/runelite/runelite/wiki/Using-Jagex-Accounts`) to sign in on the development client. Enable **Ironman Money Making Helper** in the Plugin List and click the gold coin icon on the right sidebar.

### 4. Publish to GitHub & Configure GitHub Actions
```bash
git init
git add .
git commit -m "feat: initial release of Ironman Money Making Helper v1.0.0"
git branch -M main
git remote add origin https://github.com/<your-username>/ironman-money-making-helper.git
git push -u origin main
```
Enable GitHub Actions read/write workflow permissions (**Settings → Actions → General → Workflow permissions → Allow GitHub Actions to create and approve pull requests**) so `.github/workflows/wiki-sync.yml` can automatically check the OSRS Wiki every 6 hours and open validated PRs for human review.

### 5. Submit to the RuneLite Plugin Hub
1. Push a clean commit/tag (e.g., `v1.0.0`) on your public GitHub repository.
2. Fork `https://github.com/runelite/plugin-hub`.
3. Add `plugins/ironman-money-making-helper` pointing to your repository URL and exact commit SHA.
4. Open a Pull Request to `runelite/plugin-hub` following `https://github.com/runelite/runelite/wiki/Plugin-Hub-Review`.
5. Note: The plugin is not officially approved until RuneLite reviewers merge the Plugin Hub PR. Address any reviewer feedback on dedicated commits without mixing unrelated reformatting.

---

## License & Attribution

- Plugin source code: **BSD 2-Clause License** (see [LICENSE](LICENSE)).
- Derived OSRS Wiki data: **CC BY-SA 4.0** (see [ATTRIBUTION.md](ATTRIBUTION.md) and [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)).
