<p>
  <img src="icon.png" alt="Ironman Money Making Helper Logo" width="56" align="left" style="margin-right: 14px;" />
</p>

# RuneLite Ironman Money Making Helper plugin

**Ironman Money Making Helper** is an interactive **Old School RuneScape** assistant designed to answer one question at every stage of your account:

> **What is the best way to make real GP on MY Ironman account, right now?**

Unlike generic guides based on Grand Exchange prices, this plugin analyzes your real account unlocks and calculates **spendable Ironman GP** (raw coins, High Alchemy, NPC shops, and Ancient Artefacts) across **Early Game, Mid Game, Late Game, Endgame, Revenants, Wilderness, and Sailing**.

Developed by **CK8**.

<br clear="left" />

---

## What is it for?

- Automatically detects your **account mode** (`Ironman`, `Hardcore Ironman`, `Ultimate Ironman`, `Group Ironman`, `Hardcore Group Ironman`), **skills** (including **Sailing**), **quests**, **Achievement Diaries**, **cash stack**, **equipment**, and **bank** (once opened in-game).
- Recommends the **Top 5 Money Making methods** tailored to your current stats, unlocks, and detected gear — no more searching the Wiki every time you need GP.
- Separates **real spendable Ironman GP** from **potential bank GP** and **non-spendable Grand Exchange values**.
- 100% **informative and offline-first**: zero gameplay automation, zero PvP/PKer alerts, zero telemetry, and your account data never leaves your computer.

---

## How to use Ironman Money Making Helper

1. Install **Ironman Money Making Helper** from the **RuneLite Plugin Hub** and enable it in the Plugin List.
2. Click the **Ironman + Coins** icon in the right-hand RuneLite sidebar to open the panel.
3. Log in to your Ironman account — your skills, quests, diaries, cash stack, and gear are analyzed automatically.
4. **Open your bank once in-game** so the plugin can scan your **Bank to GP** value, **Smart High Alchemy** surplus, and detected equipment.

---

## Panel Guide (Tab by Tab)

### 1. Home (`Dashboard`)
- Shows your **Liquid Cash Stack** vs. **Potential Bank GP** (clearly separated so potential items are never confused with spendable coins).
- Displays your personalized **Top 5 Money Making methods** right up front (`#1`–`#5`) based on your account level, unlocks, and detected gear (such as *Dragon hunter lance*, *Bow of faerdhinen*, *Salve amulet (ei)*, *Raiments of the Eye*, *Bracelet of ethereum*, etc.).
- Includes a dedicated **Safe Revenants Option (Orks < Lv 30 Wildy)** highlight card for players who prefer instant 1-click teleport safety over Lv 33–40 Knights & Dragons.
- Tracks your **Active GP Goal**, **Live Session GP/hr**, and **Favorite Methods**.

### 2. Methods (`Smart Money Finder` & Interactive Guides)
- Browse, search, and sort **48 verified Ironman methods** across **14 sort modes** (*Best Overall*, *Highest Raw GP/hr*, *Highest Net GP/hr*, *Lowest Intensity / AFK*, *Best Non-Wilderness*, *Best XP + GP*, etc.).
- Filter by category: **Early**, **Mid**, **Late**, **Endgame**, **Revenants**, **Wilderness**, **Sailing**, **Passive / Daily**, **One-Time**, **PvM**, and **Skilling**.
- Click any method card to open its **full interactive guide** with real GP breakdown, preparation checklist, manual step-by-step instructions, limitations, a direct **Open Wiki** button, favorites star, and **Track Session** shortcut.
- Selecting **Revenants**, **Wilderness**, or **Sailing** unlocks their specialized interactive tools:
  - **Revenants**: all **11 Revenants** + **6 Ancient Artefacts**, live toggles for *Skulled*, *On Slayer Task (5× weapons)*, and *Emblem Trader (BH)*, plus a highlighted **Revenant Ork (< Lv 30)** safe card.
  - **Wilderness**: risk-adjusted net GP calculator with customizable expected deaths/hr, safe non-Wilderness alternatives, HCIM death warnings, and a **Hide Wilderness Methods** toggle in settings.
  - **Sailing**: all **8 Shipwreck Salvaging tiers** (Lv 15–87), Port Roberts stalls, Charred Island Runite, Grimstone Island Frost Dragons, and Deep Sea Trawling (clearly marked as PvM food supplies rather than spendable GP).

