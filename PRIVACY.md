# Privacy & Security Policy (`PRIVACY.md`)

**Ironman Money Making Helper** is engineered with strict privacy-by-design principles compliant with RuneLite Plugin Hub standards:

1. **100% Local Analysis:** All account state inspection (skills, quests, diaries, inventory, equipment, bank snapshots, cash stack, Slayer task, session tracking, and custom reserves) executes strictly locally inside the user's RuneLite JVM.
2. **Zero Account Data Transmitted:** The plugin NEVER transmits your RSN/username, account mode, bank contents, inventory, equipment, session history, or gameplay events to any external server.
3. **Zero Credentials & Zero Paid Backends:** No login, no API keys, no Firebase/MongoDB, no analytics, and no telemetry.
4. **Local Storage (`Filepath`):** Per-character profiles (bank snapshots with timestamps, custom item reserves, GP goals, favorites, checklist progress, and session history) are stored strictly in RuneLite's local plugin directory via `Plugin.getPluginDirectory()` and `net.runelite.client.util.Filepath`.
5. **Offline-First & Opt-In Manifest Check:** Network requests are **disabled by default**. If you explicitly enable *Enable Remote Catalog Version Check* in RuneLite settings (which displays RuneLite's standard third-party IP warning), the plugin only performs a read-only HTTPS GET request to GitHub's `manifest.json` to compare version numbers.
6. **Zero Gameplay Automation & Zero Remote Code:** All game actions (alching, banking, shopping, teleporting, world hopping, combat) are performed manually by the player. No remote code, scripts, or reflection are ever used.
