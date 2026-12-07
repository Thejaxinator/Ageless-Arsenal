package com.jax.destiny2mc.status;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Authoritative registry of Destiny Elemental Verbs, Warframe Status Procs,
 * Subclass/Warframe Buffs & Debuffs, and Weapon Perk / Exotic Combat Buffs.
 * Free of client-only imports so common combat, networking, and dedicated servers share one contract.
 */
public enum StatusType {
    // --- Destiny 2 Elemental Debuffs & Verbs ---
    SCORCH("scorch", "Scorch", OriginSeries.DESTINY, Kind.ELEMENTAL_PROC, StackRule.THRESHOLD_100, 100, 0xFFFF7A26,
            "Solar burn DoT. Reaching 100 stacks triggers an explosive Solar Ignition."),
    IGNITION("ignition", "Ignition", OriginSeries.DESTINY, Kind.DEBUFF, StackRule.REFRESH_DURATION, 1, 0xFFFFAA33,
            "High-impact radial Solar detonation triggered at 100 Scorch stacks."),
    STASIS_SLOW("stasis_slow", "Slow", OriginSeries.DESTINY, Kind.ELEMENTAL_PROC, StackRule.THRESHOLD_100, 100, 0xFF6BA4FF,
            "Chills movement and fire rate. Reaching 100 stacks encases the target in Stasis Freeze."),
    STASIS_FREEZE("stasis_freeze", "Freeze", OriginSeries.DESTINY, Kind.DEBUFF, StackRule.REFRESH_DURATION, 1, 0xFF9AD0FF,
            "Immobilizes target in Stasis crystal; heavy incoming hits trigger radial Shatter damage."),
    VOLATILE("volatile", "Volatile", OriginSeries.DESTINY, Kind.ELEMENTAL_PROC, StackRule.REFRESH_DURATION, 1, 0xFFB565FF,
            "Unstable Void energy; taking sustained damage detonates a Void implosion."),
    WEAKEN("weaken", "Weaken", OriginSeries.DESTINY, Kind.DEBUFF, StackRule.CAPPED_STACKS, 2, 0xFF9B4DFF,
            "Target takes +15% (+30% at x2) increased incoming damage from all sources."),
    SUPPRESS("suppress", "Suppress", OriginSeries.DESTINY, Kind.DEBUFF, StackRule.REFRESH_DURATION, 1, 0xFF8442CC,
            "Silences enemy special attacks, disorients AI, and reduces outgoing damage by 25%."),
    JOLT("jolt", "Jolt", OriginSeries.DESTINY, Kind.ELEMENTAL_PROC, StackRule.REFRESH_DURATION, 1, 0xFF52D1FF,
            "Damaging this target discharges chain Arc lightning to nearby enemies."),
    BLIND("blind", "Blind", OriginSeries.DESTINY, Kind.DEBUFF, StackRule.REFRESH_DURATION, 1, 0xFFA8ECFF,
            "Disorients hostile vision and halts enemy target acquisition."),
    SEVER("sever", "Sever", OriginSeries.DESTINY, Kind.DEBUFF, StackRule.REFRESH_DURATION, 1, 0xFF35E591,
            "Strand weave slices target's outgoing damage by 35%."),
    UNRAVEL("unravel", "Unravel", OriginSeries.DESTINY, Kind.ELEMENTAL_PROC, StackRule.REFRESH_DURATION, 1, 0xFF42F59B,
            "Striking this target releases seeking Strand threads that spread Unravel."),
    SUSPEND("suspend", "Suspend", OriginSeries.DESTINY, Kind.DEBUFF, StackRule.REFRESH_DURATION, 1, 0xFF2ED182,
            "Lifts and ensnares the target helplessly midair in Strand tethers."),
    NECROTIC("necrotic", "Necrotic Grip", OriginSeries.DESTINY, Kind.ELEMENTAL_PROC, StackRule.INDEPENDENT_DOT, 10, 0xFF7AD96C,
            "Escalating Weapons-of-Sorrow toxin that spreads on target death."),

