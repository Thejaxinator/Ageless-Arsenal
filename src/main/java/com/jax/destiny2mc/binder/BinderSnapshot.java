package com.jax.destiny2mc.binder;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Private owner-only view including Tiered Ability Ranks (1..3), Paracausal Career Level,
 * 4 Saved Ability Loadout Sets (Set A..D, 6 slots each) for On-The-Fly swapping,
 * and Creative-only Zero-Cost Bypass state (`creativeNoCost`).
 */
public record BinderSnapshot(
        Set<String> unlocked,
        List<String> active,
        List<String> passive,
        Map<String, Long> readyAt,
        Map<String, Integer> abilityRanks,
        int activePreset,
        List<List<String>> presets,
        int careerLevel,
        int motes,
        int levels,
        boolean creativeNoCost,
        String message
) {
    public BinderSnapshot {
        unlocked = Set.copyOf(unlocked);
        active = List.copyOf(active);
        passive = List.copyOf(passive);
        readyAt = Map.copyOf(readyAt);
        abilityRanks = abilityRanks != null ? Map.copyOf(abilityRanks) : Map.of();
        activePreset = Math.clamp(activePreset, 0, AbilityTierSystem.PRESET_COUNT - 1);
        List<List<String>> normPresets = new ArrayList<>(AbilityTierSystem.PRESET_COUNT);
        for (int p = 0; p < AbilityTierSystem.PRESET_COUNT; p++) {
            List<String> row = (presets != null && p < presets.size() && presets.get(p) != null && presets.get(p).size() == 6)
                    ? List.copyOf(presets.get(p))
                    : List.of("", "", "", "", "", "");
            normPresets.add(row);
        }
        presets = List.copyOf(normPresets);
        careerLevel = Math.max(1, careerLevel);
        if (active.size() != 4 || passive.size() != 2) throw new IllegalArgumentException("Invalid slot count");
    }

    public BinderSnapshot(Set<String> unlocked, List<String> active, List<String> passive,
                          Map<String, Long> readyAt, Map<String, Integer> abilityRanks,
                          int activePreset, List<List<String>> presets, int careerLevel,
                          int motes, int levels, String message) {
        this(unlocked, active, passive, readyAt, abilityRanks, activePreset, presets, careerLevel, motes, levels, false, message);
    }

    public BinderSnapshot(Set<String> unlocked, List<String> active, List<String> passive,
                          Map<String, Long> readyAt, int motes, int levels, String message) {
        this(unlocked, active, passive, readyAt, Map.of(), 0, List.of(), 1, motes, levels, false, message);
    }

    public int rankOf(String id) {
        if (id == null || id.isEmpty() || !unlocked.contains(id)) return 0;
        return Math.clamp(abilityRanks.getOrDefault(id, 1), 1, AbilityTierSystem.MAX_RANK);
    }

    public static final BinderSnapshot EMPTY = new BinderSnapshot(
            Set.of(), List.of("", "", "", ""), List.of("", ""),
            Map.of(), Map.of(), 0, List.of(), 1, 0, 0, false, ""
    );
}
