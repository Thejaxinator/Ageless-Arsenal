# Vanguard Bars 1.1.0: Always-On Enemy Overhead Plates & Boss HUD Integration

This `vanguard-bars` branch hosts the `vanguard_bars` (`mod_id = "vanguard_bars"`, NeoForge `1.21.1`, Java `21`) companion UI overhaul integrated with `Ageless-Arsenal` (`destiny2mc`).

## Key Overhauls in v1.1.0
1. **Always-Visible Overhead Enemy Plates & Nameplates**:
   - `VanguardClientConfig.DISPLAY_MODE` defaults to `DisplayMode.ALWAYS_WITHIN_RANGE` (`maxRenderDistance = 48`, `requireLineOfSight = false`).
   - `WorldCombatBarRenderer` renders enemy nameplates and tiered Destiny 2 health bars (`Minor`, `Elite`, `Major`) over all hostile combatants in range without requiring crosshair raycast aim.
   - `CombatantClassifier` filters out peaceful non-combat animals and villagers unless damaged or aggressive.
2. **Unified Boss HUD Rendering (`VanillaGuiLayers.BOSS_OVERLAY`)**:
   - Intercepts `VanillaGuiLayers.BOSS_OVERLAY` so all `Ageless-Arsenal` Strike, Stronghold, Sigil, and Raid bosses (`Sepiks Prime`, `Oryx`, `Atheon`, `Crota`, `Rhulk`, `Nezarec`, `Devil Walker`, `Archon Priest`, `Persys`, `Protheon`, `Vanok`) render through `vanguard_bars` within 64 blocks with elemental shield strips, immune tether hatches, 3/4-segment phase dividers, pulsing Final Stand gold, and hanging status trays.
   - Added `TAKEN` and `CORPUS` faction tags (`factions/taken.json`, `factions/corpus.json`) and crest icons so all 8 `Ageless-Arsenal` enemy factions display dedicated crests.
