package com.jax.destiny2mc.ageless.fx;

import com.jax.destiny2mc.item.DestinyGunItem;
import com.jax.destiny2mc.tenno.TennoGunItem;
import com.jax.destiny2mc.tenno.TennoGunSpec;
import com.jax.destiny2mc.weapon.WeaponSpec;
import java.util.Locale;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import static com.jax.destiny2mc.ageless.fx.EffectProfile.*;

public enum GunFxArchetype {
    LIGHT_RAPID("fx_light_rapid"),
    BURST_PULSE("fx_burst_pulse"),
    PRECISION_CALIBER("fx_precision_caliber"),
    BUCKSHOT_SCATTER("fx_buckshot_scatter"),
    TRACTOR_PROPULSOR("fx_tractor_propulsor"),
    SNIPER_RAIL("fx_sniper_rail"),
    FUSION_PLASMA("fx_fusion_plasma"),
    TRACE_LASER("fx_trace_laser"),
    MICROWAVE_CHAIN("fx_microwave_chain"),
    FLAME_STREAM("fx_flame_stream"),
    PAYLOAD_MICRO_POP("fx_payload_pop"),
    ORDNANCE_EXPLOSION("ordnance_explosion"),
    ABILITY_SOLAR_SUN("fx_ability_solar_sun"),
    ABILITY_HEALING_ORB("fx_ability_healing_orb"),
    ABILITY_VOID_VORTEX("fx_ability_vortex"),
    ABILITY_PRISMATIC_SINGULARITY("fx_ability_prismatic_singularity"),
    ABILITY_PULSE_SPHERE("fx_ability_arc_storm"),
    ABILITY_BLAST_SPHERE("fx_ability_blast_sphere"),
    ABILITY_SNOW_GLOBE("fx_ability_snow_globe"),
    ABILITY_DUSKFIELD_DOME("fx_ability_cryo_nova"),
    ABILITY_HAILFIRE_CYCLONE("fx_ability_hailfire_cyclone"),
    ABILITY_STRAND_BOLA("fx_ability_strand_weave"),
    ABILITY_SANCTUARY_WELL("fx_ability_sanctuary"),
    ABILITY_HARDLIGHT_WALL("fx_ability_barricade"),
    ABILITY_HOPLITE_PHALANX("fx_ability_hoplite_phalanx"),
    ABILITY_TESLA_GYRO("fx_ability_tesla_gyro"),
    ABILITY_WATER_MAELSTROM("fx_ability_water_maelstrom"),
    ABILITY_CRYSTAL_GEODE("fx_ability_crystal_geode"),
    ABILITY_INKWELL_EFFIGY("fx_ability_inkwell_effigy"),
    ABILITY_HELLFIRE_BRIMSTONE("fx_ability_sunspot"),
    ABILITY_SENTIENT_VORTEX("fx_ability_sentient_vortex"),
    ABILITY_CLEAVE_WAVE("fx_ability_cleave"),
    ABILITY_JAVELIN("fx_ability_javelin"),
    ABILITY_SLIPSTREAM("fx_ability_slipstream"),
    ABILITY_DAWN_SANCTUARY("fx_ability_dawn_sanctuary"),
    ABILITY_VOID_AEGIS("fx_ability_void_aegis"),
    ABILITY_ORBITING_SOUL("fx_ability_orbiting_soul"),
    ABILITY_STRAND_DERVISH("fx_ability_strand_dervish"),
    ABILITY_ARC_METEOR("fx_ability_arc_meteor"),
    ABILITY_PRISM_LASER("fx_ability_prism_laser"),
    ABILITY_DAGGER_RING("fx_ability_dagger_ring"),
    ABILITY_NOCTUA_TOME("fx_ability_noctua_tome"),
    ABILITY_EIDOLON_MACABRE("fx_ability_eidolon_macabre"),
    ABILITY_SPORE_MIASMA("fx_ability_spore_miasma"),
    ABILITY_REDLINE_RUSH("fx_ability_redline_rush"),
    ABILITY_ANTIMATTER_WORMHOLE("fx_ability_antimatter_wormhole"),
    TACTICAL_RING("tactical_ring"),
    WARP_BLINK("warp_blink_in");

    private final String key;
    private final ResourceLocation effekId;

    GunFxArchetype(String key) {
        this.key = key;
        this.effekId = ResourceLocation.fromNamespaceAndPath("destiny2mc", key);
    }

    public String key() { return key; }
    public ResourceLocation effekId() { return effekId; }

    public boolean isContinuousStream() {
        return this == TRACE_LASER || this == MICROWAVE_CHAIN || this == FLAME_STREAM;
    }

    public boolean isAbilityArchetype() {
        return name().startsWith("ABILITY_");
    }

    public boolean isPointOrAreaEffect() {
        return ordinal() >= 10
                && this != ABILITY_HARDLIGHT_WALL
                && this != ABILITY_HOPLITE_PHALANX
                && this != ABILITY_CLEAVE_WAVE
                && this != ABILITY_JAVELIN;
    }

