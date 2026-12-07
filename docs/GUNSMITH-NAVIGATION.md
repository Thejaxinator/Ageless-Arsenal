# Gunsmith & Vanguard Station Navigation

Station UIs are strictly isolated by physical block type on both client and server:

1. **Armory Foundry Workbenches (`gunsmith_fui_workbench`, `gunsmith_mc_workbench`)**:
   - Server validation (`BenchAccess.permitsFoundry`) requires live reach to a `GunsmithBlock`. Vanguard Bounty Board tabs and packets are blocked here.
2. **Vanguard Bounty Board (`vanguard_bounty_board`)**:
   - Opens `GunsmithScreen` in Bounty Board mode (`vendorOnly = true`), locked strictly to `VanguardVendorPage` (**Bounties & Quartermaster Requisitions**).

| Block Type | Visible Franchises | First Tool | Second Tool |
| --- | --- | --- | --- |
| Vanguard Bounty Board | Vanguard Terminal Only | Tactical & Pinnacle Bounties | Quartermaster Requisitions |

## Input

- **At a Vanguard Bounty Board**: `Tab` switches focus between the 3x2 Bounty Grid on the left and the 5x2 Quartermaster Requisition Grid on the right. Arrow keys navigate tiles, `Enter` / `Space` accepts, claims, or requisitions the selected tile, `R` rotates Daily Tactical Bounties, and `Esc` closes.
