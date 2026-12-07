package com.jax.destiny2mc.tenno.abilities;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.phys.Vec3;

/**
 * Per-player runtime state for all 26 Warframes (101 active powers + 27 passives).
 * Tracks multi-verse Noctua sequences, Kullervo staggered self-stabs, Wukong roaming Twin,
 * Gauss Thermal Sunder combo rings & Redline counter, Revenant Thrall death pillars,
 * Wisp persistent Reservoirs & flying Wil-O-Wisp, Nova steerable Antimatter Drop & Wormholes,
 * Saryn scaling Spore virulence & Molt effigy, Protea Shrapnel Fan & Temporal Anchor,
 * Rhino Iron Skin absorption forge & Charge combo, Mirage clones & Jewel traps, and Lavos Valence mixing.
 */
public final class WarframeAbilityState {
    private static final Map<UUID, WarframeAbilityState> STATES = new ConcurrentHashMap<>();

    public static final class TimedPoint {
        public final Vec3 pos;
        public int ticks;

        public TimedPoint(Vec3 pos, int ticks) {
            this.pos = pos;
            this.ticks = ticks;
        }
    }

    private WarframeId activeWarframe = WarframeId.EXCALIBUR;
    private float energy = WarframeId.EXCALIBUR.maxEnergy();
    private final EnumMap<WarframeAbilityId, Integer> cooldowns = new EnumMap<>(WarframeAbilityId.class);

    // Core 16 Warframe active ability timers & anchors
    private int infernalisTicks;
    private int remediumInvulnTicks;
    private int brimstoneTicks;
    private Vec3 brimstoneCenter;
    private int slashDashInvulnTicks;
    private int magnetizeTicks;
    private Vec3 magnetizeCenter;
    private float magnetizeStoredDamage;
    private int voltSpeedTicks;
    private int voltShieldTicks;
    private Vec3 voltShieldPos;
    private Vec3 voltShieldDir;
    private boolean voltShieldCarried;
    private UUID mindControlTargetUuid;
    private int mindControlTicks;
    private float mindControlBonusMult = 1.0f;
    private int chaosTicks;
    private Vec3 chaosCenter;
    private int absorbTicks;
    private float absorbedDamage;

    // Kullervo
    private int wrathfulCritTicks;
    private int recompenseSelfStabs;
    private int recompenseStabDelay;
    private Vec3 curseWaveOrigin;
    private Vec3 curseWaveDir;
    private int curseWaveTicks;
    private long curseGroupStamp;
    private int ukkoTicks;
    private Vec3 ukkoCenter;

    // Voruna / Valkyr / Frost / Follie / Citrine / Styanax / Gyre / Caliban / Yareli / Lavos
    private int shroudTicks;
    private int dynarAmbushTicks;
    private int lycathHuntTicks;
    private int warcryTicks;
    private int snowGlobeTicks;
    private Vec3 snowGlobeCenter;
    private int inkwellTicks;
    private Vec3 inkwellCenter;
    private int selfPortraitTicks;
    private int selfPortraitStacks;
    private int pleinAirSlamTicks;
    private int prismaticGemTicks;
    private Vec3 prismaticGemCenter;
    private int prismaticGemElementIndex;
    private int rallyPointTicks;
    private int finalStandTicks;
    private int arcsphereTicks;
    private Vec3 arcsphereCenter;
    private int coilHorizonTicks;
    private Vec3 coilHorizonCenter;
    private int cathodeGraceTicks;
    private int rotorswellTicks;
    private int razorGyreTicks;
    private Vec3 razorGyreDir;
    private int progenyTicks;
    private Vec3 progenyCenter;
    private int merulinaTicks;
    private int aquabladesTicks;
    private int riptideTicks;
    private Vec3 riptideCenter;
    private int vialRushTicks;
    private Vec3 vialRushDir;
    private int vialPoolTicks;
    private Vec3 vialPoolCenter;
    private int lavosImbuedElement = -1; // -1=none, 0=Toxin, 1=Cold, 2=Electricity, 3=Heat

    // Wukong
    private int celestialTwinTicks;
    private Vec3 twinPos;
    private UUID twinMarkUuid;
    private int cloudWalkerTicks;
    private Vec3 cloudWalkerLastPos;
    private int defyTicks;
    private float defyAbsorbed;

    // Gauss
    private int machRushTicks;
    private Vec3 machRushDir;
    private int kineticPlatingTicks;
    private Vec3 sunderCenter;
    private int sunderTicks;
    private int sunderMode; // 0=none, 1=Cold, 2=Heat
    private int redlineTicks;
    private float redlineCounter;

    // Revenant
    private final List<TimedPoint> thrallPillars = new ArrayList<>();
    private int danseMacabreTicks;

    // Wisp
    private Vec3 reservoirPos;
    private int reservoirTicks;
    private int wilOWispTicks;
    private Vec3 wilOWispPos;
    private Vec3 wilOWispVel;
    private int solGateTicks;
    private int solGateRamp;

    // Nova
    private int nullStarCharges;
    private Vec3 antimatterPos;
    private int antimatterTicks;
    private float antimatterAbsorbed;
    private Vec3 wormholeEntry;
    private Vec3 wormholeExit;
    private int wormholeTicks;
    private int wormholeUses;
    private int wormholeTeleportCooldown;
    private Vec3 molPrimeOrigin;
    private float molPrimeRadius;
    private float molPrimeMaxRadius;
    private boolean molPrimeSpeedMode;
    private int molPrimeTicks;

