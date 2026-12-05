package com.jax.destiny2mc.cleanroom.ammo;

import com.jax.destiny2mc.item.DestinyGunItem;
import com.jax.destiny2mc.tenno.TennoGunItem;
import com.jax.destiny2mc.weapon.WeaponSpec;
import net.minecraft.world.item.ItemStack;

/**
 * Canonical 3-tier ammunition classifier.
 * Explicitly locks song_of_ir_yut ([34]) and hive_boomer ([54]) into AmmoTier.SPECIAL (NEVER HEAVY).
 */
public final class AmmoTierResolver {
    private AmmoTierResolver() {}

    public static AmmoTier of(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return AmmoTier.PRIMARY;
        }
        if (stack.getItem() instanceof DestinyGunItem gun) {
            return of(gun.spec);
        }
        if (stack.getItem() instanceof TennoGunItem) {
            return AmmoTier.PRIMARY;
        }
        return AmmoTier.PRIMARY;
    }

    public static AmmoTier of(WeaponSpec spec) {
        if (spec == null || !spec.usesSpecialAmmo) {
            return AmmoTier.PRIMARY;
        }
        // Locked architectural constraint: Song of Ir Yut and Hive Boomer are NEVER Heavy Ammo.
        if ("song_of_ir_yut".equals(spec.id) || "hive_boomer".equals(spec.id)) {
            return AmmoTier.SPECIAL;
        }
        if (isHeavyWeaponSpec(spec)) {
            return AmmoTier.HEAVY;
        }
        return AmmoTier.SPECIAL;
    }

    public static boolean isHeavyWeaponSpec(WeaponSpec spec) {
        if (spec == null) return false;
        if ("song_of_ir_yut".equals(spec.id) || "hive_boomer".equals(spec.id)) {
            return false;
        }
        return spec.archetype == 7
                || "whisper_of_the_worm".equals(spec.id)
                || "darci".equals(spec.id)
                || "sleeper_simulant".equals(spec.id)
                || "taipan_4fr".equals(spec.id)
                || "hammerhead".equals(spec.id)
                || "tractor_cannon".equals(spec.id)
                || "anarchy".equals(spec.id);
    }

    public static int defaultHeavyReserve(WeaponSpec spec) {
        if (spec.archetype == 7) return 6; // Rocket Launchers
        if ("hammerhead".equals(spec.id)) return 180; // Heavy Machine Gun
        if ("sleeper_simulant".equals(spec.id)) return 12;
        if ("taipan_4fr".equals(spec.id)) return 18;
        if ("whisper_of_the_worm".equals(spec.id)) return 15;
        if ("darci".equals(spec.id) || "tractor_cannon".equals(spec.id)) return 21;
        if ("anarchy".equals(spec.id)) return 18;
        return 12;
    }

    public static int maxHeavyCapacity(WeaponSpec spec) {
        if (spec.archetype == 7) return 8;
        if ("hammerhead".equals(spec.id)) return 240;
        if ("sleeper_simulant".equals(spec.id)) return 16;
        if ("taipan_4fr".equals(spec.id)) return 24;
        if ("whisper_of_the_worm".equals(spec.id)) return 18;
        if ("darci".equals(spec.id) || "tractor_cannon".equals(spec.id)) return 28;
        if ("anarchy".equals(spec.id)) return 24;
        return 16;
    }

    public static int heavyBrickGrant(WeaponSpec spec) {
        if (spec.archetype == 7) return 2;
        if ("hammerhead".equals(spec.id)) return 60;
        if ("sleeper_simulant".equals(spec.id)) return 4;
        if ("taipan_4fr".equals(spec.id) || "whisper_of_the_worm".equals(spec.id)) return 6;
        return 7;
    }
}
