package com.jax.destiny2mc.tenno.abilities;

import com.jax.destiny2mc.ageless.fx.EffectProfile;
import com.jax.destiny2mc.ageless.fx.GunFxArchetype;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import static com.jax.destiny2mc.ageless.fx.EffectProfile.*;
import static com.jax.destiny2mc.ageless.fx.GunFxArchetype.*;
import static com.jax.destiny2mc.ageless.fx.VoxelEffects.*;

/**
 * Bespoke volumetric 3D ability shader dispatcher covering all 101 non-Exalted Warframe abilities
 * across all 26 Warframes, paired with WarframeParticleFx parameterized ParticleOptions.
 */
public final class WarframeAbilityFx {
    private WarframeAbilityFx() {}

    private static ResourceLocation zk(ServerPlayer p, String s) {
        return ResourceLocation.fromNamespaceAndPath("destiny2mc", "wf_" + Integer.toUnsignedString(p.getUUID().hashCode(), 16) + "_" + s);
    }

    private static void zp(ServerLevel l, ServerPlayer p, String k, GunFxArchetype a, EffectProfile e, Vec3 o, Vec3 t, double r, int m, int s) {
        abilityZone(l, zk(p, k), p, true, a, e, o, t, (float) r, m, p.getUUID().hashCode() ^ s);
    }

    private static void zf(ServerLevel l, ServerPlayer p, String k, GunFxArchetype a, EffectProfile e, Vec3 c, double r, int m, int s) {
        if (c != null) abilityZone(l, zk(p, k), null, false, a, e, c, c.add(0, 1, 0), (float) r, m, p.getUUID().hashCode() ^ s);
    }

    private static void ae(ServerLevel l, ServerPlayer p, GunFxArchetype a, EffectProfile e, Vec3 o, Vec3 t, double r, double in, int m) {
        abilityEffect(l, p, a, e, o, t, (float) r, (float) in, m);
    }