    // Saryn
    private float sporeDamagePerTick = 2.5f;
    private Vec3 moltCenter;
    private int moltTicks;
    private float moltAbsorbed;
    private int miasmaTicks;

    // Dante
    private int verseSlot1; // 0=none, 1=Light, 2=Dark
    private int verseSlot2;
    private int lastFinalVerseKind; // 1=Triumph, 2=Tragedy, 3=Wordwarden, 4=Pageflight
    private int triumphRegenTicks;
    private int wordwardenTicks;
    private int pageflightTicks;

    // Protea
    private final List<TimedPoint> shrapnelVortexes = new ArrayList<>();
    private int shieldSatelliteTicks;
    private int blazeArtilleryTicks;
    private Vec3 blazeArtilleryCenter;
    private int blazeArtilleryCombo;
    private int dispensaryTicks;
    private Vec3 dispensaryCenter;
    private int temporalAnchorTicks;
    private Vec3 temporalAnchorPos;
    private float temporalAnchorHp;
    private float temporalAnchorEnergy;
    private float temporalAccumDamage;

    // Rhino
    private int rhinoChargeCombo;
    private int rhinoChargeWindowTicks;
    private int ironSkinForgeTicks;
    private float ironSkinForgeAbsorbed;

    // Mirage
    private int hallOfMirrorsTicks;
    private final List<TimedPoint> sleightJewels = new ArrayList<>();
    private int eclipseTicks;
    private int eclipseLockedMode; // 0=dynamic light, 1=locked Solar, 2=locked Lunar
    private int prismTicks;
    private Vec3 prismCenter;

    // Passive runtime trackers
    private float voltStaticCharge;
    private Vec3 lastPosition;
    private int kullervoHitCounter;
    private int magLootShieldCooldown;
    private int citrineKillStacks;
    private int calibanAdaptiveStacks;
    private int calibanAdaptiveDecayTicks;
    private int yareliMoveTicks;
    private int yareliIdleTicks;
    private int lavosElementIndex;
    private int lavosElementCooldown;
    private int wukongImmortalCooldown;
    private float gaussBattery;

    public static WarframeAbilityState get(UUID playerId) {
        return STATES.computeIfAbsent(playerId, id -> new WarframeAbilityState());
    }

    public static void remove(UUID playerId) {
        STATES.remove(playerId);
    }

    public static Iterable<Map.Entry<UUID, WarframeAbilityState>> activeEntries() {
        return STATES.entrySet();
    }

    public WarframeId activeWarframe() { return activeWarframe; }

    public void setActiveWarframe(WarframeId warframe) {
        if (warframe == null || warframe == this.activeWarframe) return;
        this.activeWarframe = warframe;
        this.energy = Math.min(this.energy, warframe.maxEnergy());
    }

    public float energy() { return energy; }

    public void addEnergy(float delta) {
        this.energy = Math.max(0.0f, Math.min(activeWarframe.maxEnergy(), this.energy + delta));
    }

    public boolean consumeEnergy(float amount) {
        if (this.energy < amount) return false;
        this.energy -= amount;
        return true;
    }

    public int cooldown(WarframeAbilityId id) {
        return cooldowns.getOrDefault(id, 0);
    }

    public void setCooldown(WarframeAbilityId id, int ticks) {
        cooldowns.put(id, Math.max(0, ticks));
    }

    public void shaveAllCooldowns(int deltaTicks) {
        for (WarframeAbilityId id : WarframeAbilityId.values()) {
            int rem = cooldowns.getOrDefault(id, 0);
            if (rem > 0) cooldowns.put(id, Math.max(0, rem - deltaTicks));
        }
    }

