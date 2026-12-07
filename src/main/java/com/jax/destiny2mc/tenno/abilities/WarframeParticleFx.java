package com.jax.destiny2mc.tenno.abilities;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SculkChargeParticleOptions;
import net.minecraft.core.particles.ShriekParticleOption;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Server-safe parameterized ParticleOptions emitter for Warframe abilities.
 * Whitelisted in ServerParticlesRedirectMixin so structured 1.21.1 particle data
 * (DustColorTransitionOptions, SculkChargeParticleOptions, ShriekParticleOption,
 * BlockParticleOption, ItemParticleOption, and ColorParticleOption) streams directly to clients
 * alongside the custom 3D volumetric ability shaders.
 */
public final class WarframeParticleFx {
    private static final double TAU = Math.PI * 2.0;

    private static final BlockParticleOption ICE_SHARDS =
            new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState());
    private static final BlockParticleOption BLUE_ICE_SHARDS =
            new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BLUE_ICE.defaultBlockState());
    private static final BlockParticleOption AMETHYST_SHARDS =
            new BlockParticleOption(ParticleTypes.BLOCK, Blocks.AMETHYST_CLUSTER.defaultBlockState());
    private static final BlockParticleOption CRIMSON_SHARDS =
            new BlockParticleOption(ParticleTypes.BLOCK, Blocks.REDSTONE_BLOCK.defaultBlockState());
    private static final BlockParticleOption GOLD_SHARDS =
            new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GOLD_BLOCK.defaultBlockState());
    private static final BlockParticleOption FERRITE_SHARDS =
            new BlockParticleOption(ParticleTypes.BLOCK, Blocks.RAW_GOLD_BLOCK.defaultBlockState());
    private static final BlockParticleOption SEISMIC_RUBBLE =
            new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DEEPSLATE.defaultBlockState());
    private static final BlockParticleOption INK_OBSIDIAN =
            new BlockParticleOption(ParticleTypes.BLOCK, Blocks.CRYING_OBSIDIAN.defaultBlockState());
    private static final ItemParticleOption ALCHEMICAL_VIAL =
            new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.SPLASH_POTION));

    private WarframeParticleFx() {}

    private static Vector3f rgb(int hex) {
        return new Vector3f(
                ((hex >>> 16) & 0xFF) / 255.0f,
                ((hex >>> 8) & 0xFF) / 255.0f,
                (hex & 0xFF) / 255.0f
        );
    }

    public static void transitionRing(ServerLevel l, Vec3 center, double radius, int points,
                                      int fromHex, int toHex, float scale, double yOffset) {
        DustColorTransitionOptions opt = new DustColorTransitionOptions(rgb(fromHex), rgb(toHex), scale);
        for (int i = 0; i < points; i++) {
            double a = i * (TAU / points);
            double px = center.x + Math.cos(a) * radius;
            double pz = center.z + Math.sin(a) * radius;
            l.sendParticles(opt, px, center.y + yOffset, pz, 1, 0.04, 0.04, 0.04, 0.01);
        }
    }

    public static void transitionRay(ServerLevel l, Vec3 from, Vec3 to, int steps, int fromHex, int toHex, float scale) {
        DustColorTransitionOptions opt = new DustColorTransitionOptions(rgb(fromHex), rgb(toHex), scale);
        for (int i = 0; i <= steps; i++) {
            double f = i / (double) Math.max(1, steps);
            Vec3 p = from.lerp(to, f);
            l.sendParticles(opt, p.x, p.y, p.z, 1, 0.02, 0.02, 0.02, 0.0);
        }
    }

    public static void helixSpiral(ServerLevel l, Vec3 base, double height, double radius,
                                   int steps, int fromHex, int toHex, float scale) {
        DustColorTransitionOptions opt = new DustColorTransitionOptions(rgb(fromHex), rgb(toHex), scale);
        for (int i = 0; i < steps; i++) {
            double f = i / (double) steps;
            double a = f * TAU * 2.0;
            double y = base.y + f * height;
            l.sendParticles(opt, base.x + Math.cos(a) * radius, y, base.z + Math.sin(a) * radius, 1, 0.02, 0.02, 0.02, 0.0);
            l.sendParticles(opt, base.x - Math.cos(a) * radius, y, base.z - Math.sin(a) * radius, 1, 0.02, 0.02, 0.02, 0.0);
        }
    }

    public static void emitKullervoDaggerFan(ServerLevel l, Vec3 origin, int count, double radius) {
        DustColorTransitionOptions blade = new DustColorTransitionOptions(rgb(0xFF1F4B), rgb(0xFFE6EA), 1.35f);
        for (int i = 0; i < count; i++) {
            double a = i * (TAU / count);
            Vec3 tip = origin.add(Math.cos(a) * radius, 0.95 + 0.18 * Math.sin(i * 1.7), Math.sin(a) * radius);
            transitionRay(l, origin.add(Math.cos(a) * 0.65, 1.05, Math.sin(a) * 0.65), tip, 3, 0x8F0B24, 0xFF4D6D, 1.15f);
            l.sendParticles(blade, tip.x, tip.y, tip.z, 2, 0.05, 0.05, 0.05, 0.02);
        }
    }

    public static void emitKullervoSelfStab(ServerLevel l, ServerPlayer p, int remainingAfter) {
        Vec3 chest = p.position().add(0, 1.05, 0);
        double angle = (remainingAfter * 1.37) % TAU;
        Vec3 outer = chest.add(Math.cos(angle) * 1.65, 0.55, Math.sin(angle) * 1.65);
        transitionRay(l, outer, chest, 5, 0xFFE6EA, 0xB80A28, 1.45f);
        l.sendParticles(CRIMSON_SHARDS, chest.x, chest.y, chest.z, 7, 0.18, 0.22, 0.18, 0.08);
        l.sendParticles(ParticleTypes.DAMAGE_INDICATOR, chest.x, chest.y + 0.2, chest.z, 2, 0.15, 0.15, 0.15, 0.04);
    }

    public static void emitCurseChainLink(ServerLevel l, Vec3 from, Vec3 to) {
        transitionRay(l, from, to, 6, 0xFF1E4D, 0x3D071D, 1.25f);
        l.sendParticles(new SculkChargeParticleOptions(0.28f), to.x, to.y, to.z, 2, 0.12, 0.12, 0.12, 0.01);
    }

    public static void emitNoctuaVerseInscribe(ServerLevel l, Vec3 pos, Vec3 look, boolean lightVerse) {
        if (lightVerse) {
            transitionRing(l, pos, 2.6, 18, 0xFFD966, 0xFFFDF0, 1.45f, 0.18);
            l.sendParticles(new ShriekParticleOption(0), pos.x, pos.y + 0.15, pos.z, 1, 0, 0, 0, 0);
            l.sendParticles(ParticleTypes.ENCHANT, pos.x, pos.y + 1.35, pos.z, 18, 0.75, 0.55, 0.75, 0.35);
            l.sendParticles(GOLD_SHARDS, pos.x, pos.y + 1.0, pos.z, 6, 0.35, 0.35, 0.35, 0.05);
        } else {
            Vec3 right = new Vec3(-look.z, 0, look.x);
            if (right.lengthSqr() < 1e-4) right = new Vec3(1, 0, 0);
            else right = right.normalize();
            Vec3 mid = pos.add(0, 1.1, 0).add(look.scale(2.6));
            transitionRay(l, mid.subtract(right.scale(2.0)).add(0, 0.9, 0), mid.add(right.scale(2.0)).subtract(0, 0.8, 0), 9, 0xFF1E42, 0x29040E, 1.55f);
            transitionRay(l, mid.add(right.scale(2.0)).add(0, 0.9, 0), mid.subtract(right.scale(2.0)).subtract(0, 0.8, 0), 9, 0xFF1E42, 0x29040E, 1.55f);
            l.sendParticles(CRIMSON_SHARDS, mid.x, mid.y, mid.z, 10, 0.65, 0.35, 0.65, 0.08);
        }
    }

    public static void emitFinalVerseGrand(ServerLevel l, Vec3 pos, int kind) {
        switch (kind) {
            case 1 -> { // Triumph (L + L)
                l.sendParticles(new ShriekParticleOption(0), pos.x, pos.y + 0.15, pos.z, 1, 0, 0, 0, 0);
                l.sendParticles(new ShriekParticleOption(4), pos.x, pos.y + 0.65, pos.z, 1, 0, 0, 0, 0);
                l.sendParticles(new ShriekParticleOption(8), pos.x, pos.y + 1.15, pos.z, 1, 0, 0, 0, 0);
                transitionRing(l, pos, 4.8, 28, 0xFFE066, 0xFFFFFF, 1.75f, 0.25);
                helixSpiral(l, pos, 2.8, 1.5, 18, 0xFFB703, 0xFFFDF2, 1.4f);
                l.sendParticles(GOLD_SHARDS, pos.x, pos.y + 1.2, pos.z, 14, 0.9, 0.6, 0.9, 0.08);
            }
            case 2 -> { // Tragedy (D + D)
                transitionRing(l, pos, 5.5, 28, 0xFF1744, 0x2B0514, 1.85f, 0.35);
                transitionRing(l, pos, 2.8, 18, 0xFF6B8B, 0x800F2F, 1.55f, 0.85);
                l.sendParticles(new SculkChargeParticleOptions(0.45f), pos.x, pos.y + 0.9, pos.z, 16, 1.6, 0.5, 1.6, 0.04);
                l.sendParticles(CRIMSON_SHARDS, pos.x, pos.y + 1.0, pos.z, 18, 1.4, 0.6, 1.4, 0.12);
            }
            case 3 -> { // Wordwarden (L + D)
                helixSpiral(l, pos, 2.4, 1.2, 16, 0xFFD166, 0x64DFDF, 1.35f);
                l.sendParticles(ParticleTypes.ENCHANT, pos.x, pos.y + 1.6, pos.z, 26, 1.1, 0.7, 1.1, 0.45);
            }
            default -> { // Pageflight (D + L)
                for (int owl = 0; owl < 3; owl++) {
                    double a = owl * (TAU / 3.0);
                    Vec3 p = pos.add(Math.cos(a) * 2.2, 1.35 + owl * 0.25, Math.sin(a) * 2.2);
                    transitionRing(l, p, 0.85, 8, 0x72EFDD, 0xFFE699, 1.25f, 0.0);
                    l.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 5, 0.25, 0.15, 0.25, 0.03);
                }
            }
        }
    }

    public static void emitFrostBurst(ServerLevel l, Vec3 c, double radius) {
        transitionRing(l, c, radius, 20, 0x70E4FF, 0xF0FCFF, 1.55f, 0.2);
        l.sendParticles(ICE_SHARDS, c.x, c.y + 0.8, c.z, 14, radius * 0.35, 0.5, radius * 0.35, 0.10);
        l.sendParticles(BLUE_ICE_SHARDS, c.x, c.y + 1.1, c.z, 10, radius * 0.3, 0.45, radius * 0.3, 0.08);
        l.sendParticles(ParticleTypes.SNOWFLAKE, c.x, c.y + 1.0, c.z, 16, radius * 0.4, 0.6, radius * 0.4, 0.04);
    }

    public static void emitCitrinePrismatic(ServerLevel l, Vec3 c, double radius) {
        l.sendParticles(AMETHYST_SHARDS, c.x, c.y + 0.9, c.z, 14, radius * 0.35, 0.5, radius * 0.35, 0.09);
        int[] cols = {0xFF5964, 0x38E8FF, 0x52F296, 0xFFE066};
        for (int i = 0; i < 12; i++) {
            double a = i * (TAU / 12.0);
            ParticleOptions colOpt = ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, 0xFF000000 | cols[i % cols.length]);
            l.sendParticles(colOpt, c.x + Math.cos(a) * radius * 0.65, c.y + 0.9, c.z + Math.sin(a) * radius * 0.65, 2, 0.08, 0.15, 0.08, 1.0);
        }
    }

    public static void emitLavosAlchemy(ServerLevel l, Vec3 c, int elemIdx, double radius) {
        int hex = switch (elemIdx) {
            case 0 -> 0x4CE670; // Toxin
            case 1 -> 0x68D8FF; // Cold
            case 2 -> 0x6E7BFF; // Electricity
            default -> 0xFF6E2E; // Heat
        };
        l.sendParticles(ALCHEMICAL_VIAL, c.x, c.y + 0.8, c.z, 12, radius * 0.3, 0.35, radius * 0.3, 0.12);
        transitionRing(l, c, radius, 18, hex, 0xE8FFF5, 1.5f, 0.15);
        ParticleOptions potionSwirl = ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, 0xFF000000 | hex);
        l.sendParticles(potionSwirl, c.x, c.y + 0.6, c.z, 14, radius * 0.4, 0.3, radius * 0.4, 1.0);
    }

    public static void emitGaussMachBoom(ServerLevel l, Vec3 pos, boolean heatImbued, boolean coldImbued) {
        l.sendParticles(new ShriekParticleOption(0), pos.x, pos.y + 0.4, pos.z, 1, 0, 0, 0, 0);
        int from = heatImbued ? 0xFF6B1A : (coldImbued ? 0x64E4FF : 0x38C9FF);
        int to = heatImbued ? 0xFFF099 : 0xFFFFFF;
        transitionRing(l, pos, 3.6, 22, from, to, 1.65f, 0.25);
        l.sendParticles(ParticleTypes.SONIC_BOOM, pos.x, pos.y + 0.9, pos.z, 1, 0, 0, 0, 0);
    }

    public static void emitThermalSunderRing(ServerLevel l, Vec3 pos, int mode, boolean blastCombo) {
        if (blastCombo) {
            l.sendParticles(new ShriekParticleOption(0), pos.x, pos.y + 0.2, pos.z, 1, 0, 0, 0, 0);
            transitionRing(l, pos, 5.8, 28, 0xFF5E1A, 0x64E4FF, 1.9f, 0.25);
            l.sendParticles(ICE_SHARDS, pos.x, pos.y + 0.8, pos.z, 12, 1.8, 0.5, 1.8, 0.12);
        } else if (mode == 2) {
            transitionRing(l, pos, 4.8, 22, 0xFF5500, 0xFFD166, 1.55f, 0.15);
            l.sendParticles(ParticleTypes.FLAME, pos.x, pos.y + 0.25, pos.z, 16, 2.1, 0.15, 2.1, 0.03);
        } else {
            transitionRing(l, pos, 4.8, 22, 0x48CAE4, 0xF0FCFF, 1.55f, 0.15);
            l.sendParticles(ParticleTypes.SNOWFLAKE, pos.x, pos.y + 0.35, pos.z, 16, 2.1, 0.2, 2.1, 0.02);
        }
    }

    public static void emitEidolonPulse(ServerLevel l, Vec3 pos, double radius) {
        l.sendParticles(new SculkChargeParticleOptions(0.32f), pos.x, pos.y + 0.55, pos.z, 10, radius * 0.3, 0.3, radius * 0.3, 0.02);
        transitionRing(l, pos, radius, 18, 0x48F5D4, 0xFF4D6D, 1.45f, 0.2);
    }

    public static void emitWispMoteBloom(ServerLevel l, Vec3 pos) {
        transitionRing(l, pos, 2.4, 15, 0xFF6B6B, 0x5CE6A0, 1.35f, 0.15);
        transitionRing(l, pos, 1.5, 12, 0x57C9FF, 0xFFF3B0, 1.25f, 0.55);
        l.sendParticles(ParticleTypes.CHERRY_LEAVES, pos.x, pos.y + 1.2, pos.z, 8, 0.8, 0.4, 0.8, 0.02);
    }

    public static void emitNovaAntimatterWave(ServerLevel l, Vec3 origin, double radius, boolean speedMode) {
        int c1 = speedMode ? 0xFF758F : 0x9D4EDD;
        int c2 = speedMode ? 0xFFF0F3 : 0x72EFDD;
        int pts = Math.clamp((int) Math.round(radius * 3.5), 14, 42);
        transitionRing(l, origin, radius, pts, c1, c2, 1.6f, 0.35);
    }

    public static void emitSarynContagion(ServerLevel l, Vec3 pos, double radius, boolean miasma) {
        int from = miasma ? 0xE63E9C : 0x4AE66E;
        int to = miasma ? 0x7209B7 : 0xB5E48C;
        transitionRing(l, pos, radius, miasma ? 28 : 16, from, to, miasma ? 1.8f : 1.4f, 0.35);
        l.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR, pos.x, pos.y + 1.1, pos.z, miasma ? 24 : 10, radius * 0.4, 0.6, radius * 0.4, 0.03);
    }

    public static void emitRhinoStomp(ServerLevel l, Vec3 pos, double radius, boolean ironForge) {
        if (ironForge) {
            helixSpiral(l, pos, 2.1, 1.05, 14, 0xFFD166, 0xFFFDF0, 1.45f);
            l.sendParticles(FERRITE_SHARDS, pos.x, pos.y + 1.0, pos.z, 12, 0.45, 0.55, 0.45, 0.06);
        } else {
            transitionRing(l, pos, radius * 0.65, 24, 0xFFB703, 0x6C584C, 1.75f, 0.15);
            l.sendParticles(SEISMIC_RUBBLE, pos.x, pos.y + 0.35, pos.z, 22, radius * 0.42, 0.45, radius * 0.42, 0.12);
            DustParticleOptions stasisAmber = new DustParticleOptions(rgb(0xFFCA3A), 1.55f);
            l.sendParticles(stasisAmber, pos.x, pos.y + 1.35, pos.z, 18, radius * 0.45, 0.65, radius * 0.45, 0.01);
        }
    }

    public static void emitFollieInkSplash(ServerLevel l, Vec3 pos, double radius) {
        transitionRing(l, pos, radius, 18, 0x19122B, 0xB565FF, 1.55f, 0.2);
        l.sendParticles(INK_OBSIDIAN, pos.x, pos.y + 0.8, pos.z, 12, radius * 0.3, 0.45, radius * 0.3, 0.08);
        l.sendParticles(ParticleTypes.SQUID_INK, pos.x, pos.y + 0.7, pos.z, 10, radius * 0.28, 0.35, radius * 0.28, 0.03);
    }
}
