package com.jax.destiny2mc.tenno.abilities;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

/**
 * Complete 101-ability non-Exalted Warframe Active Pool across all 26 Warframes.
 * All Exalted weapon-swap abilities (Exalted Blade, Hysteria, Primal Fury, Noctua, Peacemaker) are omitted by design.
 */
public enum WarframeAbilityId {
    // 1. Uriel (1-4)
    URIEL_INFERNALIS(WarframeId.URIEL, "uriel_infernalis", "Infernalis", 30.0f, 80),
    URIEL_REMEDIUM(WarframeId.URIEL, "uriel_remedium", "Remedium", 35.0f, 140),
    URIEL_DEMONIUM(WarframeId.URIEL, "uriel_demonium", "Demonium", 45.0f, 130),
    URIEL_BRIMSTONE(WarframeId.URIEL, "uriel_brimstone", "Brimstone", 55.0f, 180),

    // 2. Excalibur (1-3, Exalted Blade cut)
    EXCALIBUR_SLASH_DASH(WarframeId.EXCALIBUR, "excalibur_slash_dash", "Slash Dash", 25.0f, 45),
    EXCALIBUR_RADIAL_BLIND(WarframeId.EXCALIBUR, "excalibur_radial_blind", "Radial Blind", 35.0f, 120),
    EXCALIBUR_RADIAL_JAVELIN(WarframeId.EXCALIBUR, "excalibur_radial_javelin", "Radial Javelin", 50.0f, 160),

    // 3. Mag (1-4)
    MAG_PULL(WarframeId.MAG, "mag_pull", "Pull", 25.0f, 55),
    MAG_MAGNETIZE(WarframeId.MAG, "mag_magnetize", "Magnetize", 35.0f, 130),
    MAG_POLARIZE(WarframeId.MAG, "mag_polarize", "Polarize", 45.0f, 150),
    MAG_CRUSH(WarframeId.MAG, "mag_crush", "Crush", 60.0f, 200),

    // 4. Volt (1-4)
    VOLT_SHOCK(WarframeId.VOLT, "volt_shock", "Shock", 20.0f, 50),
    VOLT_SPEED(WarframeId.VOLT, "volt_speed", "Speed", 25.0f, 120),
    VOLT_ELECTRIC_SHIELD(WarframeId.VOLT, "volt_electric_shield", "Electric Shield", 40.0f, 160),
    VOLT_DISCHARGE(WarframeId.VOLT, "volt_discharge", "Discharge", 65.0f, 220),

    // 5. Nyx (1-4)
    NYX_MIND_CONTROL(WarframeId.NYX, "nyx_mind_control", "Mind Control", 25.0f, 140),
    NYX_PSYCHIC_BOLTS(WarframeId.NYX, "nyx_psychic_bolts", "Psychic Bolts", 35.0f, 110),
    NYX_CHAOS(WarframeId.NYX, "nyx_chaos", "Chaos", 45.0f, 180),
    NYX_ABSORB(WarframeId.NYX, "nyx_absorb", "Absorb", 55.0f, 210),

    // 6. Kullervo (1-4)
    KULLERVO_WRATHFUL_ADVANCE(WarframeId.KULLERVO, "kullervo_wrathful_advance", "Wrathful Advance", 25.0f, 65),
    KULLERVO_RECOMPENSE(WarframeId.KULLERVO, "kullervo_recompense", "Recompense", 35.0f, 110),
    KULLERVO_COLLECTIVE_CURSE(WarframeId.KULLERVO, "kullervo_collective_curse", "Collective Curse", 45.0f, 150),
    KULLERVO_STORM_OF_UKKO(WarframeId.KULLERVO, "kullervo_storm_of_ukko", "Storm of Ukko", 60.0f, 210),

    // 7. Voruna (1-4)
    VORUNA_SHROUD_OF_DYNAR(WarframeId.VORUNA, "voruna_shroud_of_dynar", "Shroud of Dynar", 25.0f, 110),
    VORUNA_FANGS_OF_RAKSH(WarframeId.VORUNA, "voruna_fangs_of_raksh", "Fangs of Raksh", 30.0f, 80),
    VORUNA_LYCATH_HUNT(WarframeId.VORUNA, "voruna_lycath_hunt", "Lycath's Hunt", 45.0f, 170),
    VORUNA_ULFRUN_DESCENT(WarframeId.VORUNA, "voruna_ulfrun_descent", "Ulfrun's Descent", 60.0f, 200),