    public static void onExecuteCast(ServerPlayer p, ServerLevel l, WarframeAbilityState s, WarframeAbilityId a) {
        Vec3 ft = p.position().add(0, .05, 0);
        Vec3 ws = p.position().add(0, .95, 0);
        Vec3 lk = p.getLookAngle().normalize();
        Vec3 ah = ws.add(lk.scale(3.8));
        Vec3 hz = lk.multiply(1, .15, 1);
        Vec3 bh = ft.subtract((hz.lengthSqr() > 1e-4 ? hz.normalize() : new Vec3(0, 0, 1)).scale(2.5));

        switch (a) {
            // 1. Uriel
            case URIEL_INFERNALIS -> zp(l, p, "infernalis", ABILITY_HELLFIRE_BRIMSTONE, SOLAR, ft, bh, 2.5, 1, 101);
            case URIEL_REMEDIUM -> ae(l, p, ABILITY_DAWN_SANCTUARY, SOLAR, ft, ft.add(0, 1, 0), 3.4, 1.35, 0);
            case URIEL_DEMONIUM -> ae(l, p, ABILITY_SOLAR_SUN, SOLAR, ws.add(lk.scale(2.2)), ah, 3.2, 1.25, 0);
            case URIEL_BRIMSTONE -> zf(l, p, "brimstone", ABILITY_HELLFIRE_BRIMSTONE, SOLAR, s.brimstoneCenter() != null ? s.brimstoneCenter() : ft, 5.0, 0, 102);

            // 2. Excalibur
            case EXCALIBUR_SLASH_DASH -> ae(l, p, ABILITY_CLEAVE_WAVE, ETHER, ws.add(lk.scale(.6)), ah, 3.8, 1.25, 0);
            case EXCALIBUR_RADIAL_BLIND -> ae(l, p, ABILITY_DAWN_SANCTUARY, ETHER, ft, ft.add(0, 1, 0), 5.6, 1.4, 0);
            case EXCALIBUR_RADIAL_JAVELIN -> ae(l, p, ABILITY_JAVELIN, ETHER, ft, ft.add(lk.scale(4.0)), 4.6, 1.35, 3);

            // 3. Mag
            case MAG_PULL -> ae(l, p, ABILITY_SENTIENT_VORTEX, MAGNETIC, ws.add(lk.scale(1.6)), ws.add(lk.scale(6.5)), 3.8, 1.15, 3);
            case MAG_MAGNETIZE -> zf(l, p, "magnetize", ABILITY_VOID_AEGIS, MAGNETIC, s.magnetizeCenter() != null ? s.magnetizeCenter() : ah, 4.2, 0, 103);
            case MAG_POLARIZE -> ae(l, p, TACTICAL_RING, MAGNETIC, ft, ft.add(0, 1, 0), 6.4, 1.3, 0);
            case MAG_CRUSH -> ae(l, p, ABILITY_VOID_VORTEX, MAGNETIC, ft, ft.add(0, 1, 0), 5.8, 1.4, 0);

            // 4. Volt
            case VOLT_SHOCK -> ae(l, p, ABILITY_ARC_METEOR, ARC, ws.add(lk.scale(1.5)), ah, 2.8, 1.2, 0);
            case VOLT_SPEED -> zp(l, p, "volt_speed", ABILITY_REDLINE_RUSH, ARC, ft, ft.add(lk.scale(2.8)), 2.2, 0, 105);
            case VOLT_ELECTRIC_SHIELD -> zf(l, p, "volt_shield", ABILITY_HARDLIGHT_WALL, ARC, s.voltShieldPos() != null ? s.voltShieldPos() : ah, 2.3, 0, 104);
            case VOLT_DISCHARGE -> ae(l, p, ABILITY_ARC_METEOR, ARC, ft, ft.add(0, 1, 0), 6.8, 1.5, 0);

            // 5. Nyx
            case NYX_MIND_CONTROL -> ae(l, p, ABILITY_ORBITING_SOUL, SOULFIRE, ah, ah.add(0, 1, 0), 2.4, 1.2, 0);
            case NYX_PSYCHIC_BOLTS -> ae(l, p, ABILITY_CLEAVE_WAVE, SOULFIRE, ws, ah, 3.4, 1.15, 1);
            case NYX_CHAOS -> zf(l, p, "chaos", ABILITY_SENTIENT_VORTEX, SOULFIRE, s.chaosCenter() != null ? s.chaosCenter() : ft, 4.8, 2, 106);
            case NYX_ABSORB -> ae(l, p, ABILITY_VOID_AEGIS, VOID, ft, ft.add(0, 1, 0), 3.6, 1.35, 0);

            // 6. Kullervo (Bespoke 3D Vaenn Daggers)
            case KULLERVO_WRATHFUL_ADVANCE -> ae(l, p, ABILITY_DAGGER_RING, NANITE, ft, ah, 3.4, 1.35, 0);
            case KULLERVO_RECOMPENSE -> ae(l, p, ABILITY_DAGGER_RING, NANITE, ft, ah, 3.8, 1.40, 0);
            case KULLERVO_COLLECTIVE_CURSE -> ae(l, p, ABILITY_DAGGER_RING, NANITE, ws, ah.add(lk.scale(4.0)), 4.2, 1.30, 3);
            case KULLERVO_STORM_OF_UKKO -> zf(l, p, "ukko", ABILITY_DAGGER_RING, NANITE, s.ukkoCenter() != null ? s.ukkoCenter() : ah, 4.6, 2, 107);

            // 7. Voruna
            case VORUNA_SHROUD_OF_DYNAR -> zp(l, p, "voruna", ABILITY_SLIPSTREAM, DARK_ETHER, ft, bh, 2.0, 1, 108);
            case VORUNA_FANGS_OF_RAKSH -> ae(l, p, ABILITY_SPORE_MIASMA, VIRAL, ws, ah, 3.2, 1.25, 0);
            case VORUNA_LYCATH_HUNT -> zp(l, p, "lycath", ABILITY_ORBITING_SOUL, SOLAR, ft, ft.add(0, 1, 0), 2.2, 0, 109);
            case VORUNA_ULFRUN_DESCENT -> ae(l, p, ABILITY_DAGGER_RING, DARK_ETHER, ft, ah, 4.4, 1.45, 0);

            // 8. Valkyr
            case VALKYR_RIP_LINE -> ae(l, p, ABILITY_JAVELIN, SOLAR, ws, ah.add(lk.scale(4.0)), 1.8, 1.15, 0);
            case VALKYR_WARCRY -> ae(l, p, ABILITY_CLEAVE_WAVE, SOLAR, ws, ah, 4.2, 1.25, 4);
            case VALKYR_PARALYSIS -> ae(l, p, ABILITY_PULSE_SPHERE, SOLAR, ft, ft.add(0, 1, 0), 4.2, 1.3, 0);

            // 9. Frost
            case FROST_FREEZE -> ae(l, p, ABILITY_DUSKFIELD_DOME, STASIS, ah, ah.add(0, 1, 0), 2.8, 1.2, 0);
            case FROST_ICE_WAVE -> ae(l, p, ABILITY_CLEAVE_WAVE, STASIS, ft, ft.add(lk.scale(7.0)), 4.2, 1.3, 0);
            case FROST_SNOW_GLOBE -> zf(l, p, "snow_globe", ABILITY_SNOW_GLOBE, STASIS, s.snowGlobeCenter() != null ? s.snowGlobeCenter() : ft, 5.0, 0, 110);
            case FROST_AVALANCHE -> ae(l, p, ABILITY_SNOW_GLOBE, STASIS, ft, ft.add(0, 1, 0), 6.5, 1.5, 1);

            // 10. Follie
            case FOLLIE_INKWELL_MIRAGE -> zf(l, p, "inkwell", ABILITY_INKWELL_EFFIGY, TAKEN, s.inkwellCenter() != null ? s.inkwellCenter() : ah, 3.6, 0, 111);
            case FOLLIE_SHADOWGRAPH -> ae(l, p, ORDNANCE_EXPLOSION, TAKEN, ah, ah.add(0, 1, 0), 4.2, 1.35, 0);
            case FOLLIE_SELF_PORTRAIT -> zp(l, p, "portrait", ABILITY_INKWELL_EFFIGY, TAKEN, ft, ft.add(0, 1, 0), 2.4, 0, 123);
            case FOLLIE_PLEIN_AIR -> ae(l, p, ABILITY_INKWELL_EFFIGY, TAKEN, ft, ft.add(0, 1, 0), 5.6, 1.45, 0);

            // 11. Citrine
            case CITRINE_FRACTURED_BLAST -> ae(l, p, ABILITY_CRYSTAL_GEODE, VIRAL, ft.add(lk.scale(1.0)), ft.add(lk.scale(4.5)), 3.2, 1.25, 1);
            case CITRINE_PRESERVING_SHELL -> ae(l, p, ABILITY_CRYSTAL_GEODE, SOLAR, ft, ft.add(0, 1, 0), 3.0, 1.25, 0);
            case CITRINE_PRISMATIC_GEM -> zf(l, p, "prismatic_gem", ABILITY_CRYSTAL_GEODE, VIRAL, s.prismaticGemCenter() != null ? s.prismaticGemCenter() : ah, 3.8, 0, 112);
            case CITRINE_CRYSTALLIZE -> ae(l, p, ABILITY_CRYSTAL_GEODE, NANITE, ft.add(lk.scale(1.2)), ft.add(lk.scale(5.5)), 3.8, 1.35, 1);

            // 12. Styanax
            case STYANAX_AXIOS_JAVELIN -> ae(l, p, ABILITY_JAVELIN, ETHER, ws, ah.add(lk.scale(5.0)), 2.8, 1.25, 0);
            case STYANAX_THARROS_STRIKE -> ae(l, p, ABILITY_HOPLITE_PHALANX, ETHER, ft.add(lk.scale(.8)), ft.add(lk.scale(4.5)), 3.4, 1.2, 0);
            case STYANAX_RALLY_POINT -> zp(l, p, "rally_pt", ABILITY_SANCTUARY_WELL, ETHER, ft, ft.add(0, 1, 0), 3.2, 1, 114);
            case STYANAX_FINAL_STAND -> zp(l, p, "final_stand", ABILITY_JAVELIN, SOLAR, ft, ft.add(lk.scale(3)), 2.8, 3, 115);

            // 13. Gyre
            case GYRE_ARCSPHERE -> zf(l, p, "arcsphere", ABILITY_PULSE_SPHERE, ARC, s.arcsphereCenter() != null ? s.arcsphereCenter() : ah, 3.6, 0, 124);
            case GYRE_COIL_HORIZON -> zf(l, p, "coil_horizon", ABILITY_TESLA_GYRO, ARC, s.coilHorizonCenter() != null ? s.coilHorizonCenter() : ah, 3.6, 0, 116);
            case GYRE_CATHODE_GRACE -> ae(l, p, ABILITY_TESLA_GYRO, ARC, ft, ft.add(0, 1, 0), 3.0, 1.2, 1);
            case GYRE_ROTORSWELL -> zp(l, p, "rotorswell", ABILITY_TESLA_GYRO, ARC, ft, ft.add(0, 1, 0), 3.6, 1, 117);

            // 14. Caliban
            case CALIBAN_RAZOR_GYRE -> zp(l, p, "razor_gyre", ABILITY_SENTIENT_VORTEX, RESONANCE, ft, ah, 3.4, 0, 119);
            case CALIBAN_SENTIENT_WRATH -> ae(l, p, ABILITY_EIDOLON_MACABRE, ETHER, ft, ah, 4.6, 1.35, 1);
            case CALIBAN_LETHAL_PROGENY -> zf(l, p, "progeny", ABILITY_EIDOLON_MACABRE, RESONANCE, s.progenyCenter() != null ? s.progenyCenter() : ah, 2.8, 1, 125);
            case CALIBAN_FUSION_STRIKE -> ae(l, p, ABILITY_EIDOLON_MACABRE, RESONANCE, ws, ah.add(lk.scale(6.0)), 5.0, 1.45, 0);

            // 15. Yareli
            case YARELI_SEA_SNARES -> ae(l, p, ABILITY_WATER_MAELSTROM, ETHER, ws.add(lk.scale(2.0)), ah, 3.0, 1.2, 0);
            case YARELI_MERULINA_DASH -> ae(l, p, ABILITY_SLIPSTREAM, ETHER, ft, bh, 2.8, 1.25, 2);
            case YARELI_AQUABLADES -> zp(l, p, "aquablades", ABILITY_WATER_MAELSTROM, ETHER, ft, ft.add(0, 1, 0), 2.8, 1, 120);
            case YARELI_RIPTIDE -> zf(l, p, "riptide", ABILITY_WATER_MAELSTROM, ETHER, s.riptideCenter() != null ? s.riptideCenter() : ah, 4.0, 0, 121);

            // 16. Lavos
            case LAVOS_OPHIDIAN_BITE -> ae(l, p, ABILITY_SPORE_MIASMA, CORROSIVE, ws, ah, 3.4, 1.25, 0);
            case LAVOS_VIAL_RUSH -> ae(l, p, ABILITY_SLIPSTREAM, STASIS, ft, bh, 3.0, 1.35, 2);
            case LAVOS_TRANSMUTATION_PROBE -> ae(l, p, ABILITY_TESLA_GYRO, ARC, ah, ah.add(0, 1, 0), 3.2, 1.2, 0);
            case LAVOS_CATALYZE -> ae(l, p, ABILITY_HELLFIRE_BRIMSTONE, GAS, ft, ft.add(0, 1, 0), 5.4, 1.4, 2);

            // 17. Wukong
            case WUKONG_CELESTIAL_TWIN -> {
                Vec3 tp = s.twinPos() != null ? s.twinPos() : ft;
                zf(l, p, "twin", ABILITY_EIDOLON_MACABRE, SOLAR, tp, 2.2, 2, 130);
            }
            case WUKONG_CLOUD_WALKER -> zp(l, p, "cloud", ABILITY_SLIPSTREAM, ETHER, ft, bh, 2.8, 0, 131);
            case WUKONG_DEFY -> ae(l, p, ABILITY_DAWN_SANCTUARY, SOLAR, ft, ft.add(0, 1, 0), 3.8, 1.40, 0);

            // 18. Gauss (Bespoke Supersonic Cones, Sunder Rings & Redline Tachometer)
            case GAUSS_MACH_RUSH -> ae(l, p, ABILITY_REDLINE_RUSH, ARC, ft, ah.add(lk.scale(3.0)), 3.6, 1.40, 0);
            case GAUSS_KINETIC_PLATING -> ae(l, p, ABILITY_REDLINE_RUSH, ARC, ft, ft.add(0, 1, 0), 2.6, 1.25, 1);
            case GAUSS_THERMAL_SUNDER -> {
                boolean heat = p.isShiftKeyDown();
                ae(l, p, ABILITY_REDLINE_RUSH, heat ? SOLAR : STASIS, ft, ft.add(0, 1, 0), 4.8, 1.40, 2);
            }
            case GAUSS_REDLINE -> zp(l, p, "redline", ABILITY_REDLINE_RUSH, ARC, ft, ft.add(0, 1, 0), 3.2, 1, 132);

            // 19. Revenant (Bespoke Eidolon Pillars & 5-Beam Danse Macabre)
            case REVENANT_ENTHRALL -> ae(l, p, ABILITY_EIDOLON_MACABRE, ETHER, ah, ah.add(0, 1, 0), 2.4, 1.25, 1);
            case REVENANT_MESMER_SKIN -> ae(l, p, ABILITY_VOID_AEGIS, ETHER, ft, ft.add(0, 1, 0), 3.0, 1.3, 0);
            case REVENANT_REAVE -> ae(l, p, ABILITY_REDLINE_RUSH, ETHER, ft, ah.add(lk.scale(4.0)), 3.2, 1.35, 0);
            case REVENANT_DANSE_MACABRE -> zp(l, p, "danse", ABILITY_EIDOLON_MACABRE, RESONANCE, ft, ft.add(0, 1, 0), 5.6, 0, 133);

            // 20. Wisp (Bespoke 3-Petal Reservoir Pod & Sol Gate)
            case WISP_RESERVOIRS -> zf(l, p, "reservoir", ABILITY_ANTIMATTER_WORMHOLE, SOLAR, s.reservoirPos() != null ? s.reservoirPos() : ft, 3.0, 3, 139);
            case WISP_WIL_O_WISP -> ae(l, p, ABILITY_ORBITING_SOUL, SOLAR, ft, ah, 2.2, 1.25, 0);
            case WISP_BREACH_SURGE -> ae(l, p, ABILITY_SOLAR_SUN, RADIATION, ft, ft.add(0, 1, 0), 5.4, 1.4, 0);
            case WISP_SOL_GATE -> zp(l, p, "sol_gate", ABILITY_PRISM_LASER, SOLAR, ws, ah.add(lk.scale(8.0)), 4.8, 1, 134);

            // 21. Nova (Bespoke Keplerian Null Stars, Steerable Antimatter Orb, Wormhole Gate & Molecular Prime Wave)
            case NOVA_NULL_STAR -> zp(l, p, "null_star", ABILITY_ANTIMATTER_WORMHOLE, VOID, ft, ft.add(0, 1, 0), 2.4, 0, 141);
            case NOVA_ANTIMATTER_DROP -> zf(l, p, "am_drop", ABILITY_ANTIMATTER_WORMHOLE, VOID, s.antimatterPos() != null ? s.antimatterPos() : ah, 1.6, 1, 142);
            case NOVA_WORMHOLE -> {
                Vec3 ent = s.wormholeEntry() != null ? s.wormholeEntry() : ft;
                Vec3 ext = s.wormholeExit() != null ? s.wormholeExit() : ah.add(lk.scale(8.0));
                abilityZone(l, zk(p, "wormhole"), null, false, ABILITY_ANTIMATTER_WORMHOLE, VOID, ent, ext, 2.4f, 2, 143);
            }
            case NOVA_MOLECULAR_PRIME -> ae(l, p, ABILITY_ANTIMATTER_WORMHOLE, VOID, ft, ft.add(0, 1, 0), 7.5, 1.55, 3);

            // 22. Saryn (Bespoke Pustule Spores, Standing Molt Effigy & Dual-Layer Viral Miasma)
            case SARYN_SPORES -> ae(l, p, ABILITY_SPORE_MIASMA, CORROSIVE, ws, ah, 2.8, 1.25, 0);
            case SARYN_MOLT -> zf(l, p, "molt", ABILITY_SPORE_MIASMA, CORROSIVE, s.moltCenter() != null ? s.moltCenter() : ft, 2.6, 1, 144);
            case SARYN_TOXIC_LASH -> ae(l, p, ABILITY_CLEAVE_WAVE, CORROSIVE, ws, ah, 3.4, 1.25, 0);
            case SARYN_MIASMA -> zp(l, p, "miasma", ABILITY_SPORE_MIASMA, VIRAL, ft, ft.add(0, 1, 0), 6.8, 2, 145);

            // 23. Dante (Bespoke 3D Open Noctua Tome, Crimson X-Slashes, Shoulder Wordwarden & 3 Flapping Paragrimm Owls!)
            case DANTE_LIGHT_VERSE -> ae(l, p, ABILITY_NOCTUA_TOME, SOLAR, ft, ah, 3.8, 1.35, 0);
            case DANTE_DARK_VERSE -> ae(l, p, ABILITY_NOCTUA_TOME, NANITE, ft, ah, 4.2, 1.40, 1);
            case DANTE_WORDWARDEN -> zp(l, p, "wordwarden", ABILITY_NOCTUA_TOME, SOLAR, ft, ft.add(lk.scale(2.0)), 2.0, 2, 135);
            case DANTE_FINAL_VERSE -> {
                int fk = s.lastFinalVerseKind();
                if (fk == 1) ae(l, p, ABILITY_NOCTUA_TOME, SOLAR, ft, ah, 6.0, 1.55, 0); // Triumph
                else if (fk == 2) ae(l, p, ABILITY_NOCTUA_TOME, NANITE, ft, ah, 6.2, 1.60, 1); // Tragedy
                else if (fk == 3) zp(l, p, "wordwarden", ABILITY_NOCTUA_TOME, SOLAR, ft, ft.add(lk.scale(2.0)), 2.2, 2, 135); // Wordwarden
                else zp(l, p, "pageflight", ABILITY_NOCTUA_TOME, ETHER, ft, ft.add(0, 1, 0), 4.6, 3, 146); // Pageflight Owls
            }

            // 24. Protea
            case PROTEA_GRENADE_FAN -> ae(l, p, ABILITY_DAGGER_RING, ARC, ah, ah.add(0, 1, 0), 3.4, 1.25, 0);
            case PROTEA_BLAZE_ARTILLERY -> zf(l, p, "blaze", ABILITY_ORBITING_SOUL, SOLAR, s.blazeArtilleryCenter() != null ? s.blazeArtilleryCenter() : ah, 2.4, 0, 136);
            case PROTEA_DISPENSARY -> zf(l, p, "dispensary", ABILITY_SANCTUARY_WELL, SOLAR, s.dispensaryCenter() != null ? s.dispensaryCenter() : ft, 2.8, 0, 137);
            case PROTEA_TEMPORAL_ANCHOR -> ae(l, p, ABILITY_PRISMATIC_SINGULARITY, VOID, ft, ft.add(0, 1, 0), 4.8, 1.4, 0);

            // 25. Rhino (Bespoke Charge Cone, Ferrite Forge & Suspended Stomp Boulders)
            case RHINO_CHARGE -> ae(l, p, ABILITY_REDLINE_RUSH, BLAST, ft, ah.add(lk.scale(3.0)), 3.4, 1.35, 0);
            case RHINO_IRON_SKIN -> ae(l, p, ABILITY_CRYSTAL_GEODE, SOLAR, ft, ft.add(0, 1, 0), 3.2, 1.35, 0);
            case RHINO_ROAR -> ae(l, p, ABILITY_DAWN_SANCTUARY, SOLAR, ft, ft.add(0, 1, 0), 5.2, 1.4, 0);
            case RHINO_STOMP -> ae(l, p, ABILITY_REDLINE_RUSH, BLAST, ft, ft.add(0, 1, 0), 6.8, 1.55, 3);

            // 26. Mirage (Bespoke 4 Flanking Hologram Clones, Jewel Traps & Roaming Prism)
            case MIRAGE_HALL_OF_MIRRORS -> zp(l, p, "mirrors", ABILITY_EIDOLON_MACABRE, RESONANCE, ft, ft.add(lk.scale(2.0)), 3.0, 2, 147);
            case MIRAGE_SLEIGHT_OF_HAND -> ae(l, p, ABILITY_EIDOLON_MACABRE, RESONANCE, ft, ft.add(0, 1, 0), 4.6, 1.35, 3);
            case MIRAGE_ECLIPSE -> ae(l, p, ABILITY_DAWN_SANCTUARY, p.isShiftKeyDown() ? STASIS : SOLAR, ft, ft.add(0, 1, 0), 3.4, 1.3, 0);
            case MIRAGE_PRISM -> zf(l, p, "prism", ABILITY_PRISM_LASER, RESONANCE, s.prismCenter() != null ? s.prismCenter() : ah, 4.8, 0, 138);
        }
    }