    // --- Destiny 2 Subclass Buffs ---
    RADIANT("radiant", "Radiant", OriginSeries.DESTINY, Kind.BUFF, StackRule.REFRESH_DURATION, 1, 0xFFFFC857,
            "Weapons deal +25% bonus damage and pierce Barrier shields."),
    RESTORATION("restoration", "Restoration", OriginSeries.DESTINY, Kind.BUFF, StackRule.CAPPED_STACKS, 2, 0xFFFF9E44,
            "Continuous Solar health regeneration uninterruptible by incoming damage."),
    CURE("cure", "Cure", OriginSeries.DESTINY, Kind.BUFF, StackRule.CAPPED_STACKS, 2, 0xFFFFDF8E,
            "Instant burst of Solar restorative healing."),
    DEVOUR("devour", "Devour", OriginSeries.DESTINY, Kind.BUFF, StackRule.REFRESH_DURATION, 1, 0xFFC27AFF,
            "Any final blow restores health, grants Grenade energy, and refreshes Devour."),
    VOID_OVERSHIELD("void_overshield", "Void Overshield", OriginSeries.DESTINY, Kind.BUFF, StackRule.REFRESH_DURATION, 1, 0xFFB06EFF,
            "Protective Void barrier granting Absorption and 45% PVE damage resistance."),
    AMPLIFIED("amplified", "Amplified", OriginSeries.DESTINY, Kind.BUFF, StackRule.REFRESH_DURATION, 1, 0xFF66DCFF,
            "Boosts movement speed, slide velocity, and +35% weapon handling & reload speed."),
    BOLT_CHARGE("bolt_charge", "Bolt Charge", OriginSeries.DESTINY, Kind.BUFF, StackRule.CAPPED_STACKS, 10, 0xFF38C9FF,
            "Stacks up to x10; at max stacks, your next ability calls down an Arc lightning strike."),
    WOVEN_MAIL("woven_mail", "Woven Mail", OriginSeries.DESTINY, Kind.BUFF, StackRule.REFRESH_DURATION, 1, 0xFF38E58E,
            "Dense Strand mesh reducing incoming combat damage by 45%."),
    FROST_ARMOR("frost_armor", "Frost Armor", OriginSeries.DESTINY, Kind.BUFF, StackRule.CAPPED_STACKS, 5, 0xFF7AB8FF,
            "Layered Stasis plating granting 8% damage resistance per stack (up to 40%)."),
    WEAPONS_OF_LIGHT("weapons_of_light", "Weapons of Light", OriginSeries.DESTINY, Kind.BUFF, StackRule.REFRESH_DURATION, 1, 0xFFD49EFF,
            "Ward of Dawn empowerment granting +25% weapon damage."),
    SONG_OF_FLAME_BUFF("song_of_flame_buff", "Song of Flame", OriginSeries.DESTINY, Kind.BUFF, StackRule.REFRESH_DURATION, 1, 0xFFFF8833,
            "Solar Super overdrive: 50% DR, 4x ability regen, and Scorching rounds."),

