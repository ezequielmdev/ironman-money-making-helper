# Profit & Ranking Mathematical Formulas

This document defines every mathematical formula implemented in **Ironman Money Making Helper**. No arbitrary or undocumented scoring heuristics are used.

---

## 1. Real Ironman Net Profit Engine (`IronmanProfitCalculator`)

Ironman accounts cannot sell items on the Grand Exchange. All spendable coin calculations enforce:

$$\text{Gross GP} = \text{Raw Coins} + \text{High Alchemy GP} + \text{NPC Shop GP} + \text{Artefact Exchange GP}$$

$$\text{Effective Costs} = \text{Supply Costs} + \text{Replacement Costs}$$

$$\text{Net GP} = \text{Gross GP} - \text{Effective Costs}$$

### Invariants
1. **Single Conversion Route Rule:** In any profit calculation or Bank-to-GP valuation, each item enters via **at most one** `ConversionRoute` (`RAW_COINS`, `HIGH_ALCHEMY`, `NPC_SHOP`, `ARTEFACT_EXCHANGE`, `PROCESS_THEN_ALCH`, or `RESERVE_RESOURCE_ONLY`). An item is never counted under both High Alchemy and NPC Shop simultaneously.
2. **GE Reference Isolation:** Grand Exchange values are disabled by default. When enabled, they are shown strictly as secondary metadata labeled `GE reference value — not spendable Ironman GP`.
3. **One-Time & Daily Non-Inflation:**
   - `ONE_TIME` methods always report `netGpPerHour = 0` and display `gpPerExecution`.
   - `PASSIVE` / `DAILY` methods always report `netGpPerHour = 0` and display `gpPerExecution`, `gpPerDay`, and `frequencyLabel`.

---

## 2. Exact Revenants Drop & Profit Formulas (`RevenantProfitCalculator`)

Directly derived from official OSRS Wiki `Template:Revenants/Drops` (revision `15434812`). For a Revenant of combat level $C$:

$$s = \lfloor \sqrt{C} \rfloor, \quad A = \left\lfloor \frac{2200}{s} \right\rfloor, \quad B = 15 + \left\lfloor \frac{(C + 60)^2}{200} \right\rfloor$$

- Rare table roll probability: $P(\text{rare}) = \frac{1}{A}$
- Mediocre (main) table roll probability: $P(\text{mediocre}) = \frac{\min(A, B) - 1}{A}$
- Plain coins roll probability: $P(\text{coins}) = \frac{A - \min(A, B)}{A}$ (equals $0$ for Revenant Dragon, $C = 135$)
- Guaranteed Revenant ether mean per kill: $E[\text{ether}] = s + 2$
- Ancient Artefact expected GP per kill:
  - Unskulled: $\sum_{i} \frac{1}{A} \cdot \frac{w^{\text{unskulled}}_i}{40} \cdot V_i$
  - Skulled: $\sum_{i} \frac{1}{A} \cdot \frac{w^{\text{skulled}}_i}{22} \cdot V_i$
  - Where $V_i$ is either the Emblem Trader Bounty Hunter GP (`500k`–`16M`) or safe High Alchemy value (`60%`).