    public void tickTimers() {
        addEnergy(activeWarframe.energyRegenPerSecond() / 20.0f);
        for (WarframeAbilityId id : WarframeAbilityId.values()) {
            int remaining = cooldowns.getOrDefault(id, 0);
            if (remaining > 0) cooldowns.put(id, remaining - 1);
        }
        if (infernalisTicks > 0) infernalisTicks--;
        if (remediumInvulnTicks > 0) remediumInvulnTicks--;
        if (brimstoneTicks > 0 && --brimstoneTicks == 0) brimstoneCenter = null;
        if (slashDashInvulnTicks > 0) slashDashInvulnTicks--;
        if (magnetizeTicks > 0 && --magnetizeTicks == 0) { magnetizeCenter = null; magnetizeStoredDamage = 0f; }
        if (voltSpeedTicks > 0) voltSpeedTicks--;
        if (voltShieldTicks > 0 && --voltShieldTicks == 0) { voltShieldPos = null; voltShieldDir = null; voltShieldCarried = false; }
        if (mindControlTicks > 0 && --mindControlTicks == 0) { mindControlTargetUuid = null; mindControlBonusMult = 1.0f; }
        if (chaosTicks > 0 && --chaosTicks == 0) chaosCenter = null;
        if (absorbTicks > 0) absorbTicks--;
        if (wrathfulCritTicks > 0) wrathfulCritTicks--;
        if (recompenseStabDelay > 0) recompenseStabDelay--;
        if (curseWaveTicks > 0 && --curseWaveTicks == 0) { curseWaveOrigin = null; curseWaveDir = null; }
        if (ukkoTicks > 0 && --ukkoTicks == 0) ukkoCenter = null;
        if (shroudTicks > 0) shroudTicks--;
        if (dynarAmbushTicks > 0) dynarAmbushTicks--;
        if (lycathHuntTicks > 0) lycathHuntTicks--;
        if (warcryTicks > 0) warcryTicks--;
        if (snowGlobeTicks > 0 && --snowGlobeTicks == 0) snowGlobeCenter = null;
        if (inkwellTicks > 0 && --inkwellTicks == 0) inkwellCenter = null;
        if (selfPortraitTicks > 0 && --selfPortraitTicks == 0) selfPortraitStacks = 0;
        if (pleinAirSlamTicks > 0) pleinAirSlamTicks--;
        if (prismaticGemTicks > 0 && --prismaticGemTicks == 0) prismaticGemCenter = null;
        if (rallyPointTicks > 0) rallyPointTicks--;
        if (finalStandTicks > 0) finalStandTicks--;
        if (arcsphereTicks > 0 && --arcsphereTicks == 0) arcsphereCenter = null;
        if (coilHorizonTicks > 0 && --coilHorizonTicks == 0) coilHorizonCenter = null;
        if (cathodeGraceTicks > 0) cathodeGraceTicks--;
        if (rotorswellTicks > 0) rotorswellTicks--;
        if (razorGyreTicks > 0 && --razorGyreTicks == 0) razorGyreDir = null;
        if (progenyTicks > 0 && --progenyTicks == 0) progenyCenter = null;
        if (merulinaTicks > 0) merulinaTicks--;
        if (aquabladesTicks > 0) aquabladesTicks--;
        if (riptideTicks > 0 && --riptideTicks == 0) riptideCenter = null;
        if (vialRushTicks > 0 && --vialRushTicks == 0) vialRushDir = null;
        if (vialPoolTicks > 0 && --vialPoolTicks == 0) vialPoolCenter = null;

        if (celestialTwinTicks > 0 && --celestialTwinTicks == 0) { twinPos = null; twinMarkUuid = null; }
        if (cloudWalkerTicks > 0 && --cloudWalkerTicks == 0) cloudWalkerLastPos = null;
        if (defyTicks > 0) defyTicks--;
        if (machRushTicks > 0 && --machRushTicks == 0) machRushDir = null;
        if (kineticPlatingTicks > 0) kineticPlatingTicks--;
        if (sunderTicks > 0 && --sunderTicks == 0) { sunderCenter = null; sunderMode = 0; }
        if (redlineTicks > 0) {
            redlineTicks--;
            if (redlineTicks == 0) redlineCounter = 0f;
        }
        tickPoints(thrallPillars);
        if (danseMacabreTicks > 0) danseMacabreTicks--;
        if (reservoirTicks > 0 && --reservoirTicks == 0) reservoirPos = null;
        if (wilOWispTicks > 0 && --wilOWispTicks == 0) { wilOWispPos = null; wilOWispVel = null; }
        if (solGateTicks > 0 && --solGateTicks == 0) solGateRamp = 0;
        if (antimatterTicks > 0) antimatterTicks--;
        if (wormholeTicks > 0 && --wormholeTicks == 0) { wormholeEntry = null; wormholeExit = null; wormholeUses = 0; }
        if (wormholeTeleportCooldown > 0) wormholeTeleportCooldown--;
        if (molPrimeTicks > 0 && --molPrimeTicks == 0) { molPrimeOrigin = null; molPrimeRadius = 0f; }
        if (moltTicks > 0) moltTicks--;
        if (miasmaTicks > 0) miasmaTicks--;
        if (triumphRegenTicks > 0) triumphRegenTicks--;
        if (wordwardenTicks > 0) wordwardenTicks--;
        if (pageflightTicks > 0) pageflightTicks--;
        tickPoints(shrapnelVortexes);
        if (shieldSatelliteTicks > 0) shieldSatelliteTicks--;
        if (blazeArtilleryTicks > 0 && --blazeArtilleryTicks == 0) { blazeArtilleryCenter = null; blazeArtilleryCombo = 0; }
        if (dispensaryTicks > 0 && --dispensaryTicks == 0) dispensaryCenter = null;
        if (temporalAnchorTicks > 0) temporalAnchorTicks--;
        if (rhinoChargeWindowTicks > 0 && --rhinoChargeWindowTicks == 0) rhinoChargeCombo = 0;
        if (ironSkinForgeTicks > 0) ironSkinForgeTicks--;
        if (hallOfMirrorsTicks > 0) hallOfMirrorsTicks--;
        tickPoints(sleightJewels);
        if (eclipseTicks > 0 && --eclipseTicks == 0) eclipseLockedMode = 0;
        if (prismTicks > 0 && --prismTicks == 0) prismCenter = null;

        if (magLootShieldCooldown > 0) magLootShieldCooldown--;
        if (lavosElementCooldown > 0) lavosElementCooldown--;
        if (wukongImmortalCooldown > 0) wukongImmortalCooldown--;
        if (calibanAdaptiveStacks > 0) {
            if (calibanAdaptiveDecayTicks > 0) calibanAdaptiveDecayTicks--;
            else {
                calibanAdaptiveStacks = Math.max(0, calibanAdaptiveStacks - 1);
                calibanAdaptiveDecayTicks = 40;
            }
        }
    }

    private static void tickPoints(List<TimedPoint> list) {
        if (list.isEmpty()) return;
        Iterator<TimedPoint> it = list.iterator();
        while (it.hasNext()) {
            TimedPoint pt = it.next();
            if (--pt.ticks <= 0) it.remove();
        }
    }