    // --- Warframe Elemental & Physical Status Procs ---
    HEAT("heat", "Heat", OriginSeries.WARFRAME, Kind.ELEMENTAL_PROC, StackRule.INDEPENDENT_DOT, 20, 0xFFFF6E2E,
            "Stacking fire DoT that strips 50% target armor and briefly panics foes."),
    COLD("cold", "Cold", OriginSeries.WARFRAME, Kind.ELEMENTAL_PROC, StackRule.CAPPED_STACKS, 10, 0xFF75D5FF,
            "Slows enemies and raises Critical Damage taken; 10 stacks freeze solid."),
    WF_FREEZE("wf_freeze", "Frozen Solid", OriginSeries.WARFRAME, Kind.DEBUFF, StackRule.REFRESH_DURATION, 1, 0xFFB8F2FF,
            "Cryogenic deep-freeze immobilizing target and doubling Critical bonus."),
    ELECTRICITY("electricity", "Electricity", OriginSeries.WARFRAME, Kind.ELEMENTAL_PROC, StackRule.INDEPENDENT_DOT, 10, 0xFF57C9FF,
            "3.5m chain lightning stun dealing periodic Tesla shock damage."),
    TOXIN("toxin", "Toxin", OriginSeries.WARFRAME, Kind.ELEMENTAL_PROC, StackRule.INDEPENDENT_DOT, 15, 0xFF5CE67E,
            "Lethal bio-poison DoT that completely bypasses enemy shields."),
    SLASH_BLEED("slash_bleed", "Slash Bleed", OriginSeries.WARFRAME, Kind.ELEMENTAL_PROC, StackRule.INDEPENDENT_DOT, 15, 0xFFFF4D5E,
            "True-damage hemorrhage DoT that completely bypasses armor."),
    IMPACT("impact", "Impact", OriginSeries.WARFRAME, Kind.ELEMENTAL_PROC, StackRule.CAPPED_STACKS, 5, 0xFFC7D3E0,
            "Concussive stagger opening weakened targets to early Mercy finishers."),
    PUNCTURE("puncture", "Puncture", OriginSeries.WARFRAME, Kind.DEBUFF, StackRule.CAPPED_STACKS, 5, 0xFFE6D4A8,
            "Weakens target outgoing attacks (-25%) and boosts incoming crit chance."),
    VIRAL("viral", "Viral", OriginSeries.WARFRAME, Kind.ELEMENTAL_PROC, StackRule.CAPPED_STACKS, 10, 0xFFF0569C,
            "Amplifies all damage dealt to target Health (+25% to +100% across stacks)."),
    CORROSIVE("corrosive", "Corrosive", OriginSeries.WARFRAME, Kind.ELEMENTAL_PROC, StackRule.CAPPED_STACKS, 10, 0xFFA8E62E,
            "Erodes up to 80% of target armor mitigation across 10 stacks."),
    MAGNETIC("magnetic", "Magnetic", OriginSeries.WARFRAME, Kind.ELEMENTAL_PROC, StackRule.CAPPED_STACKS, 10, 0xFF5C8AFF,
            "Amplifies damage to Shields & Overguard and triggers Electric burst on break."),
    RADIATION("radiation", "Radiation", OriginSeries.WARFRAME, Kind.DEBUFF, StackRule.CAPPED_STACKS, 10, 0xFFE5CF49,
            "Confuses hostile targeting so enemies attack nearby squadmates."),
    BLAST("blast", "Blast", OriginSeries.WARFRAME, Kind.ELEMENTAL_PROC, StackRule.CAPPED_STACKS, 10, 0xFFFF7F38,
            "Detonates in a radial concussive explosion at 10 stacks or on death."),
    GAS("gas", "Gas", OriginSeries.WARFRAME, Kind.ELEMENTAL_PROC, StackRule.INDEPENDENT_DOT, 10, 0xFF86C96C,
            "Forms a lingering toxic gas cloud damaging surrounding enemies."),
    MOLECULAR_PRIMED("molecular_primed", "Molecular Prime", OriginSeries.WARFRAME, Kind.DEBUFF, StackRule.REFRESH_DURATION, 1, 0xFFD98BFF,
            "Slowed by antimatter, takes +100% damage, and detonates violently on death."),

