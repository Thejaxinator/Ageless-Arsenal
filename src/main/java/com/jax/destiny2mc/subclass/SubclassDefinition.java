package com.jax.destiny2mc.subclass;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import net.minecraft.resources.ResourceLocation;

/**
 * Authoritative Subclass 3.0 definition keyed by ResourceLocation.
 * Supports mono-element Light/Darkness subclasses, Prismatic (Synthesis), and dynamic 7th subclasses.
 */
public record SubclassDefinition(
        ResourceLocation id,
        String displayName,
        String subtitle,
        Alignment alignment,
        int accentArgb,
        String emblemGuiPath,
        boolean unlockedByDefault,
        List<SubclassPerkEntry> supers,
        List<SubclassPerkEntry> classAbilities,
        List<SubclassPerkEntry> jumps,
        List<SubclassPerkEntry> melees,
        List<SubclassPerkEntry> grenades,
        List<SubclassPerkEntry> aspects,
        List<SubclassPerkEntry> fragments,
        List<SubclassPerkEntry> transcendentGrenades
) {
    public SubclassDefinition {
        supers = List.copyOf(supers);
        classAbilities = List.copyOf(classAbilities);
        jumps = List.copyOf(jumps);
        melees = List.copyOf(melees);
        grenades = List.copyOf(grenades);
        aspects = List.copyOf(aspects);
        fragments = List.copyOf(fragments);
        transcendentGrenades = transcendentGrenades == null ? List.of() : List.copyOf(transcendentGrenades);
    }

    public String elementKey() {
        return id.getPath();
    }

    public boolean isSynthesis() {
        return alignment == Alignment.SYNTHESIS || !transcendentGrenades.isEmpty();
    }

    public SubclassLoadout createDefaultLoadout() {
        ResourceLocation sup = supers.getFirst().id();
        ResourceLocation cls = classAbilities.getFirst().id();
        ResourceLocation jmp = jumps.getFirst().id();
        ResourceLocation mel = melees.getFirst().id();
        ResourceLocation grn = grenades.getFirst().id();
        ResourceLocation tGrn = transcendentGrenades.isEmpty()
                ? SubclassLoadout.EMPTY_ID : transcendentGrenades.getFirst().id();

        List<ResourceLocation> defAspects = new ArrayList<>();
        int slots = 0;
        for (int i = 0; i < Math.min(2, aspects.size()); i++) {
            defAspects.add(aspects.get(i).id());
            slots += aspects.get(i).fragmentSlots();
        }
        int cap = Math.min(5, slots);
        List<ResourceLocation> defFrags = new ArrayList<>();
        for (int i = 0; i < Math.min(cap, fragments.size()); i++) {
            defFrags.add(fragments.get(i).id());
        }
        return new SubclassLoadout(sup, cls, jmp, mel, grn, tGrn, defAspects, defFrags);
    }

    public static SubclassPerkEntry findInPool(List<SubclassPerkEntry> pool, ResourceLocation id) {
        if (id == null || pool == null) return null;
        for (SubclassPerkEntry e : pool) {
            if (e.id().equals(id)) return e;
        }
        return null;
    }

    public int computeFragmentSlotCap(List<ResourceLocation> equippedAspects) {
        if (equippedAspects == null || equippedAspects.isEmpty()) return 0;
        int total = 0;
        int count = 0;
        for (ResourceLocation rl : equippedAspects) {
            SubclassPerkEntry asp = findInPool(aspects, rl);
            if (asp != null) {
                total += asp.fragmentSlots();
                if (++count >= 2) break;
            }
        }
        return Math.min(5, total);
    }

    public StatDeltas computeTotalDeltas(SubclassLoadout loadout) {
        if (loadout == null) return StatDeltas.ZERO;
        int cap = computeFragmentSlotCap(loadout.aspects());
        StatDeltas acc = StatDeltas.ZERO;
        int n = 0;
        for (ResourceLocation fid : loadout.fragments()) {
            if (n >= cap) break;
            SubclassPerkEntry f = findInPool(fragments, fid);
            if (f != null) {
                acc = acc.add(f.statDeltas());
                n++;
            }
        }
        return acc;
    }

    /**
     * Validates and sanitizes a candidate loadout strictly against this SubclassDefinition.
     * Returns null if any explicitly supplied ID is invalid for this subclass.
     */
    public SubclassLoadout validateStrict(SubclassLoadout candidate) {
        if (candidate == null) return null;
        if (findInPool(supers, candidate.superId()) == null) return null;
        if (findInPool(classAbilities, candidate.classAbilityId()) == null) return null;
        if (findInPool(jumps, candidate.jumpId()) == null) return null;
        if (findInPool(melees, candidate.meleeId()) == null) return null;
        if (findInPool(grenades, candidate.grenadeId()) == null) return null;

        ResourceLocation tGrn;
        if (transcendentGrenades.isEmpty()) {
            tGrn = SubclassLoadout.EMPTY_ID;
        } else {
            if (findInPool(transcendentGrenades, candidate.transcendentGrenadeId()) == null) return null;
            tGrn = candidate.transcendentGrenadeId();
        }

        if (candidate.aspects().size() > 2) return null;
        LinkedHashSet<ResourceLocation> validAspects = new LinkedHashSet<>();
        for (ResourceLocation aid : candidate.aspects()) {
            if (findInPool(aspects, aid) == null) return null;
            validAspects.add(aid);
        }

        int fragCap = computeFragmentSlotCap(List.copyOf(validAspects));
        if (candidate.fragments().size() > fragCap) return null;
        LinkedHashSet<ResourceLocation> validFrags = new LinkedHashSet<>();
        for (ResourceLocation fid : candidate.fragments()) {
            if (findInPool(fragments, fid) == null) return null;
            validFrags.add(fid);
        }

        return new SubclassLoadout(
                candidate.superId(),
                candidate.classAbilityId(),
                candidate.jumpId(),
                candidate.meleeId(),
                candidate.grenadeId(),
                tGrn,
                List.copyOf(validAspects),
                List.copyOf(validFrags)
        );
    }

    /** Repairs deserialized NBT loadouts gracefully if pools ever evolve across versions. */
    public SubclassLoadout sanitizeOrFallback(SubclassLoadout saved) {
        if (saved == null) return createDefaultLoadout();
        SubclassLoadout strict = validateStrict(saved);
        if (strict != null) return strict;

        ResourceLocation sup = findInPool(supers, saved.superId()) != null ? saved.superId() : supers.getFirst().id();
        ResourceLocation cls = findInPool(classAbilities, saved.classAbilityId()) != null ? saved.classAbilityId() : classAbilities.getFirst().id();
        ResourceLocation jmp = findInPool(jumps, saved.jumpId()) != null ? saved.jumpId() : jumps.getFirst().id();
        ResourceLocation mel = findInPool(melees, saved.meleeId()) != null ? saved.meleeId() : melees.getFirst().id();
        ResourceLocation grn = findInPool(grenades, saved.grenadeId()) != null ? saved.grenadeId() : grenades.getFirst().id();
        ResourceLocation tGrn = transcendentGrenades.isEmpty() ? SubclassLoadout.EMPTY_ID
                : (findInPool(transcendentGrenades, saved.transcendentGrenadeId()) != null
                ? saved.transcendentGrenadeId() : transcendentGrenades.getFirst().id());

        List<ResourceLocation> asp = new ArrayList<>();
        for (ResourceLocation aid : saved.aspects()) {
            if (findInPool(aspects, aid) != null && !asp.contains(aid) && asp.size() < 2) {
                asp.add(aid);
            }
        }
        int cap = computeFragmentSlotCap(asp);
        List<ResourceLocation> frg = new ArrayList<>();
        for (ResourceLocation fid : saved.fragments()) {
            if (findInPool(fragments, fid) != null && !frg.contains(fid) && frg.size() < cap) {
                frg.add(fid);
            }
        }
        return new SubclassLoadout(sup, cls, jmp, mel, grn, tGrn, asp, frg);
    }
}
