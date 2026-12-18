# Contributing to Ironman Money Making Helper

Contributions are welcome! Please follow RuneLite Plugin Hub compliance guidelines and the data verification standards below.

## 1. Compliance Rules
- **Zero gameplay automation:** No auto-alching, auto-banking, auto-hopping, input injection, or menu entry server-action additions.
- **Zero PvP/PKer scouting:** Never add player-proximity alerts, combat-level brackets, or escape helpers.
- **Java 11 compatibility:** All Java code must compile cleanly with `options.release.set(11)`.
- **No reflection, no `ProcessBuilder`, no dynamic code loading, no Java serialization.**
- **File I/O strictly via `net.runelite.client.util.Filepath`** and **HTTP strictly via injected `OkHttpClient`**.

## 2. Updating the Declarative Catalog (`src/main/resources/catalog/`)
1. All new methods, item values, or drop rates must cite a verifiable OSRS Wiki URL and revision ID.
2. Run the Python validator & recompute SHA-256 hashes:
   ```bash
   python3 tools/wiki-sync/validate_catalog.py src/main/resources/catalog
   ```
3. Run the full Gradle build & test suite:
   ```bash
   ./gradlew clean build test
   ```

## 3. Maintaining the 7 Language Translations
UI strings live in `src/main/resources/i18n/messages_*.properties` (`en`, `es`, `pt_BR`, `de`, `fr`, `nl`, `ja`).
- Always keep official OSRS item, NPC, skill, and quest names in English.
- When adding a new key to `messages_en.properties`, add translations to all 6 other `.properties` files. `GoalsTrackerSyncLocalizationTest` automatically verifies 100% key coverage across all 7 languages!