    public int infernalisTicks() { return infernalisTicks; }
    public void setInfernalisTicks(int ticks) { this.infernalisTicks = Math.max(0, ticks); }

    public int remediumInvulnTicks() { return remediumInvulnTicks; }
    public void setRemediumInvulnTicks(int ticks) { this.remediumInvulnTicks = Math.max(0, ticks); }

    public int brimstoneTicks() { return brimstoneTicks; }
    public Vec3 brimstoneCenter() { return brimstoneCenter; }
    public void setBrimstone(Vec3 center, int ticks) { this.brimstoneCenter = center; this.brimstoneTicks = Math.max(0, ticks); }

    public int slashDashInvulnTicks() { return slashDashInvulnTicks; }
    public void setSlashDashInvulnTicks(int ticks) { this.slashDashInvulnTicks = Math.max(0, ticks); }

    public int magnetizeTicks() { return magnetizeTicks; }
    public Vec3 magnetizeCenter() { return magnetizeCenter; }
    public float magnetizeStoredDamage() { return magnetizeStoredDamage; }
    public void addMagnetizeDamage(float dmg) { this.magnetizeStoredDamage += Math.max(0f, dmg); }
    public void setMagnetize(Vec3 center, int ticks) {
        this.magnetizeCenter = center;
        this.magnetizeTicks = Math.max(0, ticks);
        if (ticks > 0 && center != null) this.magnetizeStoredDamage = 0f;
    }

    public int voltSpeedTicks() { return voltSpeedTicks; }
    public void setVoltSpeedTicks(int ticks) { this.voltSpeedTicks = Math.max(0, ticks); }

    public int voltShieldTicks() { return voltShieldTicks; }
    public Vec3 voltShieldPos() { return voltShieldPos; }
    public Vec3 voltShieldDir() { return voltShieldDir; }
    public boolean isVoltShieldCarried() { return voltShieldCarried; }
    public void setVoltShieldCarried(boolean carried) { this.voltShieldCarried = carried; }
    public void setVoltShield(Vec3 pos, Vec3 dir, int ticks) {
        this.voltShieldPos = pos;
        this.voltShieldDir = dir;
        this.voltShieldTicks = Math.max(0, ticks);
        if (ticks <= 0) this.voltShieldCarried = false;
    }

    public UUID mindControlTargetUuid() { return mindControlTargetUuid; }
    public int mindControlTicks() { return mindControlTicks; }
    public float mindControlBonusMult() { return mindControlBonusMult; }
    public void startMindControl(UUID target, int ticks) {
        this.mindControlTargetUuid = target;
        this.mindControlTicks = Math.max(0, ticks);
        this.mindControlBonusMult = 1.0f;
    }
    public void pumpMindControlDamage(float dmg) {
        this.mindControlBonusMult = Math.min(4.0f, this.mindControlBonusMult + dmg * 0.06f);
    }

    public int chaosTicks() { return chaosTicks; }
    public Vec3 chaosCenter() { return chaosCenter; }
    public void setChaos(Vec3 center, int ticks) { this.chaosCenter = center; this.chaosTicks = Math.max(0, ticks); }

    public int absorbTicks() { return absorbTicks; }
    public float absorbedDamage() { return absorbedDamage; }
    public void startAbsorb(int ticks) { this.absorbTicks = Math.max(0, ticks); this.absorbedDamage = 0f; }
    public void addAbsorbedDamage(float dmg) { this.absorbedDamage += Math.max(0f, dmg); }
    public float consumeAbsorbedDamage() { float d = absorbedDamage; absorbedDamage = 0f; return d; }

    public int wrathfulCritTicks() { return wrathfulCritTicks; }
    public void setWrathfulCritTicks(int ticks) { this.wrathfulCritTicks = Math.max(0, ticks); }

    public int recompenseSelfStabs() { return recompenseSelfStabs; }
    public void queueRecompenseSelfStabs(int missedCount) {
        this.recompenseSelfStabs = Math.clamp(this.recompenseSelfStabs + Math.max(0, missedCount), 0, 12);
        this.recompenseStabDelay = 4;
    }
    public boolean pollNextRecompenseSelfStab() {
        if (recompenseSelfStabs <= 0 || recompenseStabDelay > 0) return false;
        recompenseSelfStabs--;
        recompenseStabDelay = 3;
        return true;
    }

    public Vec3 curseWaveOrigin() { return curseWaveOrigin; }
    public Vec3 curseWaveDir() { return curseWaveDir; }
    public int curseWaveTicks() { return curseWaveTicks; }
    public long curseGroupStamp() { return curseGroupStamp; }
    public void startCurseWave(Vec3 origin, Vec3 dir, int ticks, long stamp) {
        this.curseWaveOrigin = origin;
        this.curseWaveDir = dir;
        this.curseWaveTicks = Math.max(0, ticks);
        this.curseGroupStamp = stamp;
    }

    public int ukkoTicks() { return ukkoTicks; }
    public Vec3 ukkoCenter() { return ukkoCenter; }
    public void setUkko(Vec3 center, int ticks) { this.ukkoCenter = center; this.ukkoTicks = Math.max(0, ticks); }

    public int shroudTicks() { return shroudTicks; }
    public void setShroudTicks(int ticks) { this.shroudTicks = Math.max(0, ticks); }

    public int dynarAmbushTicks() { return dynarAmbushTicks; }
    public void setDynarAmbushTicks(int ticks) { this.dynarAmbushTicks = Math.max(0, ticks); }

