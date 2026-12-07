package com.jax.destiny2mc.subclass;

import com.jax.destiny2mc.ageless.WeaponVisuals;
import com.jax.destiny2mc.ageless.fx.EffectProfile;
import com.jax.destiny2mc.ageless.fx.VoxelCue;
import com.jax.destiny2mc.ageless.fx.VoxelEffects;
import com.jax.destiny2mc.attachment.ModAttachments;
import com.jax.destiny2mc.attachment.PlayerSubclassData;
import com.jax.destiny2mc.binder.ActiveAbilities;
import com.jax.destiny2mc.frontier.CombatRules;
import com.jax.destiny2mc.frontier.FrontierProjectile;
import com.jax.destiny2mc.item.DestinyGunItem;
import com.jax.destiny2mc.marathon.MarathonWeapons;
import com.jax.destiny2mc.network.SubclassActionPayload;
import com.jax.destiny2mc.network.SyncSubclassAttachmentPayload;
import com.jax.destiny2mc.network.UpdateSubclassLoadoutPayload;
import com.jax.destiny2mc.progression.ProgressionItems;
import com.jax.destiny2mc.status.ActiveStatusEngine;
import com.jax.destiny2mc.status.StatusType;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Server-authoritative Subclass 3.0 & Prismatic Transcendence combat engine.
 * Owns PLAYER_SUBCLASS attachment synchronization, loadout swap validation, Super/cooldown/Transcendence
 * tick progression, Aspect input modifiers, and Fragment/Facet combat triggers.
 */
@EventBusSubscriber(modid = "destiny2mc")
public final class SubclassCombatEngine {
    private static final int TRANSCENDENCE_INITIAL_TICKS = 360; // 18.0s
    private static final int TRANSCENDENCE_CAP_TICKS = 520;     // 26.0s cumulative max

    private static final Set<String> CLASS_ASPECTS = Set.of(
            "hellion", "child_of_the_old_gods", "weavers_call", "tempest_conduct"
    );
    private static final Set<String> GRENADE_ASPECTS = Set.of(
            "bleak_watcher", "gunpowder_gamble_aspect", "chaos_accelerant",
            "touch_of_thunder", "mindspun_invocation"
    );
    private static final Set<String> MELEE_ASPECTS = Set.of(
            "consecration", "lightning_surge", "flechette_storm", "howl_of_the_storm"
    );

    private SubclassCombatEngine() {}

    public static PlayerSubclassData data(ServerPlayer player) {
        return player.getData(ModAttachments.PLAYER_SUBCLASS.get());
    }

    public static void sync(ServerPlayer player) {
        sync(player, "");
    }

    public static void sync(ServerPlayer player, String notice) {
        if (player == null || player.connection == null) return;
        PacketDistributor.sendToPlayer(player, new SyncSubclassAttachmentPayload(data(player), notice == null ? "" : notice));
    }

    public static String equippedJump(ServerPlayer player) {
        return data(player).activeLoadout().jumpId().getPath();
    }

    public static boolean hasAspectOrFragment(ServerPlayer player, String idPath) {
        PlayerSubclassData d = data(player);
        SubclassDefinition def = d.activeDefinition();
        SubclassLoadout l = d.activeLoadout();
        if (l.hasAspect(idPath)) return true;
        int cap = def.computeFragmentSlotCap(l.aspects());
        List<ResourceLocation> frags = l.fragments();
        for (int i = 0; i < Math.min(cap, frags.size()); i++) {
            if (frags.get(i).getPath().equals(idPath)) return true;
        }
        return false;
    }