    // --- Warframe Buffs ---
    OVERGUARD("overguard", "Overguard", OriginSeries.WARFRAME, Kind.BUFF, StackRule.CAPPED_STACKS, 60, 0xFF7EE8FA,
            "Hardened Tenno barrier granting full status immunity and a 0.5s break gate."),
    MESMER_SKIN("mesmer_skin", "Mesmer Skin", OriginSeries.WARFRAME, Kind.BUFF, StackRule.CAPPED_STACKS, 12, 0xFF66F2D5,
            "Negates incoming damage hits per charge and stuns the attacker."),
    ROAR_BUFF("roar_buff", "Roar", OriginSeries.WARFRAME, Kind.BUFF, StackRule.REFRESH_DURATION, 1, 0xFFFFB84D,
            "+30% universal faction multiplier to weapons, abilities, and status DoTs."),
    WARCRY_BUFF("warcry_buff", "Warcry", OriginSeries.WARFRAME, Kind.BUFF, StackRule.REFRESH_DURATION, 1, 0xFFFF7A38,
            "Boosts melee speed, armor resistance, and melee lifesteal."),
    ECLIPSE_SOLAR("eclipse_solar", "Eclipse (Solar)", OriginSeries.WARFRAME, Kind.BUFF, StackRule.REFRESH_DURATION, 1, 0xFFFFDF73,
            "Radiant Mirage empowerment granting +35% weapon damage."),
    ECLIPSE_LUNAR("eclipse_lunar", "Eclipse (Lunar)", OriginSeries.WARFRAME, Kind.BUFF, StackRule.REFRESH_DURATION, 1, 0xFF9AC2FF,
            "Shadow Mirage veil granting 50% incoming damage reduction."),
    REDLINE_BUFF("redline_buff", "Redline", OriginSeries.WARFRAME, Kind.BUFF, StackRule.REFRESH_DURATION, 1, 0xFF42E8FF,
            "Gauss kinetic overdrive: +40% fire rate, +40% reload speed, +30% melee speed."),
    VITALITY_MOTE("vitality_mote", "Vitality Mote", OriginSeries.WARFRAME, Kind.BUFF, StackRule.REFRESH_DURATION, 1, 0xFFFF6B6B,
            "Wisp Reservoir blessing granting Absorption and continuous health regen."),
    HASTE_MOTE("haste_mote", "Haste Mote", OriginSeries.WARFRAME, Kind.BUFF, StackRule.REFRESH_DURATION, 1, 0xFF5CE6A0,
            "Wisp Reservoir blessing boosting movement, attack, and fire rate by 25%."),
    SHOCK_MOTE("shock_mote", "Shock Mote", OriginSeries.WARFRAME, Kind.BUFF, StackRule.REFRESH_DURATION, 1, 0xFF57C9FF,
            "Wisp Reservoir blessing periodically stunning nearby foes with Electricity."),
    TOXIC_LASH("toxic_lash", "Toxic Lash", OriginSeries.WARFRAME, Kind.BUFF, StackRule.REFRESH_DURATION, 1, 0xFF65F078,
            "Imbues all attacks with guaranteed Toxin procs and bursts Saryn Spores."),
    WRATHFUL_CRIT("wrathful_crit", "Wrathful Advance", OriginSeries.WARFRAME, Kind.BUFF, StackRule.REFRESH_DURATION, 1, 0xFFFF4D5E,
            "Grants +120% heavy critical strike multiplier on melee and ranged hits."),
    PRESERVING_SHELL("preserving_shell", "Preserving Shell", OriginSeries.WARFRAME, Kind.BUFF, StackRule.CAPPED_STACKS, 9, 0xFFFF6EE0,
            "Citrine crystalline ward granting 10% damage reduction per stack (up to 90%)."),
    IRON_SKIN("iron_skin", "Iron Skin", OriginSeries.WARFRAME, Kind.BUFF, StackRule.CAPPED_STACKS, 50, 0xFFE6C86E,
            "Rhino ferrite armor plating absorbing incoming damage and knockback."),
    HALL_OF_MIRRORS("hall_of_mirrors", "Hall of Mirrors", OriginSeries.WARFRAME, Kind.BUFF, StackRule.REFRESH_DURATION, 1, 0xFFD99BFF,
            "Mirage hologram decoys adding +30% multishot volleys and evasion."),