    public static void onTickActiveEffects(ServerPlayer p, ServerLevel l, WarframeAbilityState s) {
        int tk = p.tickCount;
        Vec3 ft = p.position().add(0, .05, 0);
        Vec3 lk = p.getLookAngle().normalize();
        Vec3 hz = lk.multiply(1, .15, 1);
        Vec3 bh = ft.subtract((hz.lengthSqr() > 1e-4 ? hz.normalize() : new Vec3(0, 0, 1)).scale(2.2));

        // Kullervo Recompense inward self-stab 3D dagger visual while rebound queue is active
        if (s.recompenseSelfStabs() > 0 && tk % 3 == 0) {
            ae(l, p, ABILITY_DAGGER_RING, NANITE, ft, ft.add(0, 1.1, 0), 2.2, 1.35, 1);
        }

        if (tk % 4 == 0) {
            if (s.infernalisTicks() > 0) zp(l, p, "infernalis", ABILITY_HELLFIRE_BRIMSTONE, SOLAR, ft, bh, 2.4, 1, 101);
            if (s.brimstoneTicks() > 0) zf(l, p, "brimstone", ABILITY_HELLFIRE_BRIMSTONE, SOLAR, s.brimstoneCenter(), 4.8, 0, 102);
            if (s.magnetizeTicks() > 0) zf(l, p, "magnetize", ABILITY_VOID_AEGIS, MAGNETIC, s.magnetizeCenter(), 4.2, 0, 103);
            if (s.voltSpeedTicks() > 0) zp(l, p, "volt_speed", ABILITY_REDLINE_RUSH, ARC, ft, ft.add(lk.scale(2.8)), 2.2, 0, 105);
            if (s.voltShieldTicks() > 0 && s.voltShieldPos() != null && s.voltShieldDir() != null) {
                abilityZone(l, zk(p, "volt_shield"), null, false, ABILITY_HARDLIGHT_WALL, ARC, s.voltShieldPos(), s.voltShieldPos().add(s.voltShieldDir()), 2.3f, 0, 104);
            }
            if (s.chaosTicks() > 0) zf(l, p, "chaos", ABILITY_SENTIENT_VORTEX, SOULFIRE, s.chaosCenter(), 4.8, 2, 106);
            if (s.absorbTicks() > 0) zp(l, p, "absorb", ABILITY_VOID_AEGIS, VOID, ft, ft.add(0, 1, 0), 3.0, 0, 140);
            if (s.ukkoTicks() > 0) zf(l, p, "ukko", ABILITY_DAGGER_RING, NANITE, s.ukkoCenter(), 4.6, 2, 107);
            if (s.shroudTicks() > 0) zp(l, p, "voruna", ABILITY_SLIPSTREAM, DARK_ETHER, ft, bh, 2.0, 1, 108);
            if (s.snowGlobeTicks() > 0) zf(l, p, "snow_globe", ABILITY_SNOW_GLOBE, STASIS, s.snowGlobeCenter(), 5.0, 0, 110);
            if (s.inkwellTicks() > 0) zf(l, p, "inkwell", ABILITY_INKWELL_EFFIGY, TAKEN, s.inkwellCenter(), 3.6, 0, 111);
            if (s.prismaticGemTicks() > 0) zf(l, p, "prismatic_gem", ABILITY_CRYSTAL_GEODE, VIRAL, s.prismaticGemCenter(), 3.8, 0, 112);
            if (s.finalStandTicks() > 0) zp(l, p, "final_stand", ABILITY_JAVELIN, SOLAR, ft, ft.add(lk.scale(3)), 2.8, 3, 115);
            if (s.arcsphereTicks() > 0) zf(l, p, "arcsphere", ABILITY_PULSE_SPHERE, ARC, s.arcsphereCenter(), 3.6, 0, 124);
            if (s.coilHorizonTicks() > 0) zf(l, p, "coil_horizon", ABILITY_TESLA_GYRO, ARC, s.coilHorizonCenter(), 3.6, 0, 116);
            if (s.rotorswellTicks() > 0) zp(l, p, "rotorswell", ABILITY_TESLA_GYRO, ARC, ft, ft.add(0, 1, 0), 3.6, 1, 117);
            if (s.razorGyreTicks() > 0) zp(l, p, "razor_gyre", ABILITY_SENTIENT_VORTEX, RESONANCE, ft, ft.add(lk.scale(3)), 3.4, 0, 119);
            if (s.progenyTicks() > 0) zf(l, p, "progeny", ABILITY_EIDOLON_MACABRE, RESONANCE, s.progenyCenter(), 2.8, 1, 125);
            if (s.aquabladesTicks() > 0) zp(l, p, "aquablades", ABILITY_WATER_MAELSTROM, ETHER, ft, ft.add(0, 1, 0), 2.8, 1, 120);
            if (s.riptideTicks() > 0) zf(l, p, "riptide", ABILITY_WATER_MAELSTROM, ETHER, s.riptideCenter(), 4.0, 0, 121);
            if (s.vialPoolTicks() > 0) zf(l, p, "vial_pool", ABILITY_SLIPSTREAM, CORROSIVE, s.vialPoolCenter(), 3.0, 2, 122);

            if (s.celestialTwinTicks() > 0 && s.twinPos() != null) zf(l, p, "twin", ABILITY_EIDOLON_MACABRE, SOLAR, s.twinPos(), 1.8, 2, 130);
            if (s.cloudWalkerTicks() > 0) zp(l, p, "cloud", ABILITY_SLIPSTREAM, ETHER, ft, bh, 2.8, 0, 131);
            if (s.sunderTicks() > 0 && s.sunderCenter() != null) {
                zf(l, p, "sunder", ABILITY_REDLINE_RUSH, s.sunderMode() == 2 ? SOLAR : STASIS, s.sunderCenter(), 4.8, 2, 150);
            }
            if (s.redlineTicks() > 0) zp(l, p, "redline", ABILITY_REDLINE_RUSH, ARC, ft, ft.add(0, 1, 0), 3.2, 1, 132);
            if (!s.thrallPillars().isEmpty()) {
                int idx = 0;
                for (WarframeAbilityState.TimedPoint tp : s.thrallPillars()) {
                    zf(l, p, "pillar_" + (idx++), ABILITY_EIDOLON_MACABRE, ETHER, tp.pos, 2.6, 1, 160 + idx);
                }
            }
            if (s.danseMacabreTicks() > 0) zp(l, p, "danse", ABILITY_EIDOLON_MACABRE, RESONANCE, ft, ft.add(0, 1, 0), 5.6, 0, 133);
            if (s.reservoirTicks() > 0 && s.reservoirPos() != null) zf(l, p, "reservoir", ABILITY_ANTIMATTER_WORMHOLE, SOLAR, s.reservoirPos(), 3.0, 3, 139);
            if (s.wilOWispTicks() > 0 && s.wilOWispPos() != null) zf(l, p, "wil_decoy", ABILITY_ORBITING_SOUL, SOLAR, s.wilOWispPos(), 1.8, 0, 151);
            if (s.solGateTicks() > 0) zp(l, p, "sol_gate", ABILITY_PRISM_LASER, SOLAR, p.position().add(0, 1.0, 0), p.position().add(0, 1.0, 0).add(lk.scale(8.0)), 4.8, 1, 134);

            if (s.nullStarCharges() > 0) zp(l, p, "null_star", ABILITY_ANTIMATTER_WORMHOLE, VOID, ft, ft.add(0, 1, 0), 2.2, 0, 141);
            if (s.antimatterTicks() > 0 && s.antimatterPos() != null) zf(l, p, "am_drop", ABILITY_ANTIMATTER_WORMHOLE, VOID, s.antimatterPos(), 1.6, 1, 142);
            if (s.wormholeTicks() > 0 && s.wormholeEntry() != null && s.wormholeExit() != null) {
                abilityZone(l, zk(p, "wormhole"), null, false, ABILITY_ANTIMATTER_WORMHOLE, VOID, s.wormholeEntry(), s.wormholeExit(), 2.4f, 2, 143);
            }
            if (s.molPrimeTicks() > 0 && s.molPrimeOrigin() != null) {
                zf(l, p, "mol_prime", ABILITY_ANTIMATTER_WORMHOLE, VOID, s.molPrimeOrigin(), Math.max(2.5, s.molPrimeRadius() * 0.55), 3, 152);
            }
            if (s.moltTicks() > 0 && s.moltCenter() != null) zf(l, p, "molt", ABILITY_SPORE_MIASMA, CORROSIVE, s.moltCenter(), 2.6, 1, 144);
            if (s.miasmaTicks() > 0) zp(l, p, "miasma", ABILITY_SPORE_MIASMA, VIRAL, ft, ft.add(0, 1, 0), 6.8, 2, 145);

            if (s.wordwardenTicks() > 0) zp(l, p, "wordwarden", ABILITY_NOCTUA_TOME, SOLAR, ft, ft.add(lk.scale(2.0)), 2.0, 2, 135);
            if (s.pageflightTicks() > 0) zp(l, p, "pageflight", ABILITY_NOCTUA_TOME, ETHER, ft, ft.add(0, 1, 0), 4.6, 3, 146);

            if (!s.shrapnelVortexes().isEmpty()) {
                int idx = 0;
                for (WarframeAbilityState.TimedPoint sv : s.shrapnelVortexes()) {
                    zf(l, p, "shrapnel_" + (idx++), ABILITY_DAGGER_RING, ARC, sv.pos, 2.8, 0, 170 + idx);
                }
            }
            if (s.shieldSatelliteTicks() > 0) zp(l, p, "satellites", ABILITY_ORBITING_SOUL, ARC, ft, ft.add(0, 1, 0), 2.2, 0, 175);
            if (s.blazeArtilleryTicks() > 0) zf(l, p, "blaze", ABILITY_ORBITING_SOUL, SOLAR, s.blazeArtilleryCenter(), 2.4, 0, 136);
            if (s.dispensaryTicks() > 0) zf(l, p, "dispensary", ABILITY_SANCTUARY_WELL, SOLAR, s.dispensaryCenter(), 2.8, 0, 137);
            if (s.ironSkinForgeTicks() > 0) zp(l, p, "iron_forge", ABILITY_CRYSTAL_GEODE, SOLAR, ft, ft.add(0, 1, 0), 2.6, 0, 176);
            if (s.hallOfMirrorsTicks() > 0) zp(l, p, "mirrors", ABILITY_EIDOLON_MACABRE, RESONANCE, ft, ft.add(lk.scale(2.0)), 3.0, 2, 147);
            if (!s.sleightJewels().isEmpty()) {
                int idx = 0;
                for (WarframeAbilityState.TimedPoint jw : s.sleightJewels()) {
                    zf(l, p, "jewel_" + (idx++), ABILITY_EIDOLON_MACABRE, RESONANCE, jw.pos, 1.6, 3, 180 + idx);
                }
            }
            if (s.prismTicks() > 0) zf(l, p, "prism", ABILITY_PRISM_LASER, RESONANCE, s.prismCenter(), 4.8, 0, 138);
        }

        if (s.snowGlobeTicks() == 1 && s.snowGlobeCenter() != null)
            ae(l, p, ABILITY_SNOW_GLOBE, STASIS, s.snowGlobeCenter(), s.snowGlobeCenter().add(0, 1, 0), 5, 1.25, 1);
        if (s.inkwellTicks() == 1 && s.inkwellCenter() != null)
            ae(l, p, ABILITY_INKWELL_EFFIGY, TAKEN, s.inkwellCenter(), s.inkwellCenter().add(0, 1, 0), 3.8, 1.15, 1);
        if (s.riptideTicks() == 1 && s.riptideCenter() != null)
            ae(l, p, ABILITY_BLAST_SPHERE, STASIS, s.riptideCenter(), s.riptideCenter().add(0, 1, 0), 4.2, 1.25, 0);
        if (s.coilHorizonTicks() == 1 && s.coilHorizonCenter() != null)
            ae(l, p, ABILITY_BLAST_SPHERE, ARC, s.coilHorizonCenter(), s.coilHorizonCenter().add(0, 1, 0), 4.0, 1.15, 0);
    }
}