    // -------------------------------------------------------------------------
    // Lifecycle Synchronization (Login, Respawn, Dimension Change)
    // -------------------------------------------------------------------------
    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            refreshMaxCooldowns(sp, data(sp));
            sync(sp);
        }
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            PlayerSubclassData d = data(sp);
            d.setSuperActive(0, 0);
            d.setTranscendenceActive(0, TRANSCENDENCE_INITIAL_TICKS);
            refreshMaxCooldowns(sp, d);
            sync(sp);
        }
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            sync(sp);
        }
    }

    // -------------------------------------------------------------------------
    // Server Validation & Loadout Mutations
    // -------------------------------------------------------------------------
    public static void handleLoadoutUpdate(ServerPlayer player, UpdateSubclassLoadoutPayload payload) {
        PlayerSubclassData d = data(player);

        if (payload.actionMode() == UpdateSubclassLoadoutPayload.MODE_SAVE_PRESET) {
            int idx = Math.clamp(payload.presetSlot(), 0, 3);
            d.saveToPreset(idx);
            char letter = (char) ('A' + idx);
            sync(player, "Saved active loadout to Preset [" + letter + "].");
            return;
        }

        if (d.isMidSuper() || d.isTranscendent()) {
            String msg = "Cannot swap Subclass or abilities while Super or Transcendence is active.";
            player.displayClientMessage(Component.literal(msg).withStyle(ChatFormatting.RED), true);
            sync(player, msg);
            return;
        }

        ResourceLocation targetSubId;
        SubclassLoadout candidate;
        if (payload.actionMode() == UpdateSubclassLoadoutPayload.MODE_LOAD_PRESET) {
            int idx = Math.clamp(payload.presetSlot(), 0, 3);
            PlayerSubclassData.PresetSlot ps = d.presets().get(idx);
            targetSubId = ps.subclassId();
            candidate = ps.loadout();
            d.setActivePreset(idx);
        } else {
            targetSubId = payload.subclassId();
            candidate = payload.loadout();
        }

        SubclassDefinition targetDef = SubclassRegistry.get(targetSubId);
        if (targetDef == null || !d.isSubclassUnlocked(targetSubId)) {
            sync(player, "Subclass is locked or unrecognized.");
            return;
        }

        SubclassLoadout validated = targetDef.validateStrict(candidate);
        if (validated == null) {
            sync(player, "Invalid ability, Aspect, or Fragment capacity selection.");
            return;
        }

        boolean subclassChanged = !d.activeSubclass().equals(targetDef.id());
        SubclassLoadout previous = d.activeLoadout();

        d.setActiveSubclass(targetDef.id());
        d.putLoadout(targetDef.id(), validated);
        refreshMaxCooldowns(player, d);

        if (subclassChanged) {
            d.setSuperEnergy(0);
            d.setLightTranscendence(0);
            d.setDarkTranscendence(0);
            d.setSuperActive(0, 0);
            d.setTranscendenceActive(0, TRANSCENDENCE_INITIAL_TICKS);
            d.setGrenadeCdTicks(d.grenadeMaxCdTicks());
            d.setMeleeCdTicks(d.meleeMaxCdTicks());
            d.setClassCdTicks(d.classMaxCdTicks());
            sync(player, "Attuned to " + targetDef.displayName() + " (Super & ability meters drained).");
            return;
        }

        // Same subclass: reset ONLY the modified slot(s)
        if (!previous.superId().equals(validated.superId())) {
            d.setSuperEnergy(0);
        }
        boolean resetGrenade = !previous.grenadeId().equals(validated.grenadeId())
                || !previous.transcendentGrenadeId().equals(validated.transcendentGrenadeId());
        boolean resetMelee = !previous.meleeId().equals(validated.meleeId());
        boolean resetClass = !previous.classAbilityId().equals(validated.classAbilityId());

        if (!previous.aspects().equals(validated.aspects())) {
            Set<ResourceLocation> diff = new HashSet<>(previous.aspects());
            diff.addAll(validated.aspects());
            for (ResourceLocation rl : diff) {
                boolean inPrev = previous.aspects().contains(rl);
                boolean inNext = validated.aspects().contains(rl);
                if (inPrev != inNext) {
                    String path = rl.getPath();
                    if (GRENADE_ASPECTS.contains(path)) resetGrenade = true;
                    if (MELEE_ASPECTS.contains(path)) resetMelee = true;
                    if (CLASS_ASPECTS.contains(path)) resetClass = true;
                }
            }
        }

        if (resetGrenade) d.setGrenadeCdTicks(d.grenadeMaxCdTicks());
        if (resetMelee) d.setMeleeCdTicks(d.meleeMaxCdTicks());
        if (resetClass) d.setClassCdTicks(d.classMaxCdTicks());

        sync(player, "Updated " + targetDef.displayName() + " configuration.");
    }

    public static void refreshMaxCooldowns(ServerPlayer player, PlayerSubclassData d) {
        SubclassDefinition def = d.activeDefinition();
        SubclassLoadout l = d.activeLoadout();
        StatDeltas deltas = def.computeTotalDeltas(l);

        SubclassPerkEntry grn = SubclassDefinition.findInPool(def.grenades(), l.grenadeId());
        SubclassPerkEntry mel = SubclassDefinition.findInPool(def.melees(), l.meleeId());
        SubclassPerkEntry cls = SubclassDefinition.findInPool(def.classAbilities(), l.classAbilityId());

        int gMax = Math.max(80, Math.round((grn != null ? grn.baseCooldownTicks() : 400) * deltas.grenadeCooldownMultiplier()));
        int mMax = Math.max(80, Math.round((mel != null ? mel.baseCooldownTicks() : 300) * deltas.meleeCooldownMultiplier()));
        int cMax = Math.max(80, Math.round((cls != null ? cls.baseCooldownTicks() : 480) * deltas.classCooldownMultiplier()));

        d.setGrenadeCooldown(Math.min(d.grenadeCdTicks(), gMax), gMax);
        d.setMeleeCooldown(Math.min(d.meleeCdTicks(), mMax), mMax);
        d.setClassCooldown(Math.min(d.classCdTicks(), cMax), cMax);
    }

    // -------------------------------------------------------------------------
    // Combat Action Inputs ([Z], [X] Tap/Hold, [C], [V], [B], [G])
    // -------------------------------------------------------------------------
    public static void handleActionInput(ServerPlayer player, int actionType) {
        if (!player.isAlive() || player.isSpectator()) return;
        PlayerSubclassData d = data(player);
        SubclassDefinition def = d.activeDefinition();
        SubclassLoadout l = d.activeLoadout();

        switch (actionType) {
            case SubclassActionPayload.ACTION_CYCLE_PRESET -> {
                int nextIdx = (d.activePreset() + 1) % 4;
                handleLoadoutUpdate(player, new UpdateSubclassLoadoutPayload(
                        UpdateSubclassLoadoutPayload.MODE_LOAD_PRESET, nextIdx,
                        d.activeSubclass(), l));
                char letter = (char) ('A' + nextIdx);
                player.displayClientMessage(Component.literal("Preset [" + letter + "]: " + d.activeDefinition().displayName())
                        .withStyle(ChatFormatting.AQUA), true);
            }
            case SubclassActionPayload.ACTION_SUPER -> castSuper(player, d, def, l);
            case SubclassActionPayload.ACTION_GRENADE_TAP -> castGrenade(player, d, def, l, false);
            case SubclassActionPayload.ACTION_GRENADE_HOLD -> castGrenade(player, d, def, l, true);
            case SubclassActionPayload.ACTION_MELEE -> castMelee(player, d, def, l);
            case SubclassActionPayload.ACTION_CLASS -> castClassAbility(player, d, def, l);
            case SubclassActionPayload.ACTION_TRANSCEND -> activateTranscendence(player, d, def);
            default -> {}
        }
    }

    private static void castSuper(ServerPlayer player, PlayerSubclassData d, SubclassDefinition def, SubclassLoadout l) {
        if (d.isMidSuper()) return;
        if (!player.isCreative() && d.superEnergy() < 1000) {
            player.displayClientMessage(Component.literal("Super Charging (" + (d.superEnergy() / 10) + "%)")
                    .withStyle(ChatFormatting.GRAY), true);
            return;
        }
        String supId = l.superId().getPath();
        if (ActiveAbilities.cast(player, supId)) {
            d.setSuperEnergy(0);
            int activeDur = switch (supId) {
                case "well_of_radiance", "ward_of_dawn" -> 300;
                case "song_of_flame" -> 280;
                case "thundercrash" -> 36;
                default -> 40;
            };
            d.setSuperActive(activeDur, activeDur);
            player.level().playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.9f, 1.35f);
            sync(player);
        }
    }

    private static void castGrenade(ServerPlayer player, PlayerSubclassData d, SubclassDefinition def, SubclassLoadout l, boolean held) {
        if (!player.isCreative() && d.grenadeCdTicks() > 0) return;
        refreshMaxCooldowns(player, d);

        String castId;
        float potency = 1.0f;
        int cdTicks = d.grenadeMaxCdTicks();

        if (d.isTranscendent() && !SubclassLoadout.EMPTY_ID.equals(l.transcendentGrenadeId())) {
            castId = l.transcendentGrenadeId().getPath();
            cdTicks = Math.min(cdTicks, 240);
        } else if (held && l.hasAspect("bleak_watcher")) {
            castId = "bleak_watcher";
            cdTicks = Math.max(cdTicks, 480);
        } else if (held && l.hasAspect("gunpowder_gamble_aspect")) {
            castId = "gunpowder_gamble";
        } else {
            castId = l.grenadeId().getPath();
            if (held && (l.hasAspect("chaos_accelerant") || l.hasAspect("touch_of_thunder") || l.hasAspect("mindspun_invocation"))) {
                potency = 1.30f;
            }
        }

        player.getPersistentData().putFloat("aa_cast_potency_mult", potency);
        boolean ok;
        try {
            ok = ActiveAbilities.cast(player, castId);
        } finally {
            player.getPersistentData().putFloat("aa_cast_potency_mult", 1.0f);
        }

        if (ok) {
            if (held && l.hasAspect("touch_of_thunder")) {
                ActiveStatusEngine.apply(player, player, StatusType.BOLT_CHARGE, 3, 240);
            }
            if (held && l.hasAspect("mindspun_invocation")) {
                ActiveStatusEngine.apply(player, player, StatusType.WOVEN_MAIL, 1, 160);
                spawnThreadlings(player, player.position().add(0, 0.5, 0), 3);
            }
            if (hasAspectOrFragment(player, "thread_of_ascent")) {
                ActiveAbilities.accelerateHeldReload(player);
            }
            if (!player.isCreative()) {
                d.setGrenadeCdTicks(cdTicks);
            }
            recordHeartOfInmostLight(player);
            sync(player);
        }
    }

    private static void castMelee(ServerPlayer player, PlayerSubclassData d, SubclassDefinition def, SubclassLoadout l) {
        if (!player.isCreative() && d.meleeCdTicks() > 0) return;
        refreshMaxCooldowns(player, d);

        boolean sprintOrSlide = player.isSprinting()
                || (player.isCrouching() && player.getDeltaMovement().horizontalDistanceSqr() > 0.008);
        String castId = l.meleeId().getPath();
        if (sprintOrSlide) {
            if (l.hasAspect("consecration")) {
                castId = "consecration_slam";
            } else if (l.hasAspect("lightning_surge")) {
                castId = "lightning_surge";
            } else if (l.hasAspect("flechette_storm")) {
                castId = "flechette_storm";
            } else if (l.hasAspect("howl_of_the_storm")) {
                castId = "penumbral_blast";
            }
        }

        if (ActiveAbilities.cast(player, castId)) {
            if (sprintOrSlide && l.hasAspect("howl_of_the_storm")) {
                Vec3 front = player.position().add(player.getLookAngle().multiply(1, 0, 1).normalize().scale(2.6));
                VoxelEffects.emit(player.serverLevel(), VoxelCue.Kind.BURST, EffectProfile.STASIS, front, front, 2.8f);
                for (LivingEntity foe : player.serverLevel().getEntitiesOfClass(LivingEntity.class,
                        new AABB(front, front).inflate(3.5),
                        e -> e != player && e.isAlive() && CombatRules.canDamage(player, e))) {
                    ActiveStatusEngine.apply(player, foe, StatusType.STASIS_FREEZE, 1, 90);
                }
            }
            if (hasAspectOrFragment(player, "ember_of_torches") || hasAspectOrFragment(player, "facet_of_dawn")) {
                ActiveStatusEngine.apply(player, player, StatusType.RADIANT, 1, 140);
            }
            if (!player.isCreative()) {
                d.setMeleeCdTicks(d.meleeMaxCdTicks());
            }
            recordHeartOfInmostLight(player);
            sync(player);
        }
    }

    private static void castClassAbility(ServerPlayer player, PlayerSubclassData d, SubclassDefinition def, SubclassLoadout l) {
        if (!player.isCreative() && d.classCdTicks() > 0) return;
        refreshMaxCooldowns(player, d);

        String castId = l.classAbilityId().getPath();
        if (ActiveAbilities.cast(player, castId)) {
            if (l.hasAspect("hellion")) {
                ActiveAbilities.cast(player, "hellion_mortar");
            }
            if (l.hasAspect("child_of_the_old_gods")) {
                ActiveAbilities.cast(player, "void_soul");
            }
            if (l.hasAspect("weavers_call")) {
                spawnThreadlings(player, player.position().add(0, 0.4, 0), 3);
            }
            if (l.hasAspect("tempest_conduct")) {
                ActiveStatusEngine.apply(player, player, StatusType.AMPLIFIED, 1, 180);
                Vec3 origin = player.position().add(0, 0.8, 0);
                VoxelEffects.emit(player.serverLevel(), VoxelCue.Kind.RING, EffectProfile.ARC, origin, origin, 4.2f);
                for (LivingEntity foe : player.serverLevel().getEntitiesOfClass(LivingEntity.class,
                        player.getBoundingBox().inflate(4.5),
                        e -> e != player && e.isAlive() && CombatRules.canDamage(player, e))) {
                    ActiveStatusEngine.apply(player, foe, StatusType.JOLT, 1, 120);
                    foe.hurt(player.damageSources().playerAttack(player), 8.0f);
                }
            }
            if (!player.isCreative()) {
                d.setClassCdTicks(d.classMaxCdTicks());
            }
            recordHeartOfInmostLight(player);
            sync(player);
        }
    }

    private static void activateTranscendence(ServerPlayer player, PlayerSubclassData d, SubclassDefinition def) {
        if (!def.isSynthesis() || d.isTranscendent()) return;
        if (!player.isCreative() && (d.lightTranscendence() < 1000 || d.darkTranscendence() < 1000)) {
            player.displayClientMessage(Component.literal("Transcendence Requires Full Light & Darkness Bars")
                    .withStyle(ChatFormatting.LIGHT_PURPLE), true);
            return;
        }
        d.setLightTranscendence(0);
        d.setDarkTranscendence(0);
        d.setTranscendenceActive(TRANSCENDENCE_INITIAL_TICKS, TRANSCENDENCE_INITIAL_TICKS);
        d.setGrenadeCdTicks(0);
        d.setMeleeCdTicks(0);
        player.getPersistentData().putInt("aa_transcend_granted_total", TRANSCENDENCE_INITIAL_TICKS);

        Vec3 center = player.position().add(0, 0.9, 0);
        VoxelEffects.emit(player.serverLevel(), VoxelCue.Kind.RING, EffectProfile.RESONANCE, center, center, 4.0f);
        VoxelEffects.emit(player.serverLevel(), VoxelCue.Kind.BURST, EffectProfile.RESONANCE, center, center, 2.6f);
        player.level().playSound(null, player.blockPosition(), SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 0.55f, 1.55f);
        player.displayClientMessage(Component.literal("TRANSCENDENT: Grenade & Melee Empowered (3.5x Regen, +5% Weapon Dmg, 20% DR)")
                .withStyle(ChatFormatting.LIGHT_PURPLE), true);
        sync(player);
    }

    private static void spawnThreadlings(ServerPlayer owner, Vec3 origin, int count) {
        ServerLevel level = owner.serverLevel();
        List<LivingEntity> foes = level.getEntitiesOfClass(LivingEntity.class, new AABB(origin, origin).inflate(14.0),
                e -> e != owner && e.isAlive() && CombatRules.canDamage(owner, e));
        foes.sort(Comparator.comparingDouble(e -> e.distanceToSqr(origin)));
        for (int i = 0; i < count; i++) {
            LivingEntity seek = foes.isEmpty() ? null : foes.get(i % foes.size());
            double ang = (Math.PI * 2.0 * i) / Math.max(1, count);
            Vec3 dir = seek != null
                    ? seek.getBoundingBox().getCenter().subtract(origin).normalize()
                    : new Vec3(Math.cos(ang), 0.35, Math.sin(ang)).normalize();
            FrontierProjectile th = FrontierProjectile.launch(level, owner, origin, dir, 0.85f, 9.0f, 5, 6, 1.5f);
            if (seek != null) th.target(seek);
            WeaponVisuals.projectile(th, "strand");
        }
    }

    private static void recordHeartOfInmostLight(ServerPlayer player) {
        long now = player.level().getGameTime();
        int cur = player.getPersistentData().getLong("aa_hoil_until") > now
                ? player.getPersistentData().getInt("aa_hoil_stacks") : 0;
        player.getPersistentData().putInt("aa_hoil_stacks", Math.min(2, cur + 1));
        player.getPersistentData().putLong("aa_hoil_until", now + 100L);
    }

    // -------------------------------------------------------------------------
    // Cooldown, Super, and Transcendence Tick & Energy Helpers
    // -------------------------------------------------------------------------
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.isAlive() || player.isSpectator()) return;
        PlayerSubclassData d = data(player);
        SubclassDefinition def = d.activeDefinition();
        long now = player.level().getGameTime();
        boolean dirty = false;

        boolean songOfFlame = ActiveStatusEngine.has(player, StatusType.SONG_OF_FLAME_BUFF, now);
        boolean transcendent = d.isTranscendent();
        int gmStep = songOfFlame ? 4 : (transcendent ? 3 : 1);
        if (transcendent && now % 2L == 0L) {
            gmStep = 4; // Averages 3.5x recharge rate cleanly
        }
        if (hasAspectOrFragment(player, "into_the_fray") && ActiveStatusEngine.has(player, StatusType.WOVEN_MAIL, now)) {
            gmStep += 1;
        }
        if (player.getPersistentData().getLong("aa_shards_until") > now) {
            gmStep += 2;
        }

        int classStep = songOfFlame ? 3 : 1;
        if (hasAspectOrFragment(player, "facet_of_hope") && hasAnyElementalBuff(player, now)) {
            if (now % 5L < 2L) classStep += 1; // +40% Class Ability regeneration
        }

        if (d.grenadeCdTicks() > 0) {
            d.setGrenadeCdTicks(Math.max(0, d.grenadeCdTicks() - gmStep));
            if (d.grenadeCdTicks() == 0) dirty = true;
        }
        if (d.meleeCdTicks() > 0) {
            d.setMeleeCdTicks(Math.max(0, d.meleeCdTicks() - gmStep));
            if (d.meleeCdTicks() == 0) dirty = true;
        }
        if (d.classCdTicks() > 0) {
            d.setClassCdTicks(Math.max(0, d.classCdTicks() - classStep));
            if (d.classCdTicks() == 0) dirty = true;
        }

        if (d.superActiveTicks() > 0) {
            d.setSuperActive(d.superActiveTicks() - 1, d.superMaxTicks());
            if (d.superActiveTicks() == 0) dirty = true;
        }
        if (d.transcendenceActiveTicks() > 0) {
            d.setTranscendenceActive(d.transcendenceActiveTicks() - 1, d.transcendenceMaxTicks());
            if (d.transcendenceActiveTicks() == 0) dirty = true;
        }

        // Passive Super trickle every 20 ticks (1s) when not mid-Super
        if (now % 20L == 0L && !d.isMidSuper() && d.superEnergy() < 1000) {
            float mult = def.computeTotalDeltas(d.activeLoadout()).superGainMultiplier();
            int gain = Math.max(1, Math.round(2.5f * mult));
            int prev = d.superEnergy();
            d.setSuperEnergy(prev + gain);
            if ((prev < 1000 && d.superEnergy() >= 1000) || (now % 60L == 0L)) {
                dirty = true;
            }
        } else if (now % 40L == 0L && (d.grenadeCdTicks() > 0 || d.meleeCdTicks() > 0 || d.classCdTicks() > 0)) {
            dirty = true;
        }

        if (dirty) {
            sync(player);
        }
    }

    private static boolean hasAnyElementalBuff(ServerPlayer player, long now) {
        return ActiveStatusEngine.has(player, StatusType.RADIANT, now)
                || ActiveStatusEngine.has(player, StatusType.RESTORATION, now)
                || ActiveStatusEngine.has(player, StatusType.AMPLIFIED, now)
                || ActiveStatusEngine.has(player, StatusType.DEVOUR, now)
                || ActiveStatusEngine.has(player, StatusType.VOID_OVERSHIELD, now)
                || ActiveStatusEngine.has(player, StatusType.FROST_ARMOR, now)
                || ActiveStatusEngine.has(player, StatusType.WOVEN_MAIL, now);
    }

    public static void addSuperEnergy(ServerPlayer player, int basePoints) {
        if (player == null || basePoints <= 0) return;
        PlayerSubclassData d = data(player);
        if (d.isMidSuper()) return;
        float mult = d.activeDefinition().computeTotalDeltas(d.activeLoadout()).superGainMultiplier();
        int prev = d.superEnergy();
        d.setSuperEnergy(prev + Math.max(1, Math.round(basePoints * mult)));
        if (prev != d.superEnergy()) {
            if (prev < 1000 && d.superEnergy() >= 1000) {
                player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8f, 1.3f);
                player.displayClientMessage(Component.literal("SUPER CHARGED — Press [Z]").withStyle(ChatFormatting.GOLD), true);
            }
            sync(player);
        }
    }

    public static void addTranscendenceEnergy(ServerPlayer player, String elementKey, float damage, boolean killed) {
        if (player == null || damage <= 0.0f) return;
        PlayerSubclassData d = data(player);
        if (!d.activeDefinition().isSynthesis()) return;

        if (d.isTranscendent()) {
            if (killed) {
                int grantedSoFar = player.getPersistentData().getInt("aa_transcend_granted_total");
                int headroom = Math.max(0, TRANSCENDENCE_CAP_TICKS - grantedSoFar);
                if (headroom > 0) {
                    int extend = Math.min(40, headroom);
                    player.getPersistentData().putInt("aa_transcend_granted_total", grantedSoFar + extend);
                    int nextRem = Math.min(TRANSCENDENCE_CAP_TICKS, d.transcendenceActiveTicks() + extend);
                    d.setTranscendenceActive(nextRem, Math.max(d.transcendenceMaxTicks(), nextRem));
                    sync(player);
                }
            }
            return;
        }

        int rawPts = Math.clamp(Math.round(damage * 2.2f) + (killed ? 38 : 0), 4, 140);
        Alignment align = SubclassRegistry.resolveElementAlignment(elementKey);
        int prevL = d.lightTranscendence();
        int prevD = d.darkTranscendence();

        if (align == null) {
            // Kinetic Destiny weapons & Ballistic Marathon weapons charge BOTH Light and Darkness equally
            float graceMult = hasAspectOrFragment(player, "facet_of_grace") ? 1.45f : 1.0f;
            int both = Math.max(3, Math.round(rawPts * 0.72f * graceMult));
            d.setLightTranscendence(prevL + both);
            d.setDarkTranscendence(prevD + both);
        } else if (align == Alignment.LIGHT) {
            d.setLightTranscendence(prevL + rawPts);
        } else if (align == Alignment.DARKNESS) {
            d.setDarkTranscendence(prevD + rawPts);
        } else {
            int half = Math.max(3, rawPts / 2);
            d.setLightTranscendence(prevL + half);
            d.setDarkTranscendence(prevD + half);
        }

        if (prevL != d.lightTranscendence() || prevD != d.darkTranscendence()) {
            if ((prevL < 1000 || prevD < 1000) && d.lightTranscendence() >= 1000 && d.darkTranscendence() >= 1000) {
                player.level().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0f, 1.4f);
                player.displayClientMessage(Component.literal("TRANSCENDENCE READY — Press [B]").withStyle(ChatFormatting.LIGHT_PURPLE), true);
            }
            sync(player);
        }
    }

    public static void refreshMelee(ServerPlayer player) {
        if (player == null) return;
        PlayerSubclassData d = data(player);
        d.setMeleeCdTicks(0);
        sync(player);
    }

    public static void resetAllCooldowns(ServerPlayer player) {
        if (player == null) return;
        PlayerSubclassData d = data(player);
        d.setGrenadeCdTicks(0);
        d.setMeleeCdTicks(0);
        d.setClassCdTicks(0);
        d.setSuperEnergy(1000);
        if (d.activeDefinition().isSynthesis()) {
            d.setLightTranscendence(1000);
            d.setDarkTranscendence(1000);
        }
        sync(player);
    }

    public static void siphonAbilityCooldowns(ServerPlayer player, int ticks) {
        if (player == null || ticks <= 0) return;
        PlayerSubclassData d = data(player);
        d.setGrenadeCdTicks(Math.max(0, d.grenadeCdTicks() - ticks));
        d.setMeleeCdTicks(Math.max(0, d.meleeCdTicks() - ticks));
        d.setClassCdTicks(Math.max(0, d.classCdTicks() - ticks));
        addSuperEnergy(player, Math.max(4, ticks / 4));
    }

    public static void consumeOrbOrTrace(ServerPlayer player, boolean isVoidTrace) {
        if (player == null) return;
        siphonAbilityCooldowns(player, isVoidTrace ? 65 : 45);
        addSuperEnergy(player, isVoidTrace ? 45 : 85);

        if (hasAspectOrFragment(player, "echo_of_starvation")) {
            ActiveStatusEngine.apply(player, player, StatusType.DEVOUR, 1, 200);
        }
        if (hasAspectOrFragment(player, "thread_of_warding")) {
            ActiveStatusEngine.apply(player, player, StatusType.WOVEN_MAIL, 1, 140);
        }
        if (!isVoidTrace && hasAspectOrFragment(player, "facet_of_purpose")) {
            String supEl = resolveSuperElement(data(player));
            switch (supEl) {
                case "solar" -> ActiveStatusEngine.apply(player, player, StatusType.RESTORATION, 1, 120);
                case "arc" -> ActiveStatusEngine.apply(player, player, StatusType.AMPLIFIED, 1, 160);
                case "void" -> ActiveStatusEngine.apply(player, player, StatusType.VOID_OVERSHIELD, 1, 140);
                case "stasis" -> ActiveStatusEngine.apply(player, player, StatusType.FROST_ARMOR, 2, 160);
                case "strand" -> ActiveStatusEngine.apply(player, player, StatusType.WOVEN_MAIL, 1, 140);
                default -> {}
            }
        }
    }

    private static String resolveSuperElement(PlayerSubclassData d) {
        SubclassPerkEntry sup = SubclassDefinition.findInPool(d.activeDefinition().supers(), d.activeLoadout().superId());
        return sup != null ? sup.element() : d.activeDefinition().elementKey();
    }

    public static void onIgnitionOrShatter(ServerPlayer source, LivingEntity target, boolean ignition) {
        if (source == null) return;
        int superBonus = (ignition && hasAspectOrFragment(source, "ember_of_eruption")) ? 42 : 24;
        addSuperEnergy(source, superBonus);
        addTranscendenceEnergy(source, ignition ? "solar" : "stasis", 14.0f, !target.isAlive());
        if (!ignition && hasAspectOrFragment(source, "whisper_of_shards")) {
            source.getPersistentData().putLong("aa_shards_until", source.level().getGameTime() + 100L);
        }
    }

    // -------------------------------------------------------------------------
    // Combat Damage & Kill Hooks (Super Gain, Transcendence DR/+5% Dmg, Aspects & Facets)
    // -------------------------------------------------------------------------
    @SubscribeEvent(priority = EventPriority.NORMAL)
    public static void onLivingDamagePre(LivingDamageEvent.Pre event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide()) return;
        float dmg = event.getNewDamage();
        if (dmg <= 0.0f) return;
        long now = victim.level().getGameTime();

        // Incoming Damage Resistance on Guardian
        if (victim instanceof ServerPlayer defender) {
            PlayerSubclassData d = data(defender);
            float dr = d.activeDefinition().computeTotalDeltas(d.activeLoadout()).damageResistanceBonus();
            if (d.isTranscendent()) {
                dr += 0.20f;
            }
            boolean surrounded = defender.serverLevel().getEntitiesOfClass(LivingEntity.class,
                    defender.getBoundingBox().inflate(7.5),
                    e -> e != defender && e.isAlive() && e instanceof Enemy).size() >= 2;
            if (surrounded) {
                if (hasAspectOrFragment(defender, "spark_of_resistance")) dr += 0.15f;
                if (hasAspectOrFragment(defender, "facet_of_protection")) {
                    dr += d.isTranscendent() ? 0.25f : 0.15f;
                }
            }
            if (dr != 0.0f) {
                float clampedDr = Math.clamp(dr, -0.15f, 0.75f);
                event.setNewDamage(dmg * (1.0f - clampedDr));
                dmg = event.getNewDamage();
            }
        }

        // Outgoing Damage Modifiers from Guardian
        Entity srcEnt = event.getSource().getEntity();
        if (srcEnt instanceof ServerPlayer attacker && attacker != victim) {
            PlayerSubclassData d = data(attacker);
            ItemStack held = attacker.getMainHandItem();
            boolean weaponHit = held.getItem() instanceof DestinyGunItem
                    && event.getSource().getDirectEntity() != null;

            if (d.isTranscendent() && held.getItem() instanceof DestinyGunItem) {
                dmg *= 1.05f; // +5% weapon damage while Transcendent
            }

            if (held.getItem() instanceof DestinyGunItem dg && hasAspectOrFragment(attacker, "whisper_of_rending")) {
                if ((!dg.spec.usesSpecialAmmo || dg.spec.element == 0)
                        && ActiveStatusEngine.has(victim, StatusType.STASIS_FREEZE, now)) {
                    dmg *= 1.35f;
                }
            }

            if (hasAspectOrFragment(attacker, "facet_of_courage")) {
                String lastAbilEl = victim.getPersistentData().getString("aa_binder_last_element");
                boolean recentAbility = (now - victim.getPersistentData().getLong("aa_binder_last_tick")) <= 4L;
                boolean lightAbil = recentAbility && ("solar".equals(lastAbilEl) || "arc".equals(lastAbilEl) || "void".equals(lastAbilEl));
                boolean darkDebuffed = ActiveStatusEngine.has(victim, StatusType.STASIS_SLOW, now)
                        || ActiveStatusEngine.has(victim, StatusType.STASIS_FREEZE, now)
                        || ActiveStatusEngine.has(victim, StatusType.SEVER, now)
                        || ActiveStatusEngine.has(victim, StatusType.UNRAVEL, now)
                        || ActiveStatusEngine.has(victim, StatusType.SUSPEND, now);
                if (lightAbil && darkDebuffed) {
                    dmg *= 1.15f;
                }
            }

            if (attacker.getPersistentData().getLong("aa_stylish_weaken_until") > now
                    && event.getSource().getDirectEntity() == attacker) {
                attacker.getPersistentData().putLong("aa_stylish_weaken_until", 0L);
                ActiveStatusEngine.apply(attacker, victim, StatusType.WEAKEN, 1, 140);
                dmg *= 1.25f;
            }

            event.setNewDamage(dmg);
        }
    }

    @SubscribeEvent(priority = EventPriority.NORMAL)
    public static void onLivingDamagePost(LivingDamageEvent.Post event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide()) return;
        float dmg = event.getNewDamage();
        if (dmg <= 0.0f) return;
        if (!(event.getSource().getEntity() instanceof ServerPlayer attacker) || attacker == victim) return;

        long now = attacker.level().getGameTime();
        PlayerSubclassData d = data(attacker);

        // Charge Super from outgoing combat damage
        addSuperEnergy(attacker, Math.clamp(Math.round(dmg * 0.55f), 2, 22));

        // Thread of Generation: any damage generates bonus Grenade energy
        if (hasAspectOrFragment(attacker, "thread_of_generation") && d.grenadeCdTicks() > 0) {
            d.setGrenadeCdTicks(Math.max(0, d.grenadeCdTicks() - 6));
        }

        // Ability damage -> Prismatic Transcendence energy (Marathon weapons are handled in MarathonCombatEvents,
        // non-Marathon Destiny weapons are handled here & in ArsenalCombatHook)
        long abilAge = now - victim.getPersistentData().getLong("aa_binder_last_tick");
        boolean killed = !victim.isAlive() || victim.isDeadOrDying();
        if (abilAge <= 2L && victim.getPersistentData().hasUUID("aa_binder_last_owner")
                && attacker.getUUID().equals(victim.getPersistentData().getUUID("aa_binder_last_owner"))) {
            String abilElem = victim.getPersistentData().getString("aa_binder_last_element");
            addTranscendenceEnergy(attacker, abilElem, dmg, killed);
            if ("strand".equals(abilElem) && hasAspectOrFragment(attacker, "thread_of_fury") && d.meleeCdTicks() > 0) {
                d.setMeleeCdTicks(Math.max(0, d.meleeCdTicks() - 25));
            }
        } else {
            ItemStack held = attacker.getMainHandItem();
            if (held.getItem() instanceof DestinyGunItem dg && !MarathonWeapons.isMarathon(dg.spec)) {
                String elemKey = switch (dg.spec.element) {
                    case 1 -> "solar";
                    case 2 -> "arc";
                    case 3 -> "void";
                    case 4 -> "stasis";
                    case 5 -> "strand";
                    default -> "kinetic";
                };
                addTranscendenceEnergy(attacker, elemKey, dmg, killed);
                if (ActiveStatusEngine.has(attacker, StatusType.VOLATILE, now)
                        || (dg.spec.element == 3 && attacker.getPersistentData().getLong("aa_volatile_rounds_until") > now)) {
                    ActiveStatusEngine.apply(attacker, victim, StatusType.VOLATILE, 1, 120);
                }
                if (dg.spec.element == 5 && attacker.getPersistentData().getLong("aa_unravel_rounds_until") > now) {
                    ActiveStatusEngine.apply(attacker, victim, StatusType.UNRAVEL, 1, 140);
                }
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide()) return;
        if (!(event.getSource().getEntity() instanceof ServerPlayer player) || player == target) return;

        long now = player.level().getGameTime();
        PlayerSubclassData d = data(player);
        SubclassDefinition def = d.activeDefinition();
        boolean elite = target.getMaxHealth() >= 45.0f;
        addSuperEnergy(player, elite ? 36 : 18);

        var n = target.getPersistentData();
        boolean fromAbility = n.hasUUID("aa_binder_last_owner")
                && player.getUUID().equals(n.getUUID("aa_binder_last_owner"))
                && (now - n.getLong("aa_binder_last_tick")) <= 25L;
        String lastCat = player.getPersistentData().getString("aa_last_cast_cat");
        String abilEl = n.getString("aa_binder_last_element");

        // Prismatic widened Feed the Void: ANY ability final blow activates Devour!
        if (def.isSynthesis() && fromAbility && d.activeLoadout().hasAspect("feed_the_void")) {
            ActiveStatusEngine.apply(player, player, StatusType.DEVOUR, 1, 200);
            player.heal(6.0f);
            d.setGrenadeCdTicks(Math.max(0, d.grenadeCdTicks() - 70));
        }

        // Stylish Executioner (Mono-Void requires Void debuff; Prismatic triggers on ANY elemental debuff!)
        if (d.activeLoadout().hasAspect("stylish_executioner")) {
            boolean voidDebuff = ActiveStatusEngine.has(target, StatusType.WEAKEN, now)
                    || ActiveStatusEngine.has(target, StatusType.VOLATILE, now)
                    || ActiveStatusEngine.has(target, StatusType.SUPPRESS, now);
            boolean anyDebuff = voidDebuff
                    || ActiveStatusEngine.has(target, StatusType.SCORCH, now)
                    || ActiveStatusEngine.has(target, StatusType.JOLT, now)
                    || ActiveStatusEngine.has(target, StatusType.BLIND, now)
                    || ActiveStatusEngine.has(target, StatusType.STASIS_SLOW, now)
                    || ActiveStatusEngine.has(target, StatusType.STASIS_FREEZE, now)
                    || ActiveStatusEngine.has(target, StatusType.SEVER, now)
                    || ActiveStatusEngine.has(target, StatusType.UNRAVEL, now)
                    || ActiveStatusEngine.has(target, StatusType.SUSPEND, now);
            if (voidDebuff || (def.isSynthesis() && anyDebuff)) {
                player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 80, 0, false, false, true));
                player.getPersistentData().putLong("aa_stylish_weaken_until", now + 120L);
            }
        }

        // Grim Harvest: Slowed/Frozen kill builds Frost Armor & Melee energy
        if (d.activeLoadout().hasAspect("grim_harvest")
                && (ActiveStatusEngine.has(target, StatusType.STASIS_SLOW, now)
                || ActiveStatusEngine.has(target, StatusType.STASIS_FREEZE, now)
                || target.getTicksFrozen() > 0)) {
            ActiveStatusEngine.apply(player, player, StatusType.FROST_ARMOR, 1, 160);
            d.setMeleeCdTicks(Math.max(0, d.meleeCdTicks() - 45));
        }

        // Ember of Searing
        if (hasAspectOrFragment(player, "ember_of_searing") && ActiveStatusEngine.has(target, StatusType.SCORCH, now)) {
            d.setMeleeCdTicks(Math.max(0, d.meleeCdTicks() - 50));
            player.serverLevel().addFreshEntity(new ItemEntity(player.serverLevel(),
                    target.getX(), target.getY() + 0.3, target.getZ(),
                    new ItemStack(ProgressionItems.item(ProgressionItems.ENERGY_ORB), 1)));
        }

        // Ember of Empyrean
        if (hasAspectOrFragment(player, "ember_of_empyrean") && ("solar".equals(abilEl) || isHeldElement(player, 1))) {
            if (ActiveStatusEngine.has(player, StatusType.RADIANT, now)) {
                ActiveStatusEngine.apply(player, player, StatusType.RADIANT, 1, 200);
            }
            if (ActiveStatusEngine.has(player, StatusType.RESTORATION, now)) {
                ActiveStatusEngine.apply(player, player, StatusType.RESTORATION, 1, 200);
            }
        }

        // Spark of Ions / Spark of Discharge / Spark of Beacons
        if (hasAspectOrFragment(player, "spark_of_ions") && ActiveStatusEngine.has(target, StatusType.JOLT, now)) {
            siphonAbilityCooldowns(player, 35);
        }
        if (hasAspectOrFragment(player, "spark_of_discharge") && isHeldElement(player, 2)) {
            ActiveStatusEngine.apply(player, player, StatusType.BOLT_CHARGE, 2, 200);
            addSuperEnergy(player, 16);
        }
        if (hasAspectOrFragment(player, "spark_of_beacons")
                && ActiveStatusEngine.has(player, StatusType.AMPLIFIED, now)
                && player.getMainHandItem().getItem() instanceof DestinyGunItem dg
                && dg.spec.element == 2 && dg.spec.usesSpecialAmmo) {
            for (LivingEntity near : player.serverLevel().getEntitiesOfClass(LivingEntity.class,
                    target.getBoundingBox().inflate(4.5),
                    e -> e != player && e.isAlive() && CombatRules.canDamage(player, e))) {
                ActiveStatusEngine.apply(player, near, StatusType.BLIND, 1, 100);
            }
        }

        // Echo of Instability / Facet of Bravery / Thread of Propagation / Echo of Leeching
        if (fromAbility && "grenade".equals(lastCat)
                && (hasAspectOrFragment(player, "echo_of_instability") || hasAspectOrFragment(player, "facet_of_bravery"))) {
            player.getPersistentData().putLong("aa_volatile_rounds_until", now + 160L);
        }
        if (fromAbility && "melee".equals(lastCat)) {
            if (hasAspectOrFragment(player, "thread_of_propagation") || hasAspectOrFragment(player, "facet_of_bravery")) {
                player.getPersistentData().putLong("aa_unravel_rounds_until", now + 160L);
            }
            if (hasAspectOrFragment(player, "echo_of_leeching")) {
                player.heal(4.0f);
            }
        }

        // Prismatic Facets: Balance, Devotion, Sacrifice
        if (def.isSynthesis()) {
            Alignment elAlign = SubclassRegistry.resolveElementAlignment(fromAbility ? abilEl : heldElementName(player));
            if (hasAspectOrFragment(player, "facet_of_balance")) {
                if (elAlign == Alignment.LIGHT) d.setMeleeCdTicks(Math.max(0, d.meleeCdTicks() - 40));
                else if (elAlign == Alignment.DARKNESS) d.setGrenadeCdTicks(Math.max(0, d.grenadeCdTicks() - 40));
            }
            if (hasAspectOrFragment(player, "facet_of_devotion")) {
                boolean darkDebuff = ActiveStatusEngine.has(target, StatusType.STASIS_SLOW, now)
                        || ActiveStatusEngine.has(target, StatusType.STASIS_FREEZE, now)
                        || ActiveStatusEngine.has(target, StatusType.SEVER, now)
                        || ActiveStatusEngine.has(target, StatusType.UNRAVEL, now)
                        || ActiveStatusEngine.has(target, StatusType.SUSPEND, now);
                if (darkDebuff) addTranscendenceEnergy(player, "solar", 18.0f, false);
            }
            if (fromAbility && hasAspectOrFragment(player, "facet_of_sacrifice")) {
                boolean lightBuff = ActiveStatusEngine.has(player, StatusType.RADIANT, now)
                        || ActiveStatusEngine.has(player, StatusType.RESTORATION, now)
                        || ActiveStatusEngine.has(player, StatusType.AMPLIFIED, now)
                        || ActiveStatusEngine.has(player, StatusType.DEVOUR, now)
                        || ActiveStatusEngine.has(player, StatusType.VOID_OVERSHIELD, now);
                if (lightBuff) addTranscendenceEnergy(player, "strand", 22.0f, false);
            }
        }

        sync(player);
    }

    private static boolean isHeldElement(ServerPlayer player, int elemCode) {
        return player.getMainHandItem().getItem() instanceof DestinyGunItem dg && dg.spec.element == elemCode;
    }

    private static String heldElementName(ServerPlayer player) {
        if (player.getMainHandItem().getItem() instanceof DestinyGunItem dg) {
            if (MarathonWeapons.isMarathon(dg.spec)) {
                return MarathonWeapons.transcendenceElement(dg.spec);
            }
            return switch (dg.spec.element) {
                case 1 -> "solar";
                case 2 -> "arc";
                case 3 -> "void";
                case 4 -> "stasis";
                case 5 -> "strand";
                default -> "kinetic";
            };
        }
        return "kinetic";
    }
}