### 3. Bank GP (`Bank to GP` & Resource Protection)
- Scans your observed bank and compares **Direct High Alchemy**, **NPC Shop Sale**, **Process-then-Alch**, and **Keep Reserved** — picking a single route per item with zero double-counting.
- Protects key Ironman items (*Enhanced crystal weapon seed*, *Runite bars*, *Dragon bones*, *Onyx bolt tips*, *Blood runes*, clue items, etc.) and lets you click **Set Reserve** on any item to keep a custom minimum stock out of your sellable surplus.

### 4. Alchemy (`Smart High Alchemy`)
- Auto-detects fire-rune-saving gear (*Staff of fire*, elemental battlestaves, *Tome of fire*) and *Bryophyta's staff* to compute exact **cost per cast**, **Nature/Fire runes needed**, **net GP**, and **cast time** (1,200 casts/hr), comparing every item against the best NPC shop.

### 5. Shops (`NPC Shop Intelligence`)
- Compare fixed-price shops (*Moonrise Wines* `700 GP`, *Ali Morrisane* `200 GP` Blood runes) and overstock-decaying shops (*Martin Thwait*, *Karamja Gloves 1+*, *Void Knight General Store*, *Grum*, *Brian*) against High Alchemy. Adjust quantity and initial overstock manually to see exact revenue before selling.

### 6. Goals (`GP Goal Planner`)
- Pick a preset (`100k`, `500k`, `1M`, `10M`, `25M`, `100M`) or enter any custom GP goal to see how much GP is missing in liquid cash vs. after converting banked alchables, plus the fastest available methods and estimated hours to reach your target.

### 7. Tracker (`Live Session Tracker` & Benchmark)
- Choose a method and click **Start** to track real GP/hr, XP/hr, and duration manually.
- Automatically ignores bank withdrawals/deposits and prevents double-counting when you High Alch drops received during the session.
- Compares your real observed GP/hr against the OSRS Wiki estimate and lets you export your local session history to JSON.

### 8. Unlocks (`Money Making Unlocks`)
- Shows high-yield methods that are **Almost Unlocked** or **Locked**, highlighting the exact missing skill levels, quests, Achievement Diaries, or starting capital needed to unlock them.

### 9. Updates & About (`Wiki Update Center` & `About`)
- View the bundled OSRS Wiki catalog version, revision, and monitored Wiki sources (100% offline-first; optional remote version check is off by default in plugin settings).
- Access quick links to **Discord Support**, **GitHub**, and **Plugin Settings**.

---

## Multi-language support

Click any of the **7 country flags** in the plugin header (**English**, **Spanish**, **Brazilian Portuguese**, **German**, **French**, **Dutch**, and **Japanese**) to switch the entire interface, method descriptions, checklists, shop rules, and warnings on the fly — while keeping all official OSRS item, city, location, quest, skill, NPC, and spell names in English so nothing ever gets confusing in-game.

---

## Help and discussion

If you run into an issue, notice an outdated rate, or want to suggest a method, please [open an issue on GitHub](https://github.com/ezequielmdev/ironman-money-making-helper/issues/new).

You can also join the official [Discord server](https://discord.gg/Z5dx6bB9KA) for support, discussion, and bug reports.

---

## License & Attribution

- **Plugin Code:** Developed by **CK8** and licensed under the [BSD 2-Clause License](LICENSE).
- **OSRS Wiki Data:** Derived from the [Old School RuneScape Wiki](https://oldschool.runescape.wiki/) under [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/).