    // --- Weapon Perk & Exotic Combat Buffs ---
    RAMPAGE("rampage", "Rampage", OriginSeries.SHARED, Kind.WEAPON_BUFF, StackRule.CAPPED_STACKS, 3, 0xFFFFB74D,
            "Stacking +11% weapon damage per stack (up to +33% at x3)."),
    KILL_CLIP("kill_clip", "Kill Clip", OriginSeries.SHARED, Kind.WEAPON_BUFF, StackRule.REFRESH_DURATION, 1, 0xFFFFD166,
            "Reload after kill grants +25% weapon damage."),
    FRENZY("frenzy", "Frenzy", OriginSeries.SHARED, Kind.WEAPON_BUFF, StackRule.REFRESH_DURATION, 1, 0xFF66E0A3,
            "In-combat surge granting +15% weapon damage and -25% reload time."),
    PERPETUAL_MOTION("perpetual_motion", "Perpetual Motion", OriginSeries.SHARED, Kind.WEAPON_BUFF, StackRule.CAPPED_STACKS, 2, 0xFF7FD8FF,
            "Moving stacks stability, handling, and reload speed."),
    RAPID_HIT("rapid_hit", "Rapid Hit", OriginSeries.SHARED, Kind.WEAPON_BUFF, StackRule.CAPPED_STACKS, 5, 0xFFA3E8FF,
            "Precision hits stack stability and faster reload speed (x1 to x5)."),
    BAIT_AND_SWITCH("bait_and_switch", "Bait and Switch", OriginSeries.SHARED, Kind.WEAPON_BUFF, StackRule.REFRESH_DURATION, 1, 0xFFFF9F43,
            "Cross-slot weapon rotation active: +30% weapon damage."),
    DESPERADO("desperado", "Desperado", OriginSeries.SHARED, Kind.WEAPON_BUFF, StackRule.REFRESH_DURATION, 1, 0xFFFFC048,
            "Precision reload active: +25% Rate of Fire."),
    ONSLAUGHT("onslaught", "Onslaught", OriginSeries.SHARED, Kind.WEAPON_BUFF, StackRule.CAPPED_STACKS, 3, 0xFFFF6B4A,
            "Kills stack escalating Rate of Fire (+12% / +22% / +32%)."),
    TARGET_LOCK("target_lock", "Target Lock", OriginSeries.SHARED, Kind.WEAPON_BUFF, StackRule.CAPPED_STACKS, 8, 0xFF5CE1E6,
            "Sustained hits on target escalate weapon damage."),
    SWORD_LOGIC("sword_logic", "Sword Logic", OriginSeries.SHARED, Kind.WEAPON_BUFF, StackRule.CAPPED_STACKS, 3, 0xFF9BF675,
            "Hive lethality active: +15% / +26% / +35% weapon damage."),
    DESPERATE_MEASURES("desperate_measures", "Desperate Measures", OriginSeries.SHARED, Kind.WEAPON_BUFF, StackRule.CAPPED_STACKS, 3, 0xFFFF8C42,
            "Weapon and ability kills stack +10% to +30% weapon damage."),
    GOLDEN_TRICORN("golden_tricorn", "Golden Tricorn", OriginSeries.SHARED, Kind.WEAPON_BUFF, StackRule.CAPPED_STACKS, 2, 0xFFFFD95E,
            "Weapon kill grants +15% dmg (x1); matching ability kill grants +50% dmg (x2)."),
    KILLING_TALLY("killing_tally", "Killing Tally", OriginSeries.SHARED, Kind.WEAPON_BUFF, StackRule.CAPPED_STACKS, 3, 0xFFE86F5C,
            "Kills stack +10% / +20% / +30% damage until stowed or reloaded."),
    EXPLOSIVE_LIGHT("explosive_light", "Explosive Light", OriginSeries.SHARED, Kind.WEAPON_BUFF, StackRule.CAPPED_STACKS, 6, 0xFFFFEB85,
            "Orb of Power empowerment: +25% impact/blast damage per shot."),
    CASCADE_POINT("cascade_point", "Cascade Point", OriginSeries.SHARED, Kind.WEAPON_BUFF, StackRule.REFRESH_DURATION, 1, 0xFF6EE7FF,
            "Cross-weapon precision swap active: +35% Rate of Fire."),
    PRECISION_INSTRUMENT("precision_instrument", "Precision Instrument", OriginSeries.SHARED, Kind.WEAPON_BUFF, StackRule.CAPPED_STACKS, 6, 0xFFA6E3FF,
            "Sustained hits stack +5% precision damage per stack (up to +30%)."),
    LOOSE_CHANGE("loose_change", "Loose Change", OriginSeries.SHARED, Kind.WEAPON_BUFF, StackRule.REFRESH_DURATION, 1, 0xFF7AE582,
            "Elemental debuff applied: +35% reload speed and tighter ADS accuracy."),
    MEMENTO_MORI("memento_mori", "Memento Mori", OriginSeries.SHARED, Kind.WEAPON_BUFF, StackRule.CAPPED_STACKS, 6, 0xFFFFD460,
            "Empowered high-caliber rounds dealing +30% bonus damage."),
    MARKOV_CHAIN("markov_chain", "Markov Chain", OriginSeries.SHARED, Kind.WEAPON_BUFF, StackRule.CAPPED_STACKS, 5, 0xFFE6C25C,
            "Kills and melee strikes stack up to +65% weapon damage."),
    CRANIAL_SPIKE("cranial_spike", "Cranial Spike", OriginSeries.SHARED, Kind.WEAPON_BUFF, StackRule.CAPPED_STACKS, 5, 0xFFFFBE5C,
            "Chained precision hits stack range, reload, and +40% crit damage."),
    THE_ROADBORN("the_roadborn", "The Roadborn", OriginSeries.SHARED, Kind.WEAPON_BUFF, StackRule.REFRESH_DURATION, 1, 0xFFFF9E44,
            "Precision kill surge: +40% slug range, faster ROF, and +25% crit damage."),
    BANSHEES_WAIL("banshees_wail", "Banshee's Wail", OriginSeries.SHARED, Kind.WEAPON_BUFF, StackRule.CAPPED_STACKS, 9, 0xFFFF6633,
            "Revved chainsaw cleave stacks piercing barriers and healing on hit."),
    TEMPORAL_UNLIMITER("temporal_unlimiter", "Overcharge", OriginSeries.SHARED, Kind.WEAPON_BUFF, StackRule.CAPPED_STACKS, 6, 0xFFFFAD42,
            "Vex Mythoclast Overcharge stacks; at x6 Hold [R] swaps to Linear Fusion mode.");