    public int lycathHuntTicks() { return lycathHuntTicks; }
    public void setLycathHuntTicks(int ticks) { this.lycathHuntTicks = Math.max(0, ticks); }

    public int warcryTicks() { return warcryTicks; }
    public void setWarcryTicks(int ticks) { this.warcryTicks = Math.max(0, ticks); }

    public int snowGlobeTicks() { return snowGlobeTicks; }
    public Vec3 snowGlobeCenter() { return snowGlobeCenter; }
    public void setSnowGlobe(Vec3 center, int ticks) { this.snowGlobeCenter = center; this.snowGlobeTicks = Math.max(0, ticks); }

    public int inkwellTicks() { return inkwellTicks; }
    public Vec3 inkwellCenter() { return inkwellCenter; }
    public void setInkwell(Vec3 center, int ticks) { this.inkwellCenter = center; this.inkwellTicks = Math.max(0, ticks); }

    public int selfPortraitTicks() { return selfPortraitTicks; }
    public int selfPortraitStacks() { return selfPortraitStacks; }
    public void setSelfPortraitTicks(int ticks) { this.selfPortraitTicks = Math.max(0, ticks); this.selfPortraitStacks = Math.max(1, selfPortraitStacks); }
    public void addSelfPortraitStack() { this.selfPortraitStacks = Math.min(8, this.selfPortraitStacks + 1); }

    public int pleinAirSlamTicks() { return pleinAirSlamTicks; }
    public void setPleinAirSlamTicks(int ticks) { this.pleinAirSlamTicks = Math.max(0, ticks); }

    public int prismaticGemTicks() { return prismaticGemTicks; }
    public Vec3 prismaticGemCenter() { return prismaticGemCenter; }
    public void setPrismaticGem(Vec3 center, int ticks) { this.prismaticGemCenter = center; this.prismaticGemTicks = Math.max(0, ticks); }
    public int nextPrismaticElement() {
        int current = prismaticGemElementIndex;
        prismaticGemElementIndex = (prismaticGemElementIndex + 1) % 4;
        return current;
    }

    public int rallyPointTicks() { return rallyPointTicks; }
    public void setRallyPointTicks(int ticks) { this.rallyPointTicks = Math.max(0, ticks); }

    public int finalStandTicks() { return finalStandTicks; }
    public void setFinalStandTicks(int ticks) { this.finalStandTicks = Math.max(0, ticks); }

    public int arcsphereTicks() { return arcsphereTicks; }
    public Vec3 arcsphereCenter() { return arcsphereCenter; }
    public void setArcsphere(Vec3 center, int ticks) { this.arcsphereCenter = center; this.arcsphereTicks = Math.max(0, ticks); }

    public int coilHorizonTicks() { return coilHorizonTicks; }
    public Vec3 coilHorizonCenter() { return coilHorizonCenter; }
    public void setCoilHorizon(Vec3 center, int ticks) { this.coilHorizonCenter = center; this.coilHorizonTicks = Math.max(0, ticks); }

    public int cathodeGraceTicks() { return cathodeGraceTicks; }
    public void setCathodeGraceTicks(int ticks) { this.cathodeGraceTicks = Math.max(0, ticks); }

    public int rotorswellTicks() { return rotorswellTicks; }
    public void setRotorswellTicks(int ticks) { this.rotorswellTicks = Math.max(0, ticks); }

    public int razorGyreTicks() { return razorGyreTicks; }
    public Vec3 razorGyreDir() { return razorGyreDir; }
    public void setRazorGyre(Vec3 dir, int ticks) { this.razorGyreDir = dir; this.razorGyreTicks = Math.max(0, ticks); }

    public int progenyTicks() { return progenyTicks; }
    public Vec3 progenyCenter() { return progenyCenter; }
    public void setProgeny(Vec3 center, int ticks) { this.progenyCenter = center; this.progenyTicks = Math.max(0, ticks); }

    public int merulinaTicks() { return merulinaTicks; }
    public void setMerulinaTicks(int ticks) { this.merulinaTicks = Math.max(0, ticks); }

    public int aquabladesTicks() { return aquabladesTicks; }
    public void setAquabladesTicks(int ticks) { this.aquabladesTicks = Math.max(0, ticks); }

    public int riptideTicks() { return riptideTicks; }
    public Vec3 riptideCenter() { return riptideCenter; }
    public void setRiptide(Vec3 center, int ticks) { this.riptideCenter = center; this.riptideTicks = Math.max(0, ticks); }

    public int vialRushTicks() { return vialRushTicks; }
    public Vec3 vialRushDir() { return vialRushDir; }
    public void setVialRush(Vec3 dir, int ticks) { this.vialRushDir = dir; this.vialRushTicks = Math.max(0, ticks); }

    public int vialPoolTicks() { return vialPoolTicks; }
    public Vec3 vialPoolCenter() { return vialPoolCenter; }
    public void setVialPool(Vec3 center, int ticks) { this.vialPoolCenter = center; this.vialPoolTicks = Math.max(0, ticks); }

    public int lavosImbuedElement() { return lavosImbuedElement; }
    public void setLavosImbuedElement(int elem) { this.lavosImbuedElement = elem; }
    public int consumeLavosImbuedElement() {
        int e = this.lavosImbuedElement;
        this.lavosImbuedElement = -1;
        return e;
    }

