package com.jax.destiny2mc.binder;

import com.jax.destiny2mc.ageless.fx.EffectProfile;
import com.jax.destiny2mc.ageless.fx.GunFxArchetype;
import com.jax.destiny2mc.ageless.fx.VoxelCue;
import com.jax.destiny2mc.ageless.fx.VoxelEffects;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import static com.jax.destiny2mc.ageless.fx.EffectProfile.*;
import static com.jax.destiny2mc.ageless.fx.GunFxArchetype.*;
import static com.jax.destiny2mc.ageless.fx.VoxelEffects.*;
import static com.jax.destiny2mc.binder.ActiveAbilities.Action;

/**
 * Volumetric 3D particle dispatcher covering all Destiny Subclass 3.0 abilities
 * across Cast, Cone, ShotTrail, ColdsnapChain, GrenadeImpact, MeleeImpact, and SustainFieldZone.
 */
public final class BinderAbilityFx {
    private static final AtomicInteger FIELD_COUNTER = new AtomicInteger();
    private static int mode = 0;
    private static Action currentAction = null;
    private static java.lang.reflect.Field shotActField, fieldActField;

    private BinderAbilityFx() {}

    public static Enum<?> actOf(Object o, boolean isShot) {
        try {
            if (isShot) {
                if (shotActField == null) {
                    shotActField = o.getClass().getDeclaredField("action");
                    shotActField.setAccessible(true);
                }
                return (Enum<?>) shotActField.get(o);
            }
            if (fieldActField == null) {
                fieldActField = o.getClass().getDeclaredField("action");
                fieldActField.setAccessible(true);
            }
            return (Enum<?>) fieldActField.get(o);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public static int nextFieldId() {
        return FIELD_COUNTER.incrementAndGet();
    }

    public static int pushMode(int nextMode, Enum<?> a) {
        int prev = mode;
        mode = nextMode;
        currentAction = (Action) a;
        return prev;
    }

    public static void popMode(int prev) {
        mode = prev;
    }

    public static boolean interceptCue(ServerPlayer p, String el, VoxelCue.Kind k, Vec3 f, Vec3 t, float sz) {
        if (mode == 0) return false;
        if (mode == 2) return true;
        if (mode == 3) {
            if (k == VoxelCue.Kind.TRACE) onColdsnapChain(p, f, t);
            return true;
        }
        if (mode == 4) {
            if (k == VoxelCue.Kind.TRACE && currentAction != null) {
                onShotTrail(p, currentAction, false, false, f, p.position().add(0, 1, 0));
            }
            return k == VoxelCue.Kind.TRACE;
        }
        if (mode == 5) {
            if (k == VoxelCue.Kind.RING || k == VoxelCue.Kind.TRACE) {
                if (k == VoxelCue.Kind.TRACE && currentAction == Action.THROWING_HAMMER) {
                    onShotTrail(p, Action.THROWING_HAMMER, false, false, f, p.position().add(0, 1, 0));
                }
                if (k == VoxelCue.Kind.TRACE && (currentAction == Action.PULSE_GRENADE
                        || currentAction == Action.ELECTRIFIED_SNARE
                        || currentAction == Action.BLEAK_WATCHER || currentAction == Action.HELLION_MORTAR)) {
                    setSuppressAbilityGeneric(true);
                    try {
                        VoxelEffects.emit(p.serverLevel(), k, AbilityCombat.profile(el), f, t, sz);
                    } finally {
                        setSuppressAbilityGeneric(false);
                    }
                }
                return true;
            }
            return sz > 1.5f;
        }
        if (mode == 1) {
            if (k != VoxelCue.Kind.TRACE) return true;
            setSuppressAbilityGeneric(true);
            try {
                VoxelEffects.emit(p.serverLevel(), k, AbilityCombat.profile(el), f, t, sz);
            } finally {
                setSuppressAbilityGeneric(false);
            }
            return true;
        }
        return false;
    }

    private static void up(ServerPlayer p, GunFxArchetype a, EffectProfile e, Vec3 o, double r, double i, int m) {
        abilityEffect(p.serverLevel(), p, a, e, o, o.add(0, 1, 0), (float) r, (float) i, m);
    }

    private static void tr(ServerPlayer p, GunFxArchetype a, EffectProfile e, Vec3 o, Vec3 t, double r, double i, int m) {
        abilityEffect(p.serverLevel(), null, a, e, o, t, (float) r, (float) i, m);
    }

    private static void zn(ServerPlayer p, ResourceLocation k, GunFxArchetype a, EffectProfile e, Vec3 o, Vec3 t, double r, int m, int s) {
        abilityZone(p.serverLevel(), k, null, false, a, e, o, t, (float) r, m, s);
    }

    private static EffectProfile profOf(Action ac) {
        return switch (ac.element()) {
            case "solar" -> SOLAR;
            case "arc" -> ARC;
            case "void" -> VOID;
            case "stasis" -> STASIS;
            case "strand" -> STRAND;
            default -> RESONANCE;
        };
    }

    public static void onCast(ServerPlayer p, Enum<?> g) {
        Action ac = (Action) g;
        Vec3 ft = p.position().add(0, .15, 0);
        Vec3 ch = p.position().add(0, .95, 0);
        Vec3 lk = p.getLookAngle().normalize();
        Vec3 hz = lk.multiply(1, .2, 1);
        Vec3 dr = hz.lengthSqr() > 1e-4 ? hz.normalize() : new Vec3(0, 0, 1);

        switch (ac) {
            case MARKSMANS_DODGE, GAMBLERS_DODGE, ACROBATS_DODGE, THRUSTER, SHIVER_STRIKE -> {
                EffectProfile pf = profOf(ac);
                abilityEffect(p.serverLevel(), p, ABILITY_SLIPSTREAM, pf, ft, ft.subtract(dr.scale(2.6)), 1.9f, 1.1f, 0);
                if (ac == Action.ACROBATS_DODGE) up(p, ABILITY_DAWN_SANCTUARY, SOLAR, ft, 2.2, 1.15, 0);
                if (ac == Action.THRUSTER) up(p, ABILITY_ARC_METEOR, ARC, ft, 2.0, 1.0, 0);
            }
            case PHOENIX_DIVE -> {
                up(p, ABILITY_DAWN_SANCTUARY, SOLAR, ft, 3.8, 1.35, 0);
                up(p, ABILITY_HELLFIRE_BRIMSTONE, SOLAR, ft, 3.2, 1.2, 0);
            }
            case STRAND_GRAPPLE -> {
                abilityEffect(p.serverLevel(), p, ABILITY_STRAND_BOLA, STRAND, ch, ch.add(lk.scale(6.0)), 1.6f, 1.1f, 1);
                abilityEffect(p.serverLevel(), p, ABILITY_SLIPSTREAM, STRAND, ft, ft.subtract(dr.scale(2.8)), 2.0f, 1.1f, 0);
            }
            case CONSECRATION_SLAM -> {
                abilityEffect(p.serverLevel(), p, ABILITY_CLEAVE_WAVE, SOLAR, ch, ch.add(lk.scale(4.5)), 3.6f, 1.25f, 1);
            }
            case LIGHTNING_SURGE -> {
                up(p, ABILITY_ARC_METEOR, ARC, ft, 4.2, 1.35, 0);
                up(p, ABILITY_PULSE_SPHERE, ARC, ft, 3.6, 1.2, 0);
            }
            case BALLISTIC_SLAM -> {
                abilityEffect(p.serverLevel(), p, ABILITY_SLIPSTREAM, ARC, ch, ch.subtract(lk.scale(3.0)), 2.2f, 1.2f, 0);
            }
            case FLECHETTE_STORM -> {
                up(p, ABILITY_STRAND_DERVISH, STRAND, ft, 2.8, 1.2, 0);
            }
            case NECROTIC_WAVE -> {
                abilityEffect(p.serverLevel(), p, ABILITY_CLEAVE_WAVE, SOULFIRE, ch, ch.add(lk.scale(5.2)), 3.8f, 1.25f, 0);
                up(p, ABILITY_VOID_VORTEX, SOULFIRE, ch.add(lk.scale(2.5)), 2.6, 1.1, 0);
            }
            case THUNDERCLAP -> up(p, ABILITY_PULSE_SPHERE, ARC, ch.add(lk.scale(.65)), 2.1, .85, 0);
            case CHAIN_LIGHTNING -> up(p, ABILITY_PULSE_SPHERE, ARC, ch.add(lk.scale(1.8)), 2.4, 1.1, 0);
            case STORM_SNARE -> up(p, ABILITY_STRAND_DERVISH, RESONANCE, ch.add(lk.scale(2.0)), 2.6, 1.15, 0);
            case BLEAK_WATCHER -> up(p, ABILITY_ORBITING_SOUL, STASIS, ch.add(lk.scale(2.0)), 2.0, 1.15, 0);
            case VOID_SOUL -> up(p, ABILITY_ORBITING_SOUL, VOID, ch.add(lk.scale(2.0)), 2.2, 1.2, 0);
            case HELLION_MORTAR -> up(p, ABILITY_ORBITING_SOUL, SOLAR, ft.add(0, 1.6, 0), 2.0, 1.2, 0);
            case HAZARDOUS_VOLLEY -> {
                abilityEffect(p.serverLevel(), p, ABILITY_SLIPSTREAM, SOLAR, ft, ft.add(dr.scale(2.4)), 2.0f, 1.1f, 0);
                up(p, ORDNANCE_EXPLOSION, SOLAR, ch, 1.8, 0.95, 0);
            }
            case GOLDEN_GUN -> {
                up(p, ABILITY_DAWN_SANCTUARY, SOLAR, ft, 3.6, 1.45, 0);
                abilityEffect(p.serverLevel(), p, SNIPER_RAIL, SOLAR, ch, ch.add(lk.scale(18.0)), 2.4f, 1.4f, 0);
            }
            case TWILIGHT_ARSENAL -> {
                up(p, ABILITY_VOID_AEGIS, VOID, ft, 3.6, 1.35, 0);
                abilityEffect(p.serverLevel(), p, ABILITY_CLEAVE_WAVE, VOID, ch, ch.add(lk.scale(8.0)), 4.4f, 1.35f, 0);
            }
            case STORMS_EDGE -> {
                up(p, ABILITY_ARC_METEOR, ARC, ft, 6.2, 1.55, 0);
                abilityEffect(p.serverLevel(), p, ABILITY_CLEAVE_WAVE, ARC, ch, ch.add(lk.scale(5.0)), 5.0f, 1.4f, 2);
            }
            case THUNDERCRASH -> up(p, ABILITY_ARC_METEOR, ARC, ft, 4.0, 1.4, 0);
            case WARD_OF_DAWN -> up(p, ABILITY_VOID_AEGIS, VOID, ft, 5.0, 1.5, 0);
            case WELL_OF_RADIANCE -> up(p, ABILITY_DAWN_SANCTUARY, SOLAR, ft, 5.0, 1.55, 0);
            case SONG_OF_FLAME -> up(p, ABILITY_DAWN_SANCTUARY, SOLAR, ft, 4.2, 1.45, 1);
            case NEEDLESTORM -> up(p, ABILITY_STRAND_DERVISH, STRAND, ch.add(lk.scale(3.0)), 4.6, 1.45, 0);
            default -> {}
        }
    }

    public static void onCone(ServerPlayer p, Enum<?> g, Vec3 x, boolean w) {
        Action ac = (Action) g;
        Vec3 ch = p.position().add(0, 1.05, 0).add(x.scale(.65));
        Vec3 tg = ch.add(x.scale(ac == Action.THUNDERCLAP ? 5.8 : 4.4));
        if (ac == Action.THUNDERCLAP) {
            abilityEffect(p.serverLevel(), p, ABILITY_CLEAVE_WAVE, ARC, ch, tg, 3.8f, 1.2f, 2);
            abilityEffect(p.serverLevel(), p, ABILITY_ARC_METEOR, ARC, ch.add(x.scale(2.2)), tg, 3.0f, 1.0f, 0);
        } else if (ac == Action.PRISM_CLEAVE) {
            abilityEffect(p.serverLevel(), p, ABILITY_CLEAVE_WAVE, w ? SOLAR : STASIS, ch, tg, 3.4f, 1.15f, 0);
            if (w) up(p, ORDNANCE_EXPLOSION, SOLAR, ch.add(x.scale(2.4)), 2.8, 1.15, 0);
        } else {
            abilityEffect(p.serverLevel(), p, ABILITY_CLEAVE_WAVE, SOLAR, ch, tg, 3.4f, 1.2f, 1);
            up(p, ABILITY_SOLAR_SUN, SOLAR, ch.add(x.scale(2.2)), 2.4, 1.1, 0);
        }
    }

    public static void onShotTrail(ServerPlayer p, Enum<?> g, boolean gr, boolean ht, Vec3 o, Vec3 t) {
        Action ac = (Action) g;
        if (ac == Action.NOVA_BOMB_CATACLYSM) {
            tr(p, ABILITY_VOID_VORTEX, VOID, o, t, 1.85, 0.95, 0);
        } else if (ac == Action.SILENCE_AND_SQUALL) {
            tr(p, ABILITY_HAILFIRE_CYCLONE, STASIS, o, t, 1.45, 0.85, 0);
        } else if (ac == Action.LUMINOUS_MOTH_CAGE) {
            tr(p, ABILITY_ORBITING_SOUL, ht ? ARC : VOID, o, t, 0.95, 0.65, 0);
        } else if (ht || ac == Action.SHACKLE_GRENADE || ac == Action.THREADLING_GRENADE
                || ac == Action.WHIRLING_MAELSTROM || ac == Action.ELECTRIFIED_SNARE) {
            tr(p, ABILITY_STRAND_BOLA, profOf(ac), o, t, .90, .45, 1);
        } else if (ac == Action.THROWING_HAMMER || ac == Action.GUNPOWDER_GAMBLE) {
            tr(p, ABILITY_JAVELIN, SOLAR, o, t, 1.15, .52, 1);
        } else if (ac == Action.SHIELD_THROW) {
            tr(p, ABILITY_JAVELIN, VOID, o, t, 1.15, .50, 2);
        } else if (ac == Action.WITHERING_BLADE) {
            tr(p, ABILITY_JAVELIN, STASIS, o, t, 1.0, .48, 2);
        } else if (ac == Action.POCKET_SINGULARITY || ac == Action.PENUMBRAL_BLAST) {
            tr(p, ABILITY_BLAST_SPHERE, ac == Action.POCKET_SINGULARITY ? VOID : STASIS, o, t, 1.0, .50, 1);
        } else if (ac == Action.ARCANE_NEEDLE || ac == Action.THREADED_SPIKE) {
            tr(p, ABILITY_JAVELIN, STRAND, o, t, .95, .45, 4);
        } else {
            tr(p, ABILITY_BLAST_SPHERE, profOf(ac), o, t, .72, .40, 1);
        }
    }

    public static void onColdsnapChain(ServerPlayer p, Vec3 f, Vec3 t) {
        abilityEffect(p.serverLevel(), p, ABILITY_SLIPSTREAM, STASIS, f.add(0, -.45, 0), t.add(0, -.45, 0), 1.7f, 1.0f, 3);
    }

    public static void onGrenadeImpact(ServerPlayer p, Enum<?> g, Vec3 at) {
        Action ac = (Action) g;
        switch (ac) {
            case SOLAR_GRENADE -> up(p, ABILITY_SOLAR_SUN, SOLAR, at, 3.2, 1.2, 0);
            case THERMITE_GRENADE -> up(p, ABILITY_HELLFIRE_BRIMSTONE, SOLAR, at, 3.4, 1.25, 0);
            case HEALING_GRENADE -> up(p, ABILITY_HEALING_ORB, SOLAR, at, 3.8, 1.5, 0);
            case SWARM_GRENADE -> up(p, ABILITY_SOLAR_SUN, SOLAR, at, 2.8, 1.15, 0);
            case GUNPOWDER_GAMBLE -> {
                up(p, ORDNANCE_EXPLOSION, SOLAR, at, 5.8, 1.55, 0);
                up(p, ABILITY_HELLFIRE_BRIMSTONE, SOLAR, at, 4.5, 1.35, 0);
            }
            case PULSE_GRENADE -> up(p, ABILITY_PULSE_SPHERE, ARC, at, 3.4, 1.15, 0);
            case FLASHBANG -> up(p, ABILITY_ARC_METEOR, ARC, at, 3.8, 1.2, 0);
            case LUMINOUS_MOTH_CAGE -> up(p, ABILITY_ORBITING_SOUL, ARC, at, 3.2, 1.25, 0);
            case VORTEX_GRENADE -> up(p, ABILITY_VOID_VORTEX, VOID, at, 3.4, 1.2, 0);
            case SCATTER_GRENADE -> {
                up(p, ABILITY_VOID_VORTEX, VOID, at, 4.0, 1.3, 0);
                up(p, ORDNANCE_EXPLOSION, VOID, at, 3.4, 1.15, 0);
            }
            case SUPPRESSOR_GRENADE -> up(p, ABILITY_BLAST_SPHERE, VOID, at, 3.6, 1.15, 2);
            case DUSKFIELD_GRENADE -> up(p, ABILITY_DUSKFIELD_DOME, STASIS, at, 3.2, 1.25, 0);
            case COLDSNAP_GRENADE -> abilityEffect(p.serverLevel(), p, ABILITY_SLIPSTREAM, STASIS, at, at.add(1.2, 0, 0), 1.9f, 1.05f, 3);
            case GLACIER_GRENADE -> up(p, ABILITY_SNOW_GLOBE, STASIS, at, 4.2, 1.35, 0);
            case SHACKLE_GRENADE, THREADLING_GRENADE -> up(p, ABILITY_STRAND_BOLA, STRAND, at, 3.2, 1.3, 0);
            case WHIRLING_MAELSTROM -> up(p, ABILITY_STRAND_DERVISH, STRAND, at, 3.6, 1.3, 0);
            case FREEZING_SINGULARITY -> up(p, ABILITY_PRISMATIC_SINGULARITY, VOID, at, 3.4, 1.25, 0);
            case HAILFIRE_SPIKE -> up(p, ABILITY_HAILFIRE_CYCLONE, STASIS, at, 3.2, 1.2, 0);
            case ELECTRIFIED_SNARE -> {
                up(p, ABILITY_STRAND_BOLA, STRAND, at, 3.6, 1.3, 0);
                up(p, ABILITY_PULSE_SPHERE, ARC, at, 3.4, 1.2, 0);
            }
            case NOVA_BOMB_CATACLYSM -> {
                up(p, ABILITY_VOID_VORTEX, VOID, at, 6.4, 1.65, 0);
                up(p, ORDNANCE_EXPLOSION, VOID, at, 5.6, 1.45, 0);
            }
            case SILENCE_AND_SQUALL -> {
                up(p, ABILITY_SNOW_GLOBE, STASIS, at, 6.2, 1.5, 1);
                up(p, ABILITY_HAILFIRE_CYCLONE, STASIS, at, 5.4, 1.4, 0);
            }
            default -> up(p, ABILITY_BLAST_SPHERE, BLAST, at, 2.5, 1.05, 0);
        }
    }

    public static void onMeleeImpact(ServerPlayer p, Enum<?> g, Vec3 v) {
        Action ac = (Action) g;
        switch (ac) {
            case POCKET_SINGULARITY -> up(p, ABILITY_VOID_VORTEX, VOID, v, 2.8, 1.15, 0);
            case PENUMBRAL_BLAST -> up(p, ABILITY_DUSKFIELD_DOME, STASIS, v.add(0, -.4, 0), 2.4, 1.15, 0);
            case WITHERING_BLADE -> up(p, ABILITY_SNOW_GLOBE, STASIS, v, 2.0, 1.05, 1);
            case THROWING_HAMMER -> up(p, ABILITY_HELLFIRE_BRIMSTONE, SOLAR, v, 2.0, 1.05, 0);
            case SHIELD_THROW -> abilityEffect(p.serverLevel(), p, ABILITY_JAVELIN, VOID, v, p.position().add(0, 1, 0), 1.6f, .95f, 2);
            case ARCANE_NEEDLE, THREADED_SPIKE -> up(p, ABILITY_STRAND_BOLA, STRAND, v.add(0, -.5, 0), 2.2, 1.1, 0);
            default -> up(p, ABILITY_BLAST_SPHERE, RESONANCE, v, 2.0, 1.0, 0);
        }
    }

    public static void sustainFieldZone(ServerPlayer p, int j, Enum<?> g, Vec3 at, Vec3 fc, int q, int dr) {
        Action ac = (Action) g;
        if (q == 1 || q % 4 == 0) {
            ResourceLocation k = ResourceLocation.fromNamespaceAndPath("destiny2mc", "bfield_" + j);
            int s = j * 31337;
            Vec3 u = at.add(0, 1, 0);
            switch (ac) {
                case HEALING_RIFT -> zn(p, k, ABILITY_SANCTUARY_WELL, SOLAR, at, u, 3.4, 0, s);
                case EMPOWERING_RIFT -> zn(p, k, ABILITY_SANCTUARY_WELL, ARC, at, u, 3.4, 1, s);
                case WELL_OF_RADIANCE -> zn(p, k, ABILITY_DAWN_SANCTUARY, SOLAR, at, u, 5.2, 0, s);
                case WARD_OF_DAWN -> zn(p, k, ABILITY_VOID_AEGIS, VOID, at, u, 5.0, 0, s);
                case SONG_OF_FLAME -> zn(p, k, ABILITY_DAWN_SANCTUARY, SOLAR, p.position(), p.position().add(0, 1, 0), 2.8, 1, s);
                case TOWERING_BARRICADE -> zn(p, k, ABILITY_HARDLIGHT_WALL, VOID, at, at.add(fc), 2.85, 0, s);
                case RALLY_BARRICADE -> zn(p, k, ABILITY_HARDLIGHT_WALL, SOLAR, at, at.add(fc), 1.35, 0, s);
                case SOLAR_GRENADE -> zn(p, k, ABILITY_SOLAR_SUN, SOLAR, at, u, 3.6, 0, s);
                case THERMITE_GRENADE -> zn(p, k, ABILITY_HELLFIRE_BRIMSTONE, SOLAR, at.add(fc.scale(2.4)), u, 3.2, 0, s);
                case PULSE_GRENADE -> zn(p, k, ABILITY_PULSE_SPHERE, ARC, at, u, 3.6, 0, s);
                case VORTEX_GRENADE -> zn(p, k, ABILITY_VOID_VORTEX, VOID, at, u, 3.6, 0, s);
                case DUSKFIELD_GRENADE -> zn(p, k, ABILITY_DUSKFIELD_DOME, STASIS, at, u, 2.8 + q / 24.0, 0, s);
                case GLACIER_GRENADE -> zn(p, k, ABILITY_DUSKFIELD_DOME, STASIS, at, u, 3.6, 0, s);
                case WHIRLING_MAELSTROM -> zn(p, k, ABILITY_STRAND_DERVISH, STRAND, at, u, 3.4, 0, s);
                case SILENCE_AND_SQUALL -> zn(p, k, ABILITY_HAILFIRE_CYCLONE, STASIS, at, u, 4.8, 0, s);
                case BLEAK_WATCHER -> zn(p, k, ABILITY_ORBITING_SOUL, STASIS, at, u, 1.9, 0, s);
                case VOID_SOUL -> zn(p, k, ABILITY_ORBITING_SOUL, VOID, at, u, 3.6, 0, s);
                case HELLION_MORTAR -> zn(p, k, ABILITY_ORBITING_SOUL, SOLAR, p.position().add(0, 1.7, 0), p.position().add(0, 2.7, 0), 1.6, 0, s);
                case THUNDERCRASH -> zn(p, k, ABILITY_ARC_METEOR, ARC, p.position(), p.position().add(p.getLookAngle()), 2.8, 0, s);
                case FREEZING_SINGULARITY -> zn(p, k, ABILITY_PRISMATIC_SINGULARITY, VOID, at, u, 3.5, 0, s);
                case HAILFIRE_SPIKE -> zn(p, k, ABILITY_HAILFIRE_CYCLONE, q < 16 ? STASIS : SOLAR, at, u, 3.4, q < 16 ? 0 : 1, s);
                case ELECTRIFIED_SNARE -> zn(p, k, ABILITY_PULSE_SPHERE, (q % 8 == 0) ? STRAND : ARC, at, u, 3.6, 0, s);
                case THROWING_HAMMER -> zn(p, k, ABILITY_HELLFIRE_BRIMSTONE, SOLAR, at, u, 1.5, 0, s);
                default -> {}
            }
        }
        if (ac == Action.CONSECRATION_SLAM && q == dr) {
            Vec3 slam = p.position().add(fc.scale(2.2));
            up(p, ORDNANCE_EXPLOSION, SOLAR, slam, 5.2, 1.45, 0);
            up(p, ABILITY_HELLFIRE_BRIMSTONE, SOLAR, slam, 4.6, 1.35, 0);
        } else if (ac == Action.BALLISTIC_SLAM && (q == dr || (q > 2 && p.onGround()))) {
            up(p, ABILITY_ARC_METEOR, ARC, p.position(), 5.0, 1.45, 0);
        } else if (ac == Action.THUNDERCRASH && (q >= dr || p.horizontalCollision || (q > 4 && p.onGround()))) {
            up(p, ABILITY_ARC_METEOR, ARC, p.position(), 7.6, 1.65, 0);
            up(p, ORDNANCE_EXPLOSION, ARC, p.position(), 6.2, 1.45, 0);
        } else if (ac == Action.GLACIER_GRENADE && q == dr) {
            up(p, ABILITY_SNOW_GLOBE, STASIS, at, 4.6, 1.4, 1);
        } else if (ac == Action.FREEZING_SINGULARITY && q == dr) {
            up(p, ABILITY_PRISMATIC_SINGULARITY, STASIS, at, 4.0, 1.3, 1);
        } else if (ac == Action.HAILFIRE_SPIKE && q == 20) {
            up(p, ABILITY_HAILFIRE_CYCLONE, SOLAR, at, 3.8, 1.4, 1);
        }
    }
}