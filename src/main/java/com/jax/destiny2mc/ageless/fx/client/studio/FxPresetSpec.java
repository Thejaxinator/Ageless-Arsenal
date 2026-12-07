package com.jax.destiny2mc.ageless.fx.client.studio;

import com.jax.destiny2mc.ageless.fx.EffectProfile;
import com.jax.destiny2mc.ageless.fx.GunFxArchetype;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class FxPresetSpec {
    public int styleOverride = -1, innerDepthLayers = 4, lifetimeTicks = 6, ribbonBandOverride = -1, secondaryWaveMode = 0;
    public int streamPuffs = 0, impactSparks = 3, smokeCount = 0, shardCount = 0;
    public float globalScale = 1f, tracerOpacity = 1f, ribbonHalfWidth = .024f, endWidthFlare = .5f, boltHeadSize = 0f;
    public float packetLengthMeters = 7.2f, helixAmplitude = .04f, scrollSpeed = .85f, propagationSpeedMps = 165f;
    public float endpointLag = 0f, thermalBuoyancy = 0f, streamPuffSize = .14f, muzzleSize = .08f, sparkSize = .06f, impactRingSize = 0f;
    public boolean continuousStream = false, stretchSparks = true, secondTiltedRing = false, customColors = false;
    public int shadeHex = 0x9e5b1b, colorHex = 0xffbe5c, coreHex = 0xfff9e6;

    public int shadeColor(EffectProfile f) { return customColors ? shadeHex : f.shade; }
    public int bodyColor(EffectProfile f) { return customColors ? colorHex : f.color; }
    public int coreColor(EffectProfile f) { return customColors ? coreHex : f.core; }
    public int resolveRibbonBand(EffectProfile f) { return ribbonBandOverride >= 0 ? ribbonBandOverride : f.ribbonBand(); }

    private void gun(double rw, double ef, double bh, double pl, double ps, int lt, double op, double mz, int sp, double ss, double ir) {
        ribbonHalfWidth = (float) rw; endWidthFlare = (float) ef; boltHeadSize = (float) bh;
        packetLengthMeters = (float) pl; propagationSpeedMps = (float) ps; lifetimeTicks = lt;
        tracerOpacity = (float) op; muzzleSize = (float) mz; impactSparks = sp;
        sparkSize = (float) ss; impactRingSize = (float) ir;
    }

    private void abil(int st, int lt, double op, int pf, int sp, double ss, double ir) {
        styleOverride = st; lifetimeTicks = lt; tracerOpacity = (float) op;
        streamPuffs = pf; impactSparks = sp; sparkSize = (float) ss; impactRingSize = (float) ir;
    }

    public static FxPresetSpec factoryDefault(GunFxArchetype a) {
        FxPresetSpec s = new FxPresetSpec();
        switch (a) {
            case LIGHT_RAPID -> s.gun(.03, .95, .058, 9.2, 96, 7, .9, .095, 4, .066, 0);
            case BURST_PULSE -> { s.gun(.032, .98, .064, 9.5, 102, 7, .94, .105, 4, .072, 0); s.scrollSpeed = 1.25f; }
            case PRECISION_CALIBER -> { s.gun(.036, 1.02, .075, 10.5, 110, 8, 1, .125, 6, .084, .16); s.smokeCount = 1; }
            case BUCKSHOT_SCATTER -> s.gun(.021, .88, .095, 7.4, 135, 7, .92, .135, 3, .065, 0);
            case TRACTOR_PROPULSOR -> s.gun(.0095, .55, 0, 2.4, 112, 4, .8, .145, 4, .06, .44);
            case SNIPER_RAIL -> { s.gun(.034, .88, 0, 0, 225, 10, 1, .155, 8, .095, .32); s.secondaryWaveMode = 1; s.helixAmplitude = .04f; }
            case FUSION_PLASMA -> { s.gun(.024, .92, .09, 5.6, 95, 7, 1, .115, 5, .08, .14); s.streamPuffs = 3; s.streamPuffSize = .08f; }
            case TRACE_LASER -> { s.continuousStream = true; s.gun(.04, 1.08, 0, 0, 115, 6, 1, .125, 5, .08, .2); s.endpointLag = .35f; s.secondaryWaveMode = 1; s.helixAmplitude = .03f; s.scrollSpeed = 1.15f; }
            case MICROWAVE_CHAIN -> { s.continuousStream = true; s.gun(.036, 1.35, 0, 0, 56, 6, 1, .125, 6, .085, .22); s.ribbonBandOverride = 2; s.endpointLag = .66f; s.secondaryWaveMode = 1; s.helixAmplitude = .07f; s.scrollSpeed = 1.45f; s.streamPuffs = 6; s.streamPuffSize = .12f; }
            case FLAME_STREAM -> { s.continuousStream = true; s.gun(.038, 4.2, 0, 0, 25, 7, 1, .105, 5, .08, 0); s.ribbonBandOverride = 1; s.endpointLag = .82f; s.thermalBuoyancy = .42f; s.scrollSpeed = .95f; s.streamPuffs = 18; s.streamPuffSize = .23f; s.smokeCount = 3; }
            case PAYLOAD_MICRO_POP -> { s.globalScale = .62f; s.abil(-1, 8, .88, 3, 5, .068, .34); s.muzzleSize = .14f; s.streamPuffSize = .16f; }
            case ORDNANCE_EXPLOSION -> { s.globalScale = .85f; s.abil(-1, 22, .94, 12, 16, .125, .88); s.muzzleSize = .3f; s.streamPuffSize = .36f; s.secondTiltedRing = true; s.smokeCount = 6; s.shardCount = 7; }
            case ABILITY_SOLAR_SUN -> { s.abil(-1, 28, .96, 14, 12, .1, 1); s.streamPuffSize = .22f; }
            case ABILITY_HEALING_ORB -> s.abil(-1, 30, .92, 0, 12, .095, 1);
            case ABILITY_VOID_VORTEX -> s.abil(-1, 28, .96, 18, 3, .105, 1);
            case ABILITY_PRISMATIC_SINGULARITY -> { s.abil(-1, 28, .96, 14, 3, .1, 0); s.shardCount = 6; }
            case ABILITY_PULSE_SPHERE -> { s.abil(-1, 22, .94, 0, 12, .095, 1); s.ribbonHalfWidth = .032f; }
            case ABILITY_BLAST_SPHERE -> s.abil(-1, 18, .95, 10, 14, .1, 1);
            case ABILITY_SNOW_GLOBE -> { s.abil(3, 34, .86, 0, 3, .092, 1); s.innerDepthLayers = 3; s.ribbonHalfWidth = .028f; s.shardCount = 12; }
            case ABILITY_DUSKFIELD_DOME -> { s.abil(3, 28, .84, 0, 3, .088, 1); s.innerDepthLayers = 3; s.ribbonHalfWidth = .026f; s.shardCount = 10; }
            case ABILITY_HAILFIRE_CYCLONE -> { s.abil(-1, 26, .94, 14, 3, .1, 0); s.shardCount = 10; }
            case ABILITY_STRAND_BOLA -> { s.abil(-1, 24, .95, 0, 12, .095, 0); s.ribbonHalfWidth = .03f; }
            case ABILITY_SANCTUARY_WELL -> s.abil(-1, 28, .86, 0, 16, .088, 1);
            case ABILITY_HARDLIGHT_WALL -> { s.abil(-1, 24, .84, 0, 3, .06, 0); s.ribbonHalfWidth = .032f; }
            case ABILITY_HOPLITE_PHALANX -> { s.abil(1, 16, .95, 0, 10, .06, 0); s.ribbonHalfWidth = .03f; }
            case ABILITY_TESLA_GYRO -> { s.abil(-1, 26, .94, 0, 12, .095, 0); s.ribbonHalfWidth = .03f; }
            case ABILITY_WATER_MAELSTROM -> s.abil(-1, 28, .92, 16, 3, .1, 0);
            case ABILITY_CRYSTAL_GEODE -> { s.abil(-1, 28, .95, 0, 3, .095, 0); s.shardCount = 12; }
            case ABILITY_INKWELL_EFFIGY -> s.abil(-1, 30, .95, 14, 3, .1, 0);
            case ABILITY_HELLFIRE_BRIMSTONE -> s.abil(-1, 28, .94, 16, 14, .105, 0);
            case ABILITY_SENTIENT_VORTEX -> { s.abil(-1, 24, .92, 0, 14, .1, 0); s.ribbonHalfWidth = .036f; }
            case ABILITY_CLEAVE_WAVE -> { s.abil(1, 14, .96, 0, 14, .095, 0); s.ribbonHalfWidth = .062f; }
            case ABILITY_JAVELIN -> { s.abil(1, 12, .96, 0, 3, .06, .55); s.ribbonHalfWidth = .032f; s.boltHeadSize = .18f; }
            case ABILITY_SLIPSTREAM -> { s.abil(-1, 16, .88, 0, 10, .085, 0); s.ribbonHalfWidth = .032f; }
            case ABILITY_DAWN_SANCTUARY -> { s.abil(-1, 32, .95, 12, 18, .098, 1); s.ribbonHalfWidth = .045f; }
            case ABILITY_VOID_AEGIS -> { s.abil(3, 34, .88, 8, 12, .090, 1); s.innerDepthLayers = 4; s.ribbonHalfWidth = .030f; }
            case ABILITY_ORBITING_SOUL -> { s.abil(-1, 26, .95, 8, 10, .085, .65); s.ribbonHalfWidth = .028f; }
            case ABILITY_STRAND_DERVISH -> { s.abil(-1, 28, .96, 12, 14, .092, .85); s.ribbonHalfWidth = .038f; }
            case ABILITY_ARC_METEOR -> { s.abil(-1, 24, .98, 14, 18, .115, 1.15); s.ribbonHalfWidth = .046f; s.secondTiltedRing = true; }
            case ABILITY_PRISM_LASER -> { s.abil(-1, 26, .96, 10, 14, .090, .75); s.ribbonHalfWidth = .034f; }
            case ABILITY_DAGGER_RING -> { s.abil(1, 24, .98, 8, 14, .088, .75); s.ribbonHalfWidth = .036f; }
            case ABILITY_NOCTUA_TOME -> { s.abil(-1, 28, .96, 10, 16, .090, .85); s.ribbonHalfWidth = .040f; }
            case ABILITY_EIDOLON_MACABRE -> { s.abil(-1, 28, .96, 10, 14, .092, .85); s.ribbonHalfWidth = .036f; }
            case ABILITY_SPORE_MIASMA -> { s.abil(-1, 30, .95, 16, 12, .095, .90); s.ribbonHalfWidth = .038f; }
            case ABILITY_REDLINE_RUSH -> { s.abil(-1, 26, .97, 10, 16, .095, .95); s.ribbonHalfWidth = .042f; }
            case ABILITY_ANTIMATTER_WORMHOLE -> { s.abil(-1, 28, .95, 12, 14, .090, .88); s.ribbonHalfWidth = .034f; }
            case TACTICAL_RING -> s.abil(-1, 18, .88, 0, 10, .1, .98);
            case WARP_BLINK -> { s.abil(-1, 18, .9, 12, 3, .06, .95); s.ribbonHalfWidth = .095f; s.streamPuffSize = .2f; }
        }
        return s;
    }
}