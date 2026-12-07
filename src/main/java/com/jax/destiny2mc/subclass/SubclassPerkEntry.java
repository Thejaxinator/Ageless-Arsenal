package com.jax.destiny2mc.subclass;

import java.util.List;
import net.minecraft.resources.ResourceLocation;

/**
 * Immutable definition for an individual Super, Class Ability, Jump, Melee, Grenade,
 * Transcendent Grenade, Aspect (with 2 or 3 Fragment slots), or Fragment / Facet.
 */
public record SubclassPerkEntry(
        ResourceLocation id,
        String iconKey,
        String name,
        String element,
        String category,
        String triggerHint,
        String description,
        int baseCooldownTicks,
        int fragmentSlots,
        StatDeltas statDeltas,
        List<String> verbs
) {
    public static SubclassPerkEntry ability(String path, String name, String element, String category,
                                            String triggerHint, String description, int cooldownSeconds,
                                            List<String> verbs) {
        return new SubclassPerkEntry(
                ResourceLocation.fromNamespaceAndPath("destiny2mc", path),
                path,
                name,
                element,
                category,
                triggerHint,
                description,
                cooldownSeconds * 20,
                0,
                StatDeltas.ZERO,
                List.copyOf(verbs)
        );
    }

    public static SubclassPerkEntry jump(String path, String name, String element, String description) {
        return new SubclassPerkEntry(
                ResourceLocation.fromNamespaceAndPath("destiny2mc", path),
                path,
                name,
                element,
                "jump",
                "MIDAIR [SPACE]",
                description,
                0,
                0,
                StatDeltas.ZERO,
                List.of()
        );
    }

    public static SubclassPerkEntry aspect(String path, String iconKey, String name, String element,
                                           int fragmentSlots, String triggerHint, String description,
                                           List<String> verbs) {
        if (fragmentSlots < 2 || fragmentSlots > 3) {
            throw new IllegalArgumentException("Aspects must grant 2 or 3 Fragment slots: " + path);
        }
        return new SubclassPerkEntry(
                ResourceLocation.fromNamespaceAndPath("destiny2mc", path),
                iconKey,
                name,
                element,
                "aspect",
                triggerHint,
                description,
                0,
                fragmentSlots,
                StatDeltas.ZERO,
                List.copyOf(verbs)
        );
    }

    public static SubclassPerkEntry fragment(String path, String iconKey, String name, String element,
                                             StatDeltas deltas, String description, List<String> verbs) {
        return new SubclassPerkEntry(
                ResourceLocation.fromNamespaceAndPath("destiny2mc", path),
                iconKey,
                name,
                element,
                "fragment",
                "PASSIVE FRAGMENT",
                description,
                0,
                0,
                deltas == null ? StatDeltas.ZERO : deltas,
                List.copyOf(verbs)
        );
    }

    public String path() {
        return id.getPath();
    }
}
