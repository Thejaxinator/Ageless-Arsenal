# Tiered Ability Leveling, Upgrades & On-The-Fly Loadout Sets

All **98 paracausal and Void-Bound abilities** (`49` Destiny/Helminth actives, `8` Destiny movement/passives, `23` Warframe actives, and `18` Warframe passives) share a unified **Paracausal Tier, Upgrade Rank, and 4-Preset Loadout** architecture (`AbilityTierSystem`, `BinderState`, `BinderSnapshot`).

## 1. Tiered Ability Unlocking (`Tiers I–V`)

Earning **Paracausal Career XP** from combat kills, Veteran combatants, bosses, and Vanguard Bounties raises your **Paracausal Level (`1–50`)**, progressively unlocking higher-tier abilities at the **Energy Binder**:

| Ability Tier | Required Paracausal Level | Representative Capabilities |
| :--- | :--- | :--- |
| **Tier I** | Level `1` | Foundational grenades, starter jumps (`Double Jump`, `Glide`, `Lift`), core passives |
| **Tier II** | Level `8` | Tactical melee charges, class rifts/barricades/dodges, agile Warframe mobility |
| **Tier III** | Level `16` | Advanced elemental aspects, Strand Grapple, Helminth infusions, signature Warframe casts |
| **Tier IV** | Level `26` | High-impact AoE crowd-control, heavy Void-Bound powers, elite aspect passives |
| **Tier V** | Level `36` | Pinnacle Supers (`Golden Gun`, `Nova Bomb`, `Thundercrash`, `Well of Radiance`, etc.) & Ultimates |

Once your Paracausal Level meets an ability's Tier threshold, unlock it permanently at an **Energy Binder** (or via **Dungeon Challenge Altar** offerings, which automatically draw from abilities within your unlocked Tier range).

## 2. Ability Upgrades (`Rank I -> Rank II -> Rank III`)

Every unlocked ability begins at **Rank I** and can be upgraded twice at the **Energy Binder** (`EnergyBinderScreen` and `WarframeBinderScreen`) using **Motes of Light**, **Glimmer**, and **Mod Components**:

- **Rank I (Base)**: `1.00x` Cooldown, `1.00x` Potency.
- **Rank II (Enhanced)**: Requires `Paracausal Level >= Tier Unlock + 4`, costs `(2 + 2 * Tier)` Motes + `(400 * Tier)` Glimmer -> **`-12%` Cooldown** and **`+18%` Potency/Damage**.
- **Rank III (Mastered)**: Requires `Paracausal Level >= Tier Unlock + 10`, costs `(4 + 3 * Tier)` Motes + `(900 * Tier)` Glimmer + `2` Mod Components -> **`-24%` Cooldown** and **`+35%` Potency/Damage**.

## 3. Saved Ability Loadout Sets (`Set A, Set B, Set C, Set D`)

Your equipped **4 Active Slots (`[Z] [X] [C] [V]`)** and **2 Passive Slots (`P1, P2`)** are automatically mirrored into your active **Loadout Set (`Set A`..`Set D`)**:

- **Configuring Sets**: Click **`Set A`**, **`Set B`**, **`Set C`**, or **`Set D`** in the header of `EnergyBinderScreen` or `WarframeBinderScreen` and bind any combination of Destiny and Warframe abilities into that set.
- **On-The-Fly Combat Swapping (`[G]`)**: Press **`[G]`** (`Cycle Ability Loadout Set`) anywhere in the world — mid-fight, mid-jump, or between dungeon encounters — to cycle through your populated Loadout Sets without needing a workstation.
- **1-Click Inventory Drawer Pills**: Open your Inventory Ability Drawer and click **`[A] [B] [C] [D]`** at the top of the drawer to jump directly to a specific set.
- **Anti-Exploit Cooldown Preservation**: Cooldown deadlines in `BinderState` are keyed strictly by **ability ID** (`ReadyAt`), never by slot index or preset index. Swapping presets on the fly never resets or bypasses active ability cooldowns.