    public int celestialTwinTicks() { return celestialTwinTicks; }
    public Vec3 twinPos() { return twinPos; }
    public void setTwinPos(Vec3 pos) { this.twinPos = pos; }
    public UUID twinMarkUuid() { return twinMarkUuid; }
    public void setTwinMarkUuid(UUID id) { this.twinMarkUuid = id; }
    public void setCelestialTwinTicks(int ticks) { this.celestialTwinTicks = Math.max(0, ticks); }

    public int cloudWalkerTicks() { return cloudWalkerTicks; }
    public Vec3 cloudWalkerLastPos() { return cloudWalkerLastPos; }
    public void setCloudWalkerLastPos(Vec3 pos) { this.cloudWalkerLastPos = pos; }
    public void setCloudWalkerTicks(int ticks) { this.cloudWalkerTicks = Math.max(0, ticks); }

    public int defyTicks() { return defyTicks; }
    public float defyAbsorbed() { return defyAbsorbed; }
    public void startDefy(int ticks) { this.defyTicks = Math.max(0, ticks); this.defyAbsorbed = 0f; }
    public void addDefyAbsorbed(float dmg) { this.defyAbsorbed += Math.max(0f, dmg); }
    public float consumeDefyAbsorbed() { float d = defyAbsorbed; defyAbsorbed = 0f; return d; }

    public int machRushTicks() { return machRushTicks; }
    public Vec3 machRushDir() { return machRushDir; }
    public void setMachRush(Vec3 dir, int ticks) { this.machRushDir = dir; this.machRushTicks = Math.max(0, ticks); }

    public int kineticPlatingTicks() { return kineticPlatingTicks; }
    public void setKineticPlatingTicks(int ticks) { this.kineticPlatingTicks = Math.max(0, ticks); }

    public Vec3 sunderCenter() { return sunderCenter; }
    public int sunderTicks() { return sunderTicks; }
    public int sunderMode() { return sunderMode; }
    public void setThermalSunder(Vec3 center, int mode, int ticks) {
        this.sunderCenter = center;
        this.sunderMode = mode;
        this.sunderTicks = Math.max(0, ticks);
    }

    public int redlineTicks() { return redlineTicks; }
    public void setRedlineTicks(int ticks) { this.redlineTicks = Math.max(0, ticks); }
    public float redlineCounter() { return redlineCounter; }
    public void addRedlineCounter(float delta) { this.redlineCounter = Math.clamp(this.redlineCounter + delta, 0f, 100f); }

    public List<TimedPoint> thrallPillars() { return thrallPillars; }
    public void addThrallPillar(Vec3 pos, int ticks) {
        if (thrallPillars.size() >= 6) thrallPillars.removeFirst();
        thrallPillars.add(new TimedPoint(pos, ticks));
    }

    public int danseMacabreTicks() { return danseMacabreTicks; }
    public void setDanseMacabreTicks(int ticks) { this.danseMacabreTicks = Math.max(0, ticks); }

    public Vec3 reservoirPos() { return reservoirPos; }
    public int reservoirTicks() { return reservoirTicks; }
    public void setReservoir(Vec3 pos, int ticks) { this.reservoirPos = pos; this.reservoirTicks = Math.max(0, ticks); }

    public int wilOWispTicks() { return wilOWispTicks; }
    public Vec3 wilOWispPos() { return wilOWispPos; }
    public Vec3 wilOWispVel() { return wilOWispVel; }
    public void setWilOWisp(Vec3 pos, Vec3 vel, int ticks) {
        this.wilOWispPos = pos;
        this.wilOWispVel = vel;
        this.wilOWispTicks = Math.max(0, ticks);
    }

    public int solGateTicks() { return solGateTicks; }
    public void setSolGateTicks(int ticks) { this.solGateTicks = Math.max(0, ticks); if (ticks <= 0) this.solGateRamp = 0; }
    public int nextSolGateRamp() {
        solGateRamp = Math.min(12, solGateRamp + 1);
        return solGateRamp;
    }

    public int nullStarCharges() { return nullStarCharges; }
    public void setNullStarCharges(int charges) { this.nullStarCharges = Math.clamp(charges, 0, 18); }

    public Vec3 antimatterPos() { return antimatterPos; }
    public int antimatterTicks() { return antimatterTicks; }
    public float antimatterAbsorbed() { return antimatterAbsorbed; }
    public void startAntimatterDrop(Vec3 pos, int ticks) {
        this.antimatterPos = pos;
        this.antimatterTicks = Math.max(0, ticks);
        this.antimatterAbsorbed = 0f;
    }
    public void updateAntimatterPos(Vec3 pos) { this.antimatterPos = pos; }
    public void addAntimatterAbsorbed(float dmg) { this.antimatterAbsorbed += Math.max(0f, dmg); }
    public void clearAntimatterDrop() {
        this.antimatterPos = null;
        this.antimatterTicks = 0;
        this.antimatterAbsorbed = 0f;
    }

    public Vec3 wormholeEntry() { return wormholeEntry; }
    public Vec3 wormholeExit() { return wormholeExit; }
    public int wormholeTicks() { return wormholeTicks; }
    public void setWormhole(Vec3 entry, Vec3 exit, int ticks, int uses) {
        this.wormholeEntry = entry;
        this.wormholeExit = exit;
        this.wormholeTicks = Math.max(0, ticks);
        this.wormholeUses = Math.max(0, uses);
        this.wormholeTeleportCooldown = 14;
    }
    public boolean consumeWormholeUse() {
        if (wormholeTeleportCooldown > 0 || wormholeUses <= 0) return false;
        wormholeUses--;
        wormholeTeleportCooldown = 16;
        if (wormholeUses <= 0) {
            wormholeTicks = 0;
            wormholeEntry = null;
            wormholeExit = null;
        }
        return true;
    }