    // 8. Valkyr (1-3, Hysteria Exalted Claws cut)
    VALKYR_RIP_LINE(WarframeId.VALKYR, "valkyr_rip_line", "Rip Line", 20.0f, 55),
    VALKYR_WARCRY(WarframeId.VALKYR, "valkyr_warcry", "Warcry", 45.0f, 160),
    VALKYR_PARALYSIS(WarframeId.VALKYR, "valkyr_paralysis", "Paralysis", 25.0f, 85),

    // 9. Frost (1-4)
    FROST_FREEZE(WarframeId.FROST, "frost_freeze", "Freeze", 25.0f, 60),
    FROST_ICE_WAVE(WarframeId.FROST, "frost_ice_wave", "Ice Wave", 35.0f, 100),
    FROST_SNOW_GLOBE(WarframeId.FROST, "frost_snow_globe", "Snow Globe", 45.0f, 180),
    FROST_AVALANCHE(WarframeId.FROST, "frost_avalanche", "Avalanche", 65.0f, 220),

    // 10. Follie (1-4)
    FOLLIE_INKWELL_MIRAGE(WarframeId.FOLLIE, "follie_inkwell_mirage", "Inkwell Mirage", 30.0f, 110),
    FOLLIE_SHADOWGRAPH(WarframeId.FOLLIE, "follie_shadowgraph", "Shadowgraph", 35.0f, 120),
    FOLLIE_SELF_PORTRAIT(WarframeId.FOLLIE, "follie_self_portrait", "Self Portrait", 45.0f, 170),
    FOLLIE_PLEIN_AIR(WarframeId.FOLLIE, "follie_plein_air", "Plein Air", 60.0f, 210),

    // 11. Citrine (1-4)
    CITRINE_FRACTURED_BLAST(WarframeId.CITRINE, "citrine_fractured_blast", "Fractured Blast", 25.0f, 70),
    CITRINE_PRESERVING_SHELL(WarframeId.CITRINE, "citrine_preserving_shell", "Preserving Shell", 40.0f, 160),
    CITRINE_PRISMATIC_GEM(WarframeId.CITRINE, "citrine_prismatic_gem", "Prismatic Gem", 45.0f, 200),
    CITRINE_CRYSTALLIZE(WarframeId.CITRINE, "citrine_crystallize", "Crystallize", 55.0f, 220),

    // 12. Styanax (1-4)
    STYANAX_AXIOS_JAVELIN(WarframeId.STYANAX, "styanax_axios_javelin", "Axios Javelin", 25.0f, 65),
    STYANAX_THARROS_STRIKE(WarframeId.STYANAX, "styanax_tharros_strike", "Tharros Strike", 25.0f, 80),
    STYANAX_RALLY_POINT(WarframeId.STYANAX, "styanax_rally_point", "Rally Point", 45.0f, 180),
    STYANAX_FINAL_STAND(WarframeId.STYANAX, "styanax_final_stand", "Final Stand", 60.0f, 220),

    // 13. Gyre (1-4)
    GYRE_ARCSPHERE(WarframeId.GYRE, "gyre_arcsphere", "Arcsphere", 25.0f, 90),
    GYRE_COIL_HORIZON(WarframeId.GYRE, "gyre_coil_horizon", "Coil Horizon", 35.0f, 110),
    GYRE_CATHODE_GRACE(WarframeId.GYRE, "gyre_cathode_grace", "Cathode Grace", 45.0f, 170),
    GYRE_ROTORSWELL(WarframeId.GYRE, "gyre_rotorswell", "Rotorswell", 55.0f, 240),

    // 14. Caliban (1-4)
    CALIBAN_RAZOR_GYRE(WarframeId.CALIBAN, "caliban_razor_gyre", "Razor Gyre", 30.0f, 100),
    CALIBAN_SENTIENT_WRATH(WarframeId.CALIBAN, "caliban_sentient_wrath", "Sentient Wrath", 40.0f, 150),
    CALIBAN_LETHAL_PROGENY(WarframeId.CALIBAN, "caliban_lethal_progeny", "Lethal Progeny", 50.0f, 190),
    CALIBAN_FUSION_STRIKE(WarframeId.CALIBAN, "caliban_fusion_strike", "Fusion Strike", 65.0f, 220),