    public static @Nullable GunFxArchetype byEffekId(ResourceLocation id) {
        if (id == null) return null;
        for (GunFxArchetype e : values()) {
            if (e.effekId.equals(id)) return e;
        }
        return null;
    }

    public static GunFxArchetype fromDestinySpec(@Nullable WeaponSpec spec) {
        if (spec == null) return LIGHT_RAPID;
        String a = spec.frameLabel != null ? spec.frameLabel.toLowerCase(Locale.ROOT) : "";
        String id = spec.id != null ? spec.id.toLowerCase(Locale.ROOT) : "";
        if ("tractor_cannon".equals(id)) return TRACTOR_PROPULSOR;
        if ("taken_shrapnel_launcher".equals(id) || "scorn_crossbow".equals(id)) return BUCKSHOT_SCATTER;
        if (spec.archetype == 6 || a.contains("trace")) return TRACE_LASER;
        if (spec.archetype == 7 || spec.archetype == 8 || a.contains("rocket") || a.contains("grenade")) return ORDNANCE_EXPLOSION;
        if (spec.archetype == 2 || spec.archetype == 5 || a.contains("sniper") || a.contains("linear")) return SNIPER_RAIL;
        if (spec.archetype == 4 || a.contains("fusion")) return FUSION_PLASMA;
        if (spec.archetype == 3 || spec.pellets >= 3) {
            if (id.contains("chaperone") || a.contains("slug")) return PRECISION_CALIBER;
            return BUCKSHOT_SCATTER;
        }
        if (spec.burstCount >= 2 || a.contains("pulse")) return BURST_PULSE;
        if (spec.archetype == 1 || spec.archetype == 9 || a.contains("hand cannon") || a.contains("scout") || a.contains("bow")) {
            return PRECISION_CALIBER;
        }
        return LIGHT_RAPID;
    }

    public static GunFxArchetype fromTennoSpec(@Nullable TennoGunSpec spec) {
        if (spec == null) return LIGHT_RAPID;
        return switch (spec.family) {
            case FLAME -> FLAME_STREAM;
            case MICROWAVE, AMPREX, PHANTASMA -> MICROWAVE_CHAIN;
            case BRAKK, CEDO, BUBONICO, STRUN -> BUCKSHOT_SCATTER;
            case PERIGALE -> SNIPER_RAIL;
            case BURST, AKSONDOL -> BURST_PULSE;
            case VESPER, CANTARE, BOW, KUNAI, EPITAPH -> PRECISION_CALIBER;
            case TORID -> ORDNANCE_EXPLOSION;
            default -> LIGHT_RAPID;
        };
    }

    public static GunFxArchetype fromHeldStack(ItemStack b) {
        if (b == null || b.isEmpty()) return LIGHT_RAPID;
        Item item = b.getItem();
        if (item instanceof DestinyGunItem c) return fromDestinySpec(c.spec);
        if (item instanceof TennoGunItem tenno) return fromTennoSpec(tenno.profile());
        return LIGHT_RAPID;
    }

    public static @Nullable ResourceLocation weaponIdFromStack(ItemStack b) {
        if (b == null || b.isEmpty()) return null;
        Item item = b.getItem();
        if (item instanceof DestinyGunItem c && c.spec != null && c.spec.id != null) {
            return ResourceLocation.fromNamespaceAndPath("destiny2mc", c.spec.id);
        }
        if (item instanceof TennoGunItem tenno && tenno.profile() != null) {
            return ResourceLocation.fromNamespaceAndPath("destiny2mc", tenno.profile().id());
        }
        return null;
    }

    public static EffectProfile resolveWeaponProfile(ItemStack b, EffectProfile d) {
        if (b == null || b.isEmpty()) return d;
        Item item = b.getItem();
        if (item instanceof DestinyGunItem c && c.spec != null) {
            String id = c.spec.id != null ? c.spec.id : "";
            if (id.contains("outbreak")) return NANITE;
            if (id.contains("thorn") || id.contains("osteo") || id.contains("necrochasm")) return SOULFIRE;
            if (id.contains("taken_shrapnel") || id.contains("witherhoard") || id.contains("malfeasance") || id.contains("whisper")) return TAKEN;
            if (id.contains("sleeper")) return RESONANCE;
            if (d == KINETIC && c.spec.element != 0) return fromElement(c.spec.element);
            return d;
        }
        if (item instanceof TennoGunItem tenno && tenno.profile() != null) {
            return switch (tenno.profile().family) {
                case FLAME -> SOLAR;
                case MICROWAVE -> RADIATION;
                case BUBONICO -> CORROSIVE;
                case TORID -> GAS;
                case AKSONDOL -> STASIS;
                default -> d;
            };
        }
        return d;
    }
}