    public Vec3 molPrimeOrigin() { return molPrimeOrigin; }
    public float molPrimeRadius() { return molPrimeRadius; }
    public float molPrimeMaxRadius() { return molPrimeMaxRadius; }
    public boolean isMolPrimeSpeedMode() { return molPrimeSpeedMode; }
    public int molPrimeTicks() { return molPrimeTicks; }
    public void startMolecularPrime(Vec3 origin, float maxRadius, boolean speedMode, int ticks) {
        this.molPrimeOrigin = origin;
        this.molPrimeRadius = 1.5f;
        this.molPrimeMaxRadius = maxRadius;
        this.molPrimeSpeedMode = speedMode;
        this.molPrimeTicks = Math.max(0, ticks);
    }
    public void setMolPrimeRadius(float r) { this.molPrimeRadius = r; }

    public float sporeDamagePerTick() { return sporeDamagePerTick; }
    public void adjustSporeDamage(float delta) {
        this.sporeDamagePerTick = Math.clamp(this.sporeDamagePerTick + delta, 2.5f, 18.0f);
    }

    public Vec3 moltCenter() { return moltCenter; }
    public int moltTicks() { return moltTicks; }
    public float moltAbsorbed() { return moltAbsorbed; }
    public void startMolt(Vec3 center, int ticks) {
        this.moltCenter = center;
        this.moltTicks = Math.max(0, ticks);
        this.moltAbsorbed = 0f;
    }
    public void addMoltAbsorbed(float dmg) { this.moltAbsorbed += Math.max(0f, dmg); }
    public float clearMolt() {
        float d = moltAbsorbed;
        moltCenter = null;
        moltTicks = 0;
        moltAbsorbed = 0f;
        return d;
    }

    public int miasmaTicks() { return miasmaTicks; }
    public void setMiasmaTicks(int ticks) { this.miasmaTicks = Math.max(0, ticks); }

    public void pushVerse(int verseType) {
        if (this.verseSlot1 == 0) {
            this.verseSlot1 = verseType;
        } else if (this.verseSlot2 == 0) {
            this.verseSlot2 = verseType;
        } else {
            this.verseSlot1 = this.verseSlot2;
            this.verseSlot2 = verseType;
        }
    }
    public int verseSlot1() { return verseSlot1; }
    public int verseSlot2() { return verseSlot2; }
    public boolean hasTwoVerses() { return verseSlot1 != 0 && verseSlot2 != 0; }
    public void clearVerses() { this.verseSlot1 = 0; this.verseSlot2 = 0; }

    public String verseSequenceHud() {
        String s1 = verseSlot1 == 1 ? "Light" : (verseSlot1 == 2 ? "Dark" : "-");
        String s2 = verseSlot2 == 1 ? "Light" : (verseSlot2 == 2 ? "Dark" : "-");
        if (!hasTwoVerses()) return "[" + s1 + " | " + s2 + "]";
        String finale = (verseSlot1 == 1 && verseSlot2 == 1) ? "Triumph"
                : ((verseSlot1 == 2 && verseSlot2 == 2) ? "Tragedy"
                : ((verseSlot1 == 1 && verseSlot2 == 2) ? "Wordwarden" : "Pageflight"));
        return "[" + s1 + " + " + s2 + "] -> Final Verse: " + finale + " Ready";
    }

    public int lastFinalVerseKind() { return lastFinalVerseKind; }
    public void setLastFinalVerseKind(int kind) { this.lastFinalVerseKind = kind; }

    public int triumphRegenTicks() { return triumphRegenTicks; }
    public void setTriumphRegenTicks(int ticks) { this.triumphRegenTicks = Math.max(0, ticks); }

    public int wordwardenTicks() { return wordwardenTicks; }
    public void setWordwardenTicks(int ticks) { this.wordwardenTicks = Math.max(0, ticks); }

    public int pageflightTicks() { return pageflightTicks; }
    public void setPageflightTicks(int ticks) { this.pageflightTicks = Math.max(0, ticks); }

    public List<TimedPoint> shrapnelVortexes() { return shrapnelVortexes; }
    public void addShrapnelVortex(Vec3 pos, int ticks) {
        if (shrapnelVortexes.size() >= 6) shrapnelVortexes.removeFirst();
        shrapnelVortexes.add(new TimedPoint(pos, ticks));
    }

    public int shieldSatelliteTicks() { return shieldSatelliteTicks; }
    public void setShieldSatelliteTicks(int ticks) { this.shieldSatelliteTicks = Math.max(0, ticks); }

    public int blazeArtilleryTicks() { return blazeArtilleryTicks; }
    public Vec3 blazeArtilleryCenter() { return blazeArtilleryCenter; }
    public void setBlazeArtillery(Vec3 center, int ticks) {
        this.blazeArtilleryCenter = center;
        this.blazeArtilleryTicks = Math.max(0, ticks);
        this.blazeArtilleryCombo = 0;
    }
    public int addBlazeArtilleryHits(int hits) {
        blazeArtilleryCombo = Math.min(16, blazeArtilleryCombo + Math.max(1, hits));
        return blazeArtilleryCombo;
    }