    // 15. Yareli (1-4)
    YARELI_SEA_SNARES(WarframeId.YARELI, "yareli_sea_snares", "Sea Snares", 25.0f, 75),
    YARELI_MERULINA_DASH(WarframeId.YARELI, "yareli_merulina_dash", "Merulina Surge", 35.0f, 140),
    YARELI_AQUABLADES(WarframeId.YARELI, "yareli_aquablades", "Aquablades", 35.0f, 160),
    YARELI_RIPTIDE(WarframeId.YARELI, "yareli_riptide", "Riptide", 55.0f, 200),

    // 16. Lavos (1-4, cooldown-only alchemist)
    LAVOS_OPHIDIAN_BITE(WarframeId.LAVOS, "lavos_ophidian_bite", "Ophidian Bite", 0.0f, 80),
    LAVOS_VIAL_RUSH(WarframeId.LAVOS, "lavos_vial_rush", "Vial Rush", 0.0f, 90),
    LAVOS_TRANSMUTATION_PROBE(WarframeId.LAVOS, "lavos_transmutation_probe", "Transmutation Probe", 0.0f, 140),
    LAVOS_CATALYZE(WarframeId.LAVOS, "lavos_catalyze", "Catalyze", 0.0f, 220),

    // 17. Wukong (1-3, Primal Fury Exalted Staff cut)
    WUKONG_CELESTIAL_TWIN(WarframeId.WUKONG, "wukong_celestial_twin", "Celestial Twin", 25.0f, 180),
    WUKONG_CLOUD_WALKER(WarframeId.WUKONG, "wukong_cloud_walker", "Cloud Walker", 25.0f, 90),
    WUKONG_DEFY(WarframeId.WUKONG, "wukong_defy", "Defy", 45.0f, 150),

    // 18. Gauss (1-4)
    GAUSS_MACH_RUSH(WarframeId.GAUSS, "gauss_mach_rush", "Mach Rush", 20.0f, 55),
    GAUSS_KINETIC_PLATING(WarframeId.GAUSS, "gauss_kinetic_plating", "Kinetic Plating", 40.0f, 170),
    GAUSS_THERMAL_SUNDER(WarframeId.GAUSS, "gauss_thermal_sunder", "Thermal Sunder", 35.0f, 95),
    GAUSS_REDLINE(WarframeId.GAUSS, "gauss_redline", "Redline", 65.0f, 240),

    // 19. Revenant (1-4)
    REVENANT_ENTHRALL(WarframeId.REVENANT, "revenant_enthrall", "Enthrall", 25.0f, 90),
    REVENANT_MESMER_SKIN(WarframeId.REVENANT, "revenant_mesmer_skin", "Mesmer Skin", 50.0f, 200),
    REVENANT_REAVE(WarframeId.REVENANT, "revenant_reave", "Reave", 40.0f, 110),
    REVENANT_DANSE_MACABRE(WarframeId.REVENANT, "revenant_danse_macabre", "Danse Macabre", 65.0f, 220),

    // 20. Wisp (1-4)
    WISP_RESERVOIRS(WarframeId.WISP, "wisp_reservoirs", "Reservoirs", 35.0f, 160),
    WISP_WIL_O_WISP(WarframeId.WISP, "wisp_wil_o_wisp", "Wil-O-Wisp", 25.0f, 95),
    WISP_BREACH_SURGE(WarframeId.WISP, "wisp_breach_surge", "Breach Surge", 45.0f, 150),
    WISP_SOL_GATE(WarframeId.WISP, "wisp_sol_gate", "Sol Gate", 65.0f, 210),

    // 21. Nova (1-4)
    NOVA_NULL_STAR(WarframeId.NOVA, "nova_null_star", "Null Star", 25.0f, 130),
    NOVA_ANTIMATTER_DROP(WarframeId.NOVA, "nova_antimatter_drop", "Antimatter Drop", 40.0f, 120),
    NOVA_WORMHOLE(WarframeId.NOVA, "nova_wormhole", "Wormhole", 35.0f, 100),
    NOVA_MOLECULAR_PRIME(WarframeId.NOVA, "nova_molecular_prime", "Molecular Prime", 65.0f, 230),

