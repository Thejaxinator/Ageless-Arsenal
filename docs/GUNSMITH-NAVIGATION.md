# Gunsmith & Vanguard Station Navigation

Station UIs are strictly isolated by physical block type on both client and server:

1. **Armory Foundry Workbenches (`gunsmith_fui_workbench`, `gunsmith_mc_workbench`)**:
   - Opens `GunsmithScreen` in Foundry mode (`vendorOnly = false`), exposing strictly **Foundry** (`DESTINY`: Engram Crafting | Mod & Column Reroll) and **Tenno** (`WARFRAME`: Blueprints | Weapon Mods).
   - Server validation (`BenchAccess.permitsFoundry`) requires live reach to a `GunsmithBlock`. Vanguard Bounty Board tabs and packets are blocked here.
2. **Vanguard Bounty Board (`vanguard_bounty_board`)**:
   - Opens `GunsmithScreen` in Bounty Board mode (`vendorOnly = true`), locked strictly to `VanguardVendorPage` (**Bounties & Quartermaster Requisitions**).
   - Server validation (`BenchAccess.permitsBountyBoard`) requires live reach to `destiny2mc:vanguard_bounty_board`. Foundry and Tenno tabs and packets are blocked here.

| Block Type | Visible Franchises | First Tool | Second Tool |
| --- | --- | --- | --- |
| Armory Foundry (`GunsmithBlock`) | Foundry, Tenno | Engram Crafting / Blueprints | Mod & Column Reroll / Weapon Mods |
| Vanguard Bounty Board | Vanguard Terminal Only | Tactical & Pinnacle Bounties | Quartermaster Requisitions |

## Input

- **At an Armory Foundry**: Click `Foundry` or `Tenno` (`Tab` toggles strictly between those two). Bracket keys `[` / `]` cycle between the two sub-tools (`M` also toggles Blueprints / Weapon Mods on Tenno). `Up` / `Down` browse entries, `Enter` executes the primary action, `R` / `Left` / `Right` target perk columns, `F` pins a column, and `Esc` closes.
- **At a Vanguard Bounty Board**: `Tab` switches focus between the 3x2 Bounty Grid on the left and the 5x2 Quartermaster Requisition Grid on the right. Arrow keys navigate tiles, `Enter` / `Space` accepts, claims, or requisitions the selected tile, `R` rotates Daily Tactical Bounties, and `Esc` closes.