    public int dispensaryTicks() { return dispensaryTicks; }
    public Vec3 dispensaryCenter() { return dispensaryCenter; }
    public void setDispensary(Vec3 center, int ticks) { this.dispensaryCenter = center; this.dispensaryTicks = Math.max(0, ticks); }

    public int temporalAnchorTicks() { return temporalAnchorTicks; }
    public Vec3 temporalAnchorPos() { return temporalAnchorPos; }
    public float temporalAnchorHp() { return temporalAnchorHp; }
    public float temporalAnchorEnergy() { return temporalAnchorEnergy; }
    public float temporalAccumDamage() { return temporalAccumDamage; }
    public void startTemporalAnchor(Vec3 pos, float hp, float curEnergy, int ticks) {
        this.temporalAnchorPos = pos;
        this.temporalAnchorHp = hp;
        this.temporalAnchorEnergy = curEnergy;
        this.temporalAccumDamage = 0f;
        this.temporalAnchorTicks = Math.max(0, ticks);
    }
    public void addTemporalDamage(float dmg) { this.temporalAccumDamage += Math.max(0f, dmg); }
    public void clearTemporalAnchor() {
        this.temporalAnchorTicks = 0;
        this.temporalAnchorPos = null;
        this.temporalAccumDamage = 0f;
    }

    public int advanceRhinoChargeCombo() {
        rhinoChargeCombo = Math.min(3, rhinoChargeCombo + 1);
        rhinoChargeWindowTicks = 70;
        return rhinoChargeCombo;
    }

    public int ironSkinForgeTicks() { return ironSkinForgeTicks; }
    public void startIronSkinForge(int ticks) {
        this.ironSkinForgeTicks = Math.max(0, ticks);
        this.ironSkinForgeAbsorbed = 0f;
    }
    public void addIronSkinForgeDamage(float dmg) { this.ironSkinForgeAbsorbed += Math.max(0f, dmg); }
    public float consumeIronSkinForgeDamage() {
        float d = ironSkinForgeAbsorbed;
        ironSkinForgeAbsorbed = 0f;
        ironSkinForgeTicks = 0;
        return d;
    }

    public int hallOfMirrorsTicks() { return hallOfMirrorsTicks; }
    public void setHallOfMirrorsTicks(int ticks) { this.hallOfMirrorsTicks = Math.max(0, ticks); }

    public List<TimedPoint> sleightJewels() { return sleightJewels; }
    public void addSleightJewel(Vec3 pos, int ticks) {
        if (sleightJewels.size() >= 8) sleightJewels.removeFirst();
        sleightJewels.add(new TimedPoint(pos, ticks));
    }

    public int eclipseTicks() { return eclipseTicks; }
    public int eclipseLockedMode() { return eclipseLockedMode; }
    public void setEclipse(int ticks, int lockedMode) {
        this.eclipseTicks = Math.max(0, ticks);
        this.eclipseLockedMode = lockedMode;
    }

    public int prismTicks() { return prismTicks; }
    public Vec3 prismCenter() { return prismCenter; }
    public void setPrism(Vec3 center, int ticks) { this.prismCenter = center; this.prismTicks = Math.max(0, ticks); }

    public float voltStaticCharge() { return voltStaticCharge; }
    public void addVoltStaticCharge(float amount) { this.voltStaticCharge = Math.min(150.0f, Math.max(0.0f, this.voltStaticCharge + amount)); }
    public float consumeVoltStaticCharge() { float c = voltStaticCharge; voltStaticCharge = 0.0f; return c; }

    public Vec3 lastPosition() { return lastPosition; }
    public void setLastPosition(Vec3 pos) { this.lastPosition = pos; }

    public int incrementKullervoHits() {
        kullervoHitCounter = (kullervoHitCounter + 1) % 3;
        return kullervoHitCounter;
    }

    public boolean tryConsumeMagLootShield() {
        if (magLootShieldCooldown > 0) return false;
        magLootShieldCooldown = 80;
        return true;
    }

    public int citrineKillStacks() { return citrineKillStacks; }
    public void addCitrineKillStack() { this.citrineKillStacks = Math.min(15, this.citrineKillStacks + 1); }

    public int calibanAdaptiveStacks() { return calibanAdaptiveStacks; }
    public void addCalibanAdaptiveStack() {
        this.calibanAdaptiveStacks = Math.min(5, this.calibanAdaptiveStacks + 1);
        this.calibanAdaptiveDecayTicks = 100;
    }

    public boolean updateYareliMovement(boolean moving) {
        if (moving) {
            yareliIdleTicks = 0;
            yareliMoveTicks = Math.min(60, yareliMoveTicks + 1);
        } else {
            yareliIdleTicks++;
            if (yareliIdleTicks >= 20) yareliMoveTicks = 0;
        }
        return yareliMoveTicks >= 30;
    }
    public boolean isYareliCriticalFlowActive() { return yareliMoveTicks >= 30; }

    public boolean tryConsumeLavosElement() {
        if (lavosElementCooldown > 0) return false;
        lavosElementCooldown = 60;
        return true;
    }
    public int nextLavosElement() {
        int current = lavosElementIndex;
        lavosElementIndex = (lavosElementIndex + 1) % 4;
        return current;
    }

    public boolean tryTriggerWukongImmortal() {
        if (wukongImmortalCooldown > 0) return false;
        wukongImmortalCooldown = 1200;
        return true;
    }

    public float gaussBattery() { return gaussBattery; }
    public void addGaussBattery(float delta) { this.gaussBattery = Math.clamp(this.gaussBattery + delta, 0f, 100f); }
}