    // 22. Saryn (1-4)
    SARYN_SPORES(WarframeId.SARYN, "saryn_spores", "Spores", 25.0f, 70),
    SARYN_MOLT(WarframeId.SARYN, "saryn_molt", "Molt", 35.0f, 110),
    SARYN_TOXIC_LASH(WarframeId.SARYN, "saryn_toxic_lash", "Toxic Lash", 40.0f, 160),
    SARYN_MIASMA(WarframeId.SARYN, "saryn_miasma", "Miasma", 65.0f, 210),

    // 23. Dante (1-4 Verses, Noctua Exalted Tome cut)
    DANTE_LIGHT_VERSE(WarframeId.DANTE, "dante_light_verse", "Light Verse", 25.0f, 65),
    DANTE_DARK_VERSE(WarframeId.DANTE, "dante_dark_verse", "Dark Verse", 25.0f, 65),
    DANTE_WORDWARDEN(WarframeId.DANTE, "dante_wordwarden", "Wordwarden", 45.0f, 180),
    DANTE_FINAL_VERSE(WarframeId.DANTE, "dante_final_verse", "Final Verse", 55.0f, 190),

    // 24. Protea (1-4)
    PROTEA_GRENADE_FAN(WarframeId.PROTEA, "protea_grenade_fan", "Grenade Fan", 25.0f, 85),
    PROTEA_BLAZE_ARTILLERY(WarframeId.PROTEA, "protea_blaze_artillery", "Blaze Artillery", 45.0f, 150),
    PROTEA_DISPENSARY(WarframeId.PROTEA, "protea_dispensary", "Dispensary", 50.0f, 200),
    PROTEA_TEMPORAL_ANCHOR(WarframeId.PROTEA, "protea_temporal_anchor", "Temporal Anchor", 60.0f, 220),

    // 25. Rhino (1-4)
    RHINO_CHARGE(WarframeId.RHINO, "rhino_charge", "Rhino Charge", 25.0f, 65),
    RHINO_IRON_SKIN(WarframeId.RHINO, "rhino_iron_skin", "Iron Skin", 45.0f, 180),
    RHINO_ROAR(WarframeId.RHINO, "rhino_roar", "Roar", 50.0f, 200),
    RHINO_STOMP(WarframeId.RHINO, "rhino_stomp", "Rhino Stomp", 65.0f, 220),

    // 26. Mirage (1-4)
    MIRAGE_HALL_OF_MIRRORS(WarframeId.MIRAGE, "mirage_hall_of_mirrors", "Hall of Mirrors", 35.0f, 160),
    MIRAGE_SLEIGHT_OF_HAND(WarframeId.MIRAGE, "mirage_sleight_of_hand", "Sleight of Hand", 35.0f, 130),
    MIRAGE_ECLIPSE(WarframeId.MIRAGE, "mirage_eclipse", "Eclipse", 45.0f, 170),
    MIRAGE_PRISM(WarframeId.MIRAGE, "mirage_prism", "Prism", 65.0f, 220);

    public static final StreamCodec<FriendlyByteBuf, WarframeAbilityId> STREAM_CODEC = StreamCodec.of(
            (buf, id) -> buf.writeVarInt(id.ordinal()),
            buf -> {
                int idx = buf.readVarInt();
                WarframeAbilityId[] values = values();
                return idx >= 0 && idx < values.length ? values[idx] : EXCALIBUR_SLASH_DASH;
            }
    );

    private final WarframeId warframe;
    private final String key;
    private final String displayName;
    private final float energyCost;
    private final int cooldownTicks;

    WarframeAbilityId(WarframeId warframe, String key, String displayName, float energyCost, int cooldownTicks) {
        this.warframe = warframe;
        this.key = key;
        this.displayName = displayName;
        this.energyCost = energyCost;
        this.cooldownTicks = cooldownTicks;
    }

    public WarframeId warframe() {
        return warframe;
    }

    public String key() {
        return key;
    }

    public String displayName() {
        return displayName;
    }

    public float energyCost() {
        return energyCost;
    }

    public int cooldownTicks() {
        return cooldownTicks;
    }

    public static WarframeAbilityId primaryFor(WarframeId warframe) {
        for (WarframeAbilityId ability : values()) {
            if (ability.warframe == warframe) {
                return ability;
            }
        }
        return EXCALIBUR_SLASH_DASH;
    }

    public static WarframeAbilityId byKey(String key) {
        if (key == null) {
            return null;
        }
        for (WarframeAbilityId ability : values()) {
            if (ability.key.equalsIgnoreCase(key)) {
                return ability;
            }
        }
        return null;
    }
}