    public enum OriginSeries {
        DESTINY,
        WARFRAME,
        SHARED
    }

    public enum Kind {
        ELEMENTAL_PROC,
        DEBUFF,
        BUFF,
        WEAPON_BUFF;

        public boolean isBeneficial() {
            return this == BUFF || this == WEAPON_BUFF;
        }
    }

    public enum StackRule {
        THRESHOLD_100,
        CAPPED_STACKS,
        INDEPENDENT_DOT,
        REFRESH_DURATION
    }

    private static final Map<String, StatusType> BY_ID = new HashMap<>();

    static {
        for (StatusType t : values()) {
            BY_ID.put(t.id, t);
            BY_ID.put(t.name().toLowerCase(Locale.ROOT), t);
        }
    }

    private final String id;
    private final String displayName;
    private final OriginSeries series;
    private final Kind kind;
    private final StackRule stackRule;
    private final int maxStacks;
    private final int argbColor;
    private final String summary;

    StatusType(String id, String displayName, OriginSeries series, Kind kind, StackRule stackRule,
               int maxStacks, int argbColor, String summary) {
        this.id = id;
        this.displayName = displayName;
        this.series = series;
        this.kind = kind;
        this.stackRule = stackRule;
        this.maxStacks = maxStacks;
        this.argbColor = argbColor;
        this.summary = summary;
    }

    public String id() { return id; }
    public String displayName() { return displayName; }
    public OriginSeries series() { return series; }
    public Kind kind() { return kind; }
    public StackRule stackRule() { return stackRule; }
    public int maxStacks() { return maxStacks; }
    public int argbColor() { return argbColor; }
    public String summary() { return summary; }

    public boolean isBeneficial() {
        return kind.isBeneficial();
    }

    public static StatusType byId(String id) {
        if (id == null || id.isEmpty()) return null;
        return BY_ID.get(id.toLowerCase(Locale.ROOT));
    }

    public String elementKey() {
        return switch (this) {
            case SCORCH, IGNITION, RADIANT, RESTORATION, CURE, HEAT, BLAST, ROAR_BUFF, WARCRY_BUFF,
                 ECLIPSE_SOLAR, SONG_OF_FLAME_BUFF, BANSHEES_WAIL -> "solar";
            case JOLT, BLIND, AMPLIFIED, BOLT_CHARGE, ELECTRICITY, MAGNETIC, SHOCK_MOTE, REDLINE_BUFF -> "arc";
            case VOLATILE, WEAKEN, SUPPRESS, DEVOUR, VOID_OVERSHIELD, WEAPONS_OF_LIGHT, MOLECULAR_PRIMED,
                 HALL_OF_MIRRORS -> "void";
            case STASIS_SLOW, STASIS_FREEZE, FROST_ARMOR, COLD, WF_FREEZE, ECLIPSE_LUNAR, OVERGUARD -> "stasis";
            case SEVER, UNRAVEL, SUSPEND, WOVEN_MAIL, NECROTIC, TOXIN, GAS, VIRAL, CORROSIVE, TOXIC_LASH -> "strand";
            default -> "kinetic";
        };
    }
}