- Wilderness weapon roll probability (any of Craw's bow / Thammaron's sceptre / Viggora's chainmace, representing $3/5$ of unique table):
  $$P(\text{weapon/kill}) = \frac{3}{5} \cdot \frac{1}{A \cdot 26.667 \cdot m_{\text{skull}} \cdot m_{\text{task}}}$$
  where $m_{\text{skull}} = 0.55$ if skulled (else $1.0$) and $m_{\text{task}} = 0.20$ (5× boost) on a Krystilia Revenants Slayer task (else $1.0$).
- Hourly probability of at least one Wilderness weapon over $K$ kills:
  $$P(\ge 1 \text{ weapon}) = 1 - (1 - P(\text{weapon/kill}))^K$$

Common reliable GP/hr (`netReliableGpPerHour`) is always displayed separately from rare artefact EV (`rareArtefactEvPerHour`), with an explicit variance warning whenever rare artefacts represent $\ge 30\%$ of gross expected value.

---

## 3. OSRS NPC Shop Overstock Decay (`ShopPriceCalculator`)

For an item with base store value $V$, shop buy multiplier $M \in [0, 1000]$ (permille), overstock delta $\Delta \ge 0$ (permille), and floor $M_{\min} = 100$:

- If the shop defines a fixed override price $F$ (e.g., Eclipse Red = `700 GP` at Moonrise Wines, Blood rune = `200 GP` at Ali Morrisane), unit price is constant $F$.
- Otherwise, the $k$-th item sold above base stock ($k = 0, 1, 2, \dots$) pays:
  $$P(k) = \left\lfloor \frac{V \cdot \max(M_{\min},\; M - k \cdot \Delta)}{1000} \right\rfloor$$

---

## 4. Smart High Alchemy (`AlchemyCalculator`)

- Cast rate: $1,200\text{ casts/hr}$ (5 game ticks / 3.0 seconds per cast).
- Effective rune cost per cast:
  - Unlimited fire source detected (Staff of fire, Smoke/Steam/Lava/Mystic fire staff, Tome of fire) $\implies C_{\text{fire}} = 0$; otherwise $C_{\text{fire}} = 5 \cdot p_{\text{fire}}$.
  - Charged Bryophyta's staff detected (1/15 save chance) $\implies C_{\text{nature}} = \frac{14}{15} \cdot p_{\text{nature}}$; otherwise $C_{\text{nature}} = p_{\text{nature}}$.
- Liquidatable quantity strictly respects Resource Protection reserves:
  $$Q_{\text{surplus}} = \max(0,\; Q_{\text{owned}} - Q_{\text{reserve}})$$

---

## 5. Wilderness Risk-Adjusted Profit (`WildernessRiskCalculator`)

Purely informative offline model based on user-supplied death rate $d$ (deaths/hr), gear replacement $G$, entry fee $E$, average carried loot $L$, and re-gearing downtime $t_{\text{regear}}$ (minutes/death):

$$\text{Expected Loss/hr} = d \cdot (G + E + L)$$

$$\text{Active Ratio} = \max\!\left(0.05,\; \frac{60 - \min(55,\; d \cdot t_{\text{regear}})}{60}\right)$$

$$\text{Net Risk-Adjusted GP/hr} = \text{Active Ratio} \cdot (\text{Gross} - \text{Supplies}) - \text{Expected Loss/hr}$$

---

## 6. Smart Money Finder Weighted Scoring (`RecommendationEngine`)

Every method is scored on $[0, 100]$:

$$S = 100 \cdot \frac{w_{\text{gp}} N_{\text{gp}} + w_{\text{av}} N_{\text{av}} + w_{\text{sus}} N_{\text{sus}} + w_{\text{int}} N_{\text{int}} + w_{\text{xp}} N_{\text{xp}} + w_{\text{safe}} N_{\text{safe}}}{\sum w}$$

Where each normalized factor lies in $[0, 1]$:
- $N_{\text{gp}} = \min\!\left(1,\; \frac{\log_{10}(1 + \max(0,\; \text{Effective GP}))}{\log_{10}(1 + 2{,}500{,}000)}\right)$
- $N_{\text{av}} \in \{1.0, 0.65, 0.45, 0.30, 0.10, 0.0\}$ mapped directly from `RequirementStatus`
- $N_{\text{sus}} \in \{1.0, 0.65, 0.55, 0.35, 0.20\}$ mapped from sustainability tier
- $N_{\text{int}} = \frac{6 - \text{intensityScore}}{5}$
- $N_{\text{xp}} = \min\!\left(1,\; \frac{\text{totalXpPerHour}}{150{,}000}\right)$
- $N_{\text{safe}} = \frac{4 - \text{riskSeverity}}{4}$ (set to $0$ on dangerous methods for Hardcore Ironman accounts)

All six weights are user-configurable in RuneLite Plugin Settings.
