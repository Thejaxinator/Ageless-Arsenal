package com.jax.destiny2mc.tenno.abilities;

import com.jax.destiny2mc.ModRegistries;
import com.jax.destiny2mc.ageless.fx.EffectProfile;
import com.jax.destiny2mc.ageless.fx.VoxelCue;
import com.jax.destiny2mc.ageless.fx.VoxelEffects;
import com.jax.destiny2mc.binder.BinderState;
import com.jax.destiny2mc.binder.WarframeBinderCatalog;
import com.jax.destiny2mc.item.DestinyGunItem;
import com.jax.destiny2mc.progression.ProgressionItems;
import com.jax.destiny2mc.progression.VoidBoundCombatEngine;
import com.jax.destiny2mc.status.ActiveStatusEngine;
import com.jax.destiny2mc.status.StatusType;
import com.jax.destiny2mc.tenno.TennoGunItem;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Deep server-authoritative combat execution for all 101 non-Exalted Warframe abilities across all 26 Warframes.
 * Every ability implements bespoke, stateful mechanics matching its codex description 1-to-1.
 * Preserves exact executeCast(...) and tickActiveEffects(...) signatures for WarframeAbilityFxMixin.
 */
public final class WarframeActiveAbilities {
    public static final String TAG_BLEED_UNTIL = "aa_wf_bleed_until";
    public static final String TAG_BLEED_DMG = "aa_wf_bleed_dmg";
    public static final String TAG_BLEED_OWNER = "aa_wf_bleed_owner";
    public static final String TAG_CRYSTAL_UNTIL = "aa_wf_crystal_until";
    public static final String TAG_WRATH_UNTIL = "aa_wf_wrath_until";
    public static final String TAG_THARROS_UNTIL = "aa_wf_tharros_until";
    public static final String TAG_CHAOS_UNTIL = "aa_wf_chaos_until";

    private WarframeActiveAbilities() {}

    /**
     * Handles pre-cast validation (e.g. Dante Final Verse requiring 2 inscribed Verses)
     * and zero-cooldown active recasts (e.g. Wukong Twin target marking, Nova Antimatter Drop detonation).
     * Returns Boolean.TRUE to proceed to executeCast, Boolean.FALSE to abort without spending cooldown.
     */
    private static boolean precheckOrFreeRecast(ServerPlayer player, ServerLevel level, WarframeAbilityState state, WarframeAbilityId ability) {
        if (ability == WarframeAbilityId.DANTE_FINAL_VERSE && !state.hasTwoVerses()) {
            player.displayClientMessage(Component.literal(
                    "Final Verse requires 2 inscribed Verses " + state.verseSequenceHud() + " (Cast Light or Dark Verse first).")
                    .withStyle(ChatFormatting.GOLD), true);
            level.playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.8f, 0.7f);
            return false;
        }
        if (ability == WarframeAbilityId.WUKONG_CELESTIAL_TWIN && state.celestialTwinTicks() > 40) {
            LivingEntity aimed = aimedHostile(player, level, 24.0);
            if (aimed != null) {
                state.setTwinMarkUuid(aimed.getUUID());
                state.setTwinPos(aimed.position().add(0, 0.2, 0));
                strike(player, level, aimed, 20.0f);
                ActiveStatusEngine.apply(player, aimed, StatusType.IMPACT, 3, 100);
                WarframeParticleFx.transitionRing(level, aimed.position(), 1.8, 14, 0xFFB703, 0xFFFDF0, 1.4f, 0.5);
                player.displayClientMessage(Component.literal("Celestial Twin Focus Target (2.0x): " + aimed.getName().getString())
                        .withStyle(ChatFormatting.GOLD), true);
                level.playSound(null, aimed.blockPosition(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 0.9f, 1.25f);
                return false; // Command mark does not consume cooldown
            }
        }
        if (ability == WarframeAbilityId.NOVA_ANTIMATTER_DROP && state.antimatterTicks() > 0 && state.antimatterPos() != null) {
            detonateAntimatterDrop(player, level, state);
            return false;
        }
        return true;
    }

    public static boolean castFromBinder(ServerPlayer player, WarframeAbilityId ability) {
        if (player == null || ability == null || player.isSpectator() || !player.isAlive()) {
            return false;
        }
        ServerLevel level = player.serverLevel();
        WarframeAbilityState state = WarframeAbilityState.get(player.getUUID());
        if (!precheckOrFreeRecast(player, level, state, ability)) {
            return false;
        }
        // Protea passive: Overcharged Savant (every 4th cast +50% potency & 25% CD refund)
        if (BinderState.hasPassive(player, WarframeBinderCatalog.PASSIVE_PROTEA)) {
            int n = player.getPersistentData().getInt("aa_protea_cast_cnt") + 1;
            player.getPersistentData().putInt("aa_protea_cast_cnt", n);
            if (n % 4 == 0) {
                float cur = Math.max(1.0f, player.getPersistentData().getFloat("aa_cast_potency_mult"));
                player.getPersistentData().putFloat("aa_cast_potency_mult", cur * 1.50f);
                VoidBoundCombatEngine.refundSpecificAbilityFraction(player, ability.key(), 0.25f);
            }
        }
        // Revenant Enthrall on a Mesmer-stunned foe refunds 60% of its Binder cooldown
        boolean mesmerFreeEnthrall = false;
        if (ability == WarframeAbilityId.REVENANT_ENTHRALL) {
            LivingEntity aimed = aimedHostile(player, level, 20.0);
            if (aimed != null && aimed.getPersistentData().getLong("aa_wf_mesmer_stun_until") > level.getGameTime()) {
                mesmerFreeEnthrall = true;
            }
        }
        executeCast(player, level, state, ability);
        if (mesmerFreeEnthrall) {
            VoidBoundCombatEngine.refundSpecificAbilityFraction(player, ability.key(), 0.60f);
        }
        return true;
    }

    public static boolean tryCast(ServerPlayer player, WarframeAbilityId ability) {
        if (player == null || ability == null || player.isSpectator() || !player.isAlive()) {
            return false;
        }
        ServerLevel level = player.serverLevel();
        WarframeAbilityState state = WarframeAbilityState.get(player.getUUID());
        if (!precheckOrFreeRecast(player, level, state, ability)) {
            return false;
        }
        int cd = state.cooldown(ability);
        if (cd > 0) {
            player.displayClientMessage(
                    Component.literal(ability.displayName() + " recharging (" + String.format("%.1fs", cd / 20.0f) + ")"),
                    true
            );
            return false;
        }
        boolean mesmerFree = false;
        if (ability == WarframeAbilityId.REVENANT_ENTHRALL) {
            LivingEntity aimed = aimedHostile(player, level, 20.0);
            if (aimed != null && aimed.getPersistentData().getLong("aa_wf_mesmer_stun_until") > level.getGameTime()) {
                mesmerFree = true;
            }
        }
        if (!player.isCreative() && !mesmerFree && !state.consumeEnergy(ability.energyCost())) {
            player.displayClientMessage(Component.literal("Not enough energy for " + ability.displayName()), true);
            return false;
        }
        state.setCooldown(ability, mesmerFree ? Math.max(20, ability.cooldownTicks() / 3) : ability.cooldownTicks());
        executeCast(player, level, state, ability);
        return true;
    }

    private static float pot(ServerPlayer player) {
        float m = player.getPersistentData().getFloat("aa_cast_potency_mult");
        return m > 0.1f ? m : 1.0f;
    }

    private static void strike(ServerPlayer p, ServerLevel l, LivingEntity target, float baseDmg) {
        target.invulnerableTime = 0;
        target.hurt(l.damageSources().playerAttack(p), baseDmg * pot(p));
    }

    private static void executeCast(ServerPlayer player, ServerLevel level, WarframeAbilityState state, WarframeAbilityId ability) {
        long now = level.getGameTime();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 pos = player.position();

        switch (ability) {
            // --- 1. Uriel ---
            case URIEL_INFERNALIS -> {
                state.setInfernalisTicks(140);
                player.push(look.x * 0.95, Math.max(0.48, look.y * 0.70), look.z * 0.95);
                player.hurtMarked = true;
                player.fallDistance = 0f;
                WarframeParticleFx.helixSpiral(level, pos, 2.2, 1.1, 14, 0xFF5400, 0xFFE066, 1.45f);
                level.playSound(null, player.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.0f, 0.85f);
            }
            case URIEL_REMEDIUM -> {
                state.setRemediumInvulnTicks(40);
                ActiveStatusEngine.cleanseNegativeStatuses(player);
                float missing = Math.max(4.0f, (player.getMaxHealth() - player.getHealth()) * 0.50f);
                player.heal(missing);
                ActiveStatusEngine.apply(player, player, StatusType.RESTORATION, 2, 140);
                WarframeParticleFx.transitionRing(level, pos, 3.0, 20, 0xFFB703, 0xFFFDF0, 1.5f, 0.25);
                level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.9f, 1.35f);
            }
            case URIEL_DEMONIUM -> {
                List<LivingEntity> foes = hostilesInBox(level, player, 18.0);
                for (int i = 0; i < Math.min(3, foes.size()); i++) {
                    LivingEntity v = foes.get(i);
                    WarframeParticleFx.transitionRay(level, eye, centerOf(v), 7, 0xFF4500, 0xFFD166, 1.4f);
                    VoxelEffects.emit(level, VoxelCue.Kind.TRACE, EffectProfile.SOLAR, eye, centerOf(v), 1.25f);
                    strike(player, level, v, 16.0f);
                    ActiveStatusEngine.apply(player, v, StatusType.HEAT, 4, 160);
                    ActiveStatusEngine.apply(player, v, StatusType.WEAKEN, 2, 160);
                }
                level.playSound(null, player.blockPosition(), SoundEvents.GHAST_SHOOT, SoundSource.PLAYERS, 0.95f, 1.2f);
            }
            case URIEL_BRIMSTONE -> {
                Vec3 center = raycastPoint(player, level, 16.0);
                state.setBrimstone(center, 120);
                WarframeParticleFx.transitionRing(level, center, 5.2, 26, 0xD00000, 0xFFBA08, 1.75f, 0.15);
                for (LivingEntity v : hostilesAround(level, player, center, 9.5)) {
                    strike(player, level, v, 19.0f);
                    ActiveStatusEngine.apply(player, v, StatusType.HEAT, 5, 140);
                    ActiveStatusEngine.apply(player, v, StatusType.CORROSIVE, 4, 160);
                }
                level.playSound(null, BlockPos.containing(center), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.0f, 0.75f);
            }

            // --- 2. Excalibur ---
            case EXCALIBUR_SLASH_DASH -> castExcaliburSlashDash(player, level, state);
            case EXCALIBUR_RADIAL_BLIND -> {
                WarframeParticleFx.transitionRing(level, pos, 5.5, 24, 0xE0FBFC, 0x98C1D9, 1.6f, 0.85);
                for (LivingEntity v : hostilesInBox(level, player, 14.0)) {
                    ActiveStatusEngine.apply(player, v, StatusType.BLIND, 1, 140);
                    v.getPersistentData().putLong(TAG_THARROS_UNTIL, now + 140L);
                }
                level.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_RETURN, SoundSource.PLAYERS, 1.0f, 1.6f);
            }
            case EXCALIBUR_RADIAL_JAVELIN -> {
                int count = 0;
                for (LivingEntity v : hostilesInBox(level, player, 15.0)) {
                    WarframeParticleFx.transitionRay(level, pos.add(0, 1.1, 0), centerOf(v), 6, 0x90E0EF, 0xFFFFFF, 1.35f);
                    VoxelEffects.emit(level, VoxelCue.Kind.TRACE, EffectProfile.ETHER, pos.add(0, 1.0, 0), centerOf(v), 1.15f);
                    strike(player, level, v, 24.0f);
                    ActiveStatusEngine.apply(player, v, StatusType.SLASH_BLEED, 4, 140);
                    applyBleed(player, v, 120, 3.5f);
                    if (++count >= 12) break;
                }
                level.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 0.9f, 1.45f);
            }

            // --- 3. Mag ---
            case MAG_PULL -> {
                Vec3 vortex = pos.add(look.scale(2.8)).add(0, 0.6, 0);
                WarframeParticleFx.transitionRing(level, vortex, 2.8, 18, 0x4895EF, 0x4CC9F0, 1.45f, 0.1);
                for (LivingEntity v : hostilesInBox(level, player, 13.5)) {
                    if (centerOf(v).subtract(eye).normalize().dot(look) < 0.15) continue;
                    boolean magnetized = ActiveStatusEngine.has(v, StatusType.MAGNETIC, now);
                    Vec3 yank = vortex.subtract(v.position()).scale(0.54).add(0, 0.25, 0);
                    v.push(yank.x, yank.y, yank.z);
                    v.hurtMarked = true;
                    strike(player, level, v, magnetized ? 20.0f : 13.0f);
                    ActiveStatusEngine.apply(player, v, StatusType.MAGNETIC, 3, 120);
                }
                grantAbsorption(player, 4.5f);
                level.playSound(null, player.blockPosition(), SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.PLAYERS, 0.9f, 1.4f);
            }
            case MAG_MAGNETIZE -> {
                LivingEntity aimed = aimedHostile(player, level, 20.0);
                Vec3 center = aimed != null ? centerOf(aimed) : raycastPoint(player, level, 16.0);
                state.setMagnetize(center, 140);
                if (aimed != null) ActiveStatusEngine.apply(player, aimed, StatusType.MAGNETIC, 5, 140);
                WarframeParticleFx.transitionRing(level, center, 3.8, 22, 0x4361EE, 0x4CC9F0, 1.55f, 0.0);
                level.playSound(null, BlockPos.containing(center), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.0f, 1.25f);
            }
            case MAG_POLARIZE -> {
                int hitCount = 0;
                WarframeParticleFx.transitionRing(level, pos, 6.2, 26, 0x3A86FF, 0xADE8F4, 1.65f, 0.5);
                for (LivingEntity v : hostilesInBox(level, player, 14.0)) {
                    v.getPersistentData().putFloat("CorpusShield", 0f);
                    v.getPersistentData().putLong("aa_elem_shield_broken_until", now + 200L);
                    ActiveStatusEngine.apply(player, v, StatusType.MAGNETIC, 4, 140);
                    ActiveStatusEngine.apply(player, v, StatusType.CORROSIVE, 5, 160);
                    strike(player, level, v, 13.5f);
                    hitCount++;
                }
                for (ServerPlayer ally : level.getEntitiesOfClass(ServerPlayer.class, player.getBoundingBox().inflate(14.0))) {
                    if (ally.isAlive() && !ally.isSpectator()) {
                        grantAbsorption(ally, Math.min(12.0f, 4.0f + hitCount * 1.5f));
                    }
                }
                level.playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0f, 1.3f);
            }
            case MAG_CRUSH -> {
                int crushed = 0;
                WarframeParticleFx.transitionRing(level, pos, 7.0, 28, 0x3F37C9, 0x4CC9F0, 1.8f, 0.3);
                for (LivingEntity v : hostilesInBox(level, player, 14.0)) {
                    v.push(0, 0.52, 0);
                    v.hurtMarked = true;
                    strike(player, level, v, 27.0f);
                    ActiveStatusEngine.apply(player, v, StatusType.MAGNETIC, 5, 140);
                    crushed++;
                }
                ActiveStatusEngine.addOverguard(player, 10.0f + crushed * 5.0f, 65.0f);
                level.playSound(null, player.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.85f, 0.75f);
            }

            // --- 4. Volt ---
            case VOLT_SHOCK -> {
                // Synergy: casting Shock into your Electric Shield overcharges and bursts the shield!
                if (state.voltShieldTicks() > 0 && state.voltShieldPos() != null
                        && state.voltShieldPos().subtract(eye).normalize().dot(look) > 0.65
                        && state.voltShieldPos().distanceToSqr(pos) <= 100.0) {
                    Vec3 sp = state.voltShieldPos();
                    WarframeParticleFx.transitionRing(level, sp, 4.5, 22, 0x00B4D8, 0xFFFFFF, 1.65f, 0.8);
                    for (LivingEntity foe : hostilesAround(level, player, sp, 7.5)) {
                        strike(player, level, foe, 18.0f);
                        ActiveStatusEngine.apply(player, foe, StatusType.ELECTRICITY, 4, 120);
                    }
                }
                LivingEntity primary = aimedHostile(player, level, 20.0);
                if (primary != null) {
                    VoxelEffects.emit(level, VoxelCue.Kind.TRACE, EffectProfile.ARC, eye, centerOf(primary), 1.15f);
                    strike(player, level, primary, 13.0f);
                    ActiveStatusEngine.apply(player, primary, StatusType.ELECTRICITY, 3, 100);
                    chainArcLightning(player, level, primary, 9.5f * pot(player), 4);
                }
                level.playSound(null, player.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.75f, 1.6f);
            }
            case VOLT_SPEED -> {
                state.setVoltSpeedTicks(240);
                WarframeParticleFx.transitionRing(level, pos, 3.2, 18, 0x00F5D4, 0x90E0EF, 1.45f, 0.2);
                for (ServerPlayer ally : level.getEntitiesOfClass(ServerPlayer.class, player.getBoundingBox().inflate(14.0))) {
                    if (ally.isAlive() && !ally.isSpectator()) {
                        ally.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 240, 2, false, true));
                        ally.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 240, 2, false, true));
                        ActiveStatusEngine.apply(player, ally, StatusType.AMPLIFIED, 1, 240);
                    }
                }
                level.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_RIPTIDE_3.value(), SoundSource.PLAYERS, 0.9f, 1.5f);
            }
            case VOLT_ELECTRIC_SHIELD -> {
                Vec3 horiz = new Vec3(look.x, 0, look.z).normalize();
                if (horiz.lengthSqr() < 1e-4) horiz = new Vec3(0, 0, 1);
                state.setVoltShield(pos.add(horiz.scale(2.2)), horiz, 240);
                state.setVoltShieldCarried(player.isShiftKeyDown());
                level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.85f, 1.6f);
            }
            case VOLT_DISCHARGE -> {
                List<LivingEntity> foes = hostilesInBox(level, player, 16.0);
                WarframeParticleFx.transitionRing(level, pos, 7.5, 28, 0x00BBF9, 0xFEE440, 1.8f, 0.4);
                for (LivingEntity v : foes) {
                    strike(player, level, v, 20.0f);
                    ActiveStatusEngine.apply(player, v, StatusType.ELECTRICITY, 5, 140);
                    v.getPersistentData().putLong("aa_wf_tesla_coil_until", now + 120L);
                    v.getPersistentData().putUUID("aa_wf_tesla_owner", player.getUUID());
                    v.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 110, 4, false, true));
                }
                grantAbsorption(player, Math.min(14.0f, 4.0f + foes.size() * 1.5f));
                level.playSound(null, player.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 0.85f, 1.35f);
            }

            // --- 5. Nyx ---
            case NYX_MIND_CONTROL -> {
                LivingEntity aimed = aimedHostile(player, level, 20.0);
                if (aimed instanceof Mob mob) {
                    state.startMindControl(mob.getUUID(), 280);
                    mob.getPersistentData().putLong("aa_wf_mc_until", now + 280L);
                    mob.getPersistentData().putFloat("aa_wf_mc_mult", 1.75f);
                    mob.getPersistentData().putLong(TAG_CHAOS_UNTIL, now + 280L);
                    mob.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 280, 2, false, true));
                    mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 280, 1, false, false));
                    retargetMobToNearestPeer(level, player, mob, 18.0);
                    WarframeParticleFx.helixSpiral(level, mob.position(), 2.0, 0.8, 12, 0x72EFDD, 0x9B5DE5, 1.35f);
                }
                level.playSound(null, player.blockPosition(), SoundEvents.ILLUSIONER_CAST_SPELL, SoundSource.PLAYERS, 1.0f, 1.2f);
            }
            case NYX_PSYCHIC_BOLTS -> {
                int fired = 0;
                for (LivingEntity v : hostilesInBox(level, player, 18.0)) {
                    WarframeParticleFx.transitionRay(level, eye, centerOf(v), 5, 0x72EFDD, 0x9B5DE5, 1.2f);
                    VoxelEffects.emit(level, VoxelCue.Kind.TRACE, EffectProfile.VOID, eye, centerOf(v), 0.95f);
                    v.getPersistentData().putFloat("CorpusShield", 0f);
                    ActiveStatusEngine.apply(player, v, StatusType.CORROSIVE, 10, 200);
                    ActiveStatusEngine.apply(player, v, StatusType.RADIATION, 3, 160);
                    strike(player, level, v, 10.5f);
                    if (++fired >= 6) break;
                }
                level.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.85f, 1.5f);
            }
            case NYX_CHAOS -> {
                state.setChaos(pos, 240);
                tickNyxChaosField(player, level, pos);
                WarframeParticleFx.transitionRing(level, pos, 6.5, 24, 0x80FFDB, 0x7209B7, 1.65f, 0.5);
                level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.PLAYERS, 0.9f, 1.35f);
            }
            case NYX_ABSORB -> {
                if (state.absorbTicks() > 0) {
                    detonateNyxAbsorb(player, level, state);
                } else {
                    state.startAbsorb(60);
                    for (Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(12.0), m -> isValidHostile(player, m))) {
                        mob.setTarget(player);
                    }
                    level.playSound(null, player.blockPosition(), SoundEvents.RESPAWN_ANCHOR_SET_SPAWN, SoundSource.PLAYERS, 0.95f, 1.25f);
                }
            }

            // --- 6. Kullervo ---
            case KULLERVO_WRATHFUL_ADVANCE -> {
                LivingEntity aimed = aimedHostile(player, level, 18.0);
                Vec3 dest = aimed != null ? aimed.position().subtract(look.scale(1.3)) : raycastPoint(player, level, 13.0).subtract(look.scale(0.6));
                WarframeParticleFx.transitionRay(level, pos.add(0, 1.0, 0), dest.add(0, 1.0, 0), 8, 0x9B0000, 0xFF4D6D, 1.45f);
                player.teleportTo(dest.x, dest.y, dest.z);
                player.fallDistance = 0f;
                state.setWrathfulCritTicks(200);
                ActiveStatusEngine.apply(player, player, StatusType.WRATHFUL_CRIT, 1, 200);
                for (LivingEntity v : hostilesAround(level, player, player.position(), 4.4)) {
                    strike(player, level, v, 26.0f);
                    ActiveStatusEngine.apply(player, v, StatusType.SLASH_BLEED, 4, 140);
                }
                level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.1f, 0.85f);
            }
            case KULLERVO_RECOMPENSE -> {
                List<LivingEntity> foes = hostilesInBox(level, player, 12.0);
                WarframeParticleFx.emitKullervoDaggerFan(level, pos, 10, 2.8);
                int totalDaggers = 10;
                int landed = 0;
                Map<UUID, Integer> perTarget = new HashMap<>();
                if (!foes.isEmpty()) {
                    for (int pass = 0; pass < 2 && landed < totalDaggers; pass++) {
                        for (LivingEntity v : foes) {
                            if (landed >= totalDaggers) break;
                            int countOnV = perTarget.getOrDefault(v.getUUID(), 0);
                            if (countOnV >= 2) continue;
                            perTarget.put(v.getUUID(), countOnV + 1);
                            WarframeParticleFx.transitionRay(level, pos.add(0, 1.15, 0), centerOf(v), 5, 0xFF1F4B, 0xFFD6E0, 1.25f);
                            VoxelEffects.emit(level, VoxelCue.Kind.TRACE, EffectProfile.NANITE, pos.add(0, 1.1, 0), centerOf(v), 0.9f);
                            strike(player, level, v, 13.0f);
                            ActiveStatusEngine.apply(player, v, StatusType.SLASH_BLEED, 3, 120);
                            landed++;
                        }
                    }
                }
                if (landed > 0) {
                    player.heal(landed * 1.8f);
                    ActiveStatusEngine.addOverguard(player, landed * 6.0f, 65.0f);
                }
                int missed = totalDaggers - landed;
                if (missed > 0) {
                    state.queueRecompenseSelfStabs(missed);
                    player.displayClientMessage(Component.literal(
                            "Recompense: " + landed + " daggers struck foes, " + missed + " missed daggers rebounding into Kullervo!")
                            .withStyle(ChatFormatting.RED), true);
                } else {
                    player.displayClientMessage(Component.literal(
                            "Recompense: All 10 Vaenn daggers struck home (+Overguard)!")
                            .withStyle(ChatFormatting.GOLD), true);
                }
                level.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_HIT, SoundSource.PLAYERS, 1.0f, 1.3f);
            }
            case KULLERVO_COLLECTIVE_CURSE -> {
                Vec3 horiz = new Vec3(look.x, 0, look.z);
                horiz = horiz.lengthSqr() > 1e-4 ? horiz.normalize() : new Vec3(0, 0, 1);
                state.startCurseWave(pos.add(0, 0.9, 0), horiz, 16, now);
                // Immediate close-range link + traveling wave in tickActiveEffects
                for (LivingEntity v : hostilesAround(level, player, pos.add(horiz.scale(2.5)), 3.8)) {
                    v.getPersistentData().putLong("aa_wf_curse_until", now + 280L);
                    v.addEffect(new MobEffectInstance(MobEffects.GLOWING, 280, 0, false, false));
                }
                level.playSound(null, player.blockPosition(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 1.1f, 0.75f);
            }
            case KULLERVO_STORM_OF_UKKO -> {
                Vec3 center = raycastPoint(player, level, 18.0);
                state.setUkko(center, 200);
                WarframeParticleFx.emitKullervoDaggerFan(level, center, 12, 4.2);
                level.playSound(null, BlockPos.containing(center), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 0.9f, 1.2f);
            }

            // --- 7. Voruna ---
            case VORUNA_SHROUD_OF_DYNAR -> {
                state.setShroudTicks(180);
                player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 180, 0, false, false));
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 180, 2, false, true));
                WarframeParticleFx.transitionRing(level, pos, 2.4, 16, 0x3C096C, 0xFF4D6D, 1.4f, 0.3);
                level.playSound(null, player.blockPosition(), SoundEvents.WOLF_GROWL, SoundSource.PLAYERS, 0.95f, 0.85f);
            }
            case VORUNA_FANGS_OF_RAKSH -> {
                LivingEntity aimed = aimedHostile(player, level, 15.0);
                if (aimed == null) {
                    aimed = hostilesInBox(level, player, 10.0).stream().findFirst().orElse(null);
                }
                if (aimed != null) {
                    Vec3 step = aimed.position().subtract(look.scale(1.2));
                    player.teleportTo(step.x, step.y, step.z);
                    player.fallDistance = 0f;
                    strike(player, level, aimed, 16.5f);
                    aimed.getPersistentData().putLong("aa_wf_raksh_until", now + 200L);
                    StatusType[] pool = {StatusType.HEAT, StatusType.COLD, StatusType.TOXIN, StatusType.ELECTRICITY, StatusType.VIRAL};
                    for (StatusType st : pool) {
                        ActiveStatusEngine.apply(player, aimed, st, 2, 160);
                    }
                    WarframeParticleFx.transitionRing(level, aimed.position(), 2.2, 14, 0xFF4D6D, 0x52F296, 1.4f, 0.6);
                }
                level.playSound(null, player.blockPosition(), SoundEvents.WOLF_SHAKE, SoundSource.PLAYERS, 1.0f, 0.9f);
            }
            case VORUNA_LYCATH_HUNT -> {
                state.setLycathHuntTicks(280);
                WarframeParticleFx.helixSpiral(level, pos, 2.0, 1.0, 12, 0xFF6B35, 0xFFE66D, 1.35f);
                level.playSound(null, player.blockPosition(), SoundEvents.WOLF_HOWL, SoundSource.PLAYERS, 0.95f, 1.1f);
            }
            case VORUNA_ULFRUN_DESCENT -> {
                List<LivingEntity> foes = hostilesInBox(level, player, 14.0);
                for (int i = 0; i < Math.min(4, foes.size()); i++) {
                    LivingEntity v = foes.get(i);
                    int statuses = ActiveStatusEngine.countHostileStatuses(v, now);
                    float dmg = (17.0f + i * 5.0f) * (1.0f + Math.min(1.5f, statuses * 0.25f));
                    WarframeParticleFx.transitionRay(level, pos.add(0, 1.0, 0), centerOf(v), 6, 0x5A189A, 0xFF4D6D, 1.35f);
                    VoxelEffects.emit(level, VoxelCue.Kind.TRACE, EffectProfile.DARK_ETHER, pos.add(0, 1.0, 0), centerOf(v), 1.2f);
                    strike(player, level, v, dmg);
                    ActiveStatusEngine.apply(player, v, StatusType.SLASH_BLEED, 3, 140);
                    ActiveStatusEngine.apply(player, v, StatusType.VIRAL, 3, 140);
                }
                if (!foes.isEmpty()) {
                    LivingEntity last = foes.get(Math.min(3, foes.size() - 1));
                    player.teleportTo(last.getX(), last.getY(), last.getZ());
                    player.fallDistance = 0f;
                }
                level.playSound(null, player.blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.PLAYERS, 0.85f, 1.35f);
            }

            // --- 8. Valkyr ---
            case VALKYR_RIP_LINE -> {
                LivingEntity aimed = aimedHostile(player, level, 20.0);
                if (aimed != null) {
                    VoxelEffects.emit(level, VoxelCue.Kind.TRACE, EffectProfile.SOLAR, eye, centerOf(aimed), 1.1f);
                    Vec3 pull = pos.add(look.scale(1.5)).subtract(aimed.position()).scale(0.62).add(0, 0.3, 0);
                    aimed.push(pull.x, pull.y, pull.z);
                    aimed.hurtMarked = true;
                    strike(player, level, aimed, 15.0f);
                    ActiveStatusEngine.apply(player, aimed, StatusType.SLASH_BLEED, 3, 120);
                } else {
                    Vec3 anchor = raycastPoint(player, level, 22.0);
                    VoxelEffects.emit(level, VoxelCue.Kind.TRACE, EffectProfile.SOLAR, eye, anchor, 1.1f);
                    Vec3 pull = anchor.subtract(eye).normalize().scale(1.75).add(0, 0.35, 0);
                    player.push(pull.x, pull.y, pull.z);
                    player.hurtMarked = true;
                    player.fallDistance = 0f;
                }
                level.playSound(null, player.blockPosition(), SoundEvents.FISHING_BOBBER_RETRIEVE, SoundSource.PLAYERS, 1.0f, 0.85f);
            }
            case VALKYR_WARCRY -> {
                state.setWarcryTicks(280);
                applyWarcryBuffs(player, 280);
                WarframeParticleFx.transitionRing(level, pos, 4.5, 20, 0xFF7B00, 0xFFD166, 1.5f, 0.3);
                for (LivingEntity v : hostilesInBox(level, player, 10.0)) {
                    v.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 140, 1, false, true));
                }
                level.playSound(null, player.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 0.8f, 1.55f);
            }
            case VALKYR_PARALYSIS -> {
                // Consumes 33% of Valkyr's current Overshields/Absorption to scale concussive stun blast!
                float curShield = player.getAbsorptionAmount();
                float spent = curShield * 0.33f;
                if (spent > 0.1f) {
                    player.setAbsorptionAmount(Math.max(0f, curShield - spent));
                }
                float blastDmg = 13.0f + spent * 3.5f;
                WarframeParticleFx.transitionRing(level, pos, 4.2, 20, 0xFF8500, 0xFFE699, 1.55f, 0.6);
                for (LivingEntity v : hostilesInBox(level, player, 9.5)) {
                    strike(player, level, v, blastDmg);
                    ActiveStatusEngine.apply(player, v, StatusType.IMPACT, 4, 120);
                    v.getPersistentData().putLong(TAG_THARROS_UNTIL, now + 160L);
                    Vec3 pullIn = pos.add(look.scale(1.6)).subtract(v.position()).normalize().scale(0.45);
                    v.push(pullIn.x, 0.22, pullIn.z);
                    v.hurtMarked = true;
                }
                level.playSound(null, player.blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1.0f, 0.75f);
            }

            // --- 9. Frost ---
            case FROST_FREEZE -> {
                // Synergy: firing Freeze at your active Snow Globe detonates the Globe in a radial shatter blast!
                if (state.snowGlobeTicks() > 0 && state.snowGlobeCenter() != null) {
                    Vec3 gc = state.snowGlobeCenter();
                    Vec3 toGlobe = gc.add(0, 1.0, 0).subtract(eye);
                    if (toGlobe.lengthSqr() <= 400.0 && (toGlobe.lengthSqr() < 25.0 || toGlobe.normalize().dot(look) > 0.65)) {
                        state.setSnowGlobe(null, 0);
                        WarframeParticleFx.emitFrostBurst(level, gc, 6.5);
                        for (LivingEntity v : hostilesAround(level, player, gc, 9.0)) {
                            strike(player, level, v, 26.0f);
                            ActiveStatusEngine.apply(player, v, StatusType.WF_FREEZE, 1, 120);
                        }
                        level.playSound(null, BlockPos.containing(gc), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.2f, 0.75f);
                        break;
                    }
                }
                LivingEntity aimed = aimedHostile(player, level, 22.0);
                Vec3 pt = aimed != null ? centerOf(aimed) : raycastPoint(player, level, 20.0);
                VoxelEffects.emit(level, VoxelCue.Kind.TRACE, EffectProfile.STASIS, eye, pt, 1.2f);
                WarframeParticleFx.emitFrostBurst(level, pt, 2.5);
                if (aimed != null) {
                    strike(player, level, aimed, 15.0f);
                    ActiveStatusEngine.apply(player, aimed, StatusType.WF_FREEZE, 1, 120);
                }
                for (LivingEntity splash : hostilesAround(level, player, pt, 4.0)) {
                    if (splash != aimed) ActiveStatusEngine.apply(player, splash, StatusType.COLD, 5, 100);
                }
                level.playSound(null, BlockPos.containing(pt), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.0f, 1.4f);
            }
            case FROST_ICE_WAVE -> {
                Vec3 horiz = new Vec3(look.x, 0, look.z).normalize();
                if (horiz.lengthSqr() < 1e-4) horiz = new Vec3(0, 0, 1);
                for (int s = 1; s <= 7; s++) {
                    Vec3 seg = pos.add(horiz.scale(s * 2.0));
                    WarframeParticleFx.emitFrostBurst(level, seg, 1.8);
                    for (LivingEntity v : hostilesAround(level, player, seg, 3.0)) {
                        strike(player, level, v, 9.5f);
                        ActiveStatusEngine.apply(player, v, StatusType.COLD, 6, 140);
                    }
                }
                level.playSound(null, player.blockPosition(), SoundEvents.GLASS_PLACE, SoundSource.PLAYERS, 1.0f, 0.8f);
            }
            case FROST_SNOW_GLOBE -> {
                state.setSnowGlobe(pos, 360);
                WarframeParticleFx.emitFrostBurst(level, pos, 5.0);
                for (LivingEntity v : hostilesInBox(level, player, 5.5)) {
                    ActiveStatusEngine.apply(player, v, StatusType.WF_FREEZE, 1, 80);
                    Vec3 push = v.position().subtract(pos).normalize().scale(1.15);
                    v.push(push.x, 0.3, push.z);
                    v.hurtMarked = true;
                }
                level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.95f, 1.4f);
            }
            case FROST_AVALANCHE -> {
                List<LivingEntity> foes = hostilesInBox(level, player, 15.0);
                WarframeParticleFx.emitFrostBurst(level, pos, 7.2);
                for (LivingEntity v : foes) {
                    strike(player, level, v, 24.0f);
                    ActiveStatusEngine.apply(player, v, StatusType.WF_FREEZE, 1, 140);
                    ActiveStatusEngine.apply(player, v, StatusType.CORROSIVE, 8, 200);
                }
                ActiveStatusEngine.addOverguard(player, 8.0f + foes.size() * 4.5f, 60.0f);
                level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.0f, 1.3f);
            }

            // --- 10. Follie ---
            case FOLLIE_INKWELL_MIRAGE -> {
                state.setInkwell(pos, 160);
                state.setRemediumInvulnTicks(25);
                player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 50, 0, false, false));
                WarframeParticleFx.emitFollieInkSplash(level, pos, 3.2);
                Vec3 back = look.multiply(1, 0, 1).normalize().scale(-1.2).add(0, 0.35, 0);
                player.push(back.x, back.y, back.z);
                player.hurtMarked = true;
                level.playSound(null, player.blockPosition(), SoundEvents.SQUID_SQUIRT, SoundSource.PLAYERS, 1.0f, 0.95f);
            }
            case FOLLIE_SHADOWGRAPH -> {
                Vec3 barrel = raycastPoint(player, level, 16.0);
                WarframeParticleFx.emitFollieInkSplash(level, barrel, 4.2);
                VoxelEffects.explosion(level, EffectProfile.TAKEN, barrel, 4.2f);
                for (LivingEntity v : hostilesAround(level, player, barrel, 6.0)) {
                    float scaled = 14.0f + Math.min(28.0f, v.getMaxHealth() * 0.14f);
                    strike(player, level, v, scaled);
                    ActiveStatusEngine.apply(player, v, StatusType.ELECTRICITY, 3, 120);
                    ActiveStatusEngine.apply(player, v, StatusType.TOXIN, 3, 120);
                }
                level.playSound(null, BlockPos.containing(barrel), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.95f, 1.25f);
            }
            case FOLLIE_SELF_PORTRAIT -> {
                state.setSelfPortraitTicks(280);
                ActiveStatusEngine.cleanseNegativeStatuses(player);
                WarframeParticleFx.emitFollieInkSplash(level, pos, 2.6);
                level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0f, 1.2f);
            }
            case FOLLIE_PLEIN_AIR -> {
                // Hoists foes midair on Ink Balloons for 3.5s (70t), stripping 80% armor, then violently slams them down!
                state.setPleinAirSlamTicks(70);
                WarframeParticleFx.emitFollieInkSplash(level, pos, 5.5);
                for (LivingEntity v : hostilesInBox(level, player, 14.0)) {
                    v.getPersistentData().putLong("aa_wf_plein_air_until", now + 75L);
                    ActiveStatusEngine.apply(player, v, StatusType.SUSPEND, 1, 70);
                    ActiveStatusEngine.apply(player, v, StatusType.CORROSIVE, 10, 200);
                    strike(player, level, v, 14.0f);
                }
                level.playSound(null, player.blockPosition(), SoundEvents.SQUID_SQUIRT, SoundSource.PLAYERS, 1.1f, 0.7f);
            }

            // --- 11. Citrine ---
            case CITRINE_FRACTURED_BLAST -> {
                int hit = 0;
                WarframeParticleFx.emitCitrinePrismatic(level, pos.add(look.scale(2.5)), 3.0);
                for (LivingEntity v : hostilesInBox(level, player, 10.0)) {
                    if (centerOf(v).subtract(eye).normalize().dot(look) < 0.35) continue;
                    v.getPersistentData().putLong("aa_wf_fractured_until", now + 160L);
                    strike(player, level, v, 14.5f);
                    ActiveStatusEngine.apply(player, v, StatusType.SLASH_BLEED, 3, 120);
                    ActiveStatusEngine.apply(player, v, StatusType.IMPACT, 2, 100);
                    hit++;
                }
                player.heal(2.5f + hit * 1.5f);
                level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.1f, 1.1f);
            }
            case CITRINE_PRESERVING_SHELL -> {
                ActiveStatusEngine.apply(player, player, StatusType.PRESERVING_SHELL, 4, 280);
                for (ServerPlayer ally : level.getEntitiesOfClass(ServerPlayer.class, player.getBoundingBox().inflate(14.0))) {
                    if (ally != player && ally.isAlive() && !ally.isSpectator()) {
                        ActiveStatusEngine.apply(player, ally, StatusType.PRESERVING_SHELL, 4, 280);
                    }
                }
                WarframeParticleFx.emitCitrinePrismatic(level, pos, 2.8);
                level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_STEP, SoundSource.PLAYERS, 1.1f, 1.3f);
            }
            case CITRINE_PRISMATIC_GEM -> {
                Vec3 gemPos = pos.add(look.multiply(1, 0, 1).normalize().scale(2.0)).add(0, 1.2, 0);
                state.setPrismaticGem(gemPos, 240);
                WarframeParticleFx.emitCitrinePrismatic(level, gemPos.subtract(0, 1.0, 0), 3.4);
                level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0f, 1.45f);
            }
            case CITRINE_CRYSTALLIZE -> {
                for (LivingEntity v : hostilesInBox(level, player, 14.0)) {
                    if (centerOf(v).subtract(eye).normalize().dot(look) < 0.25) continue;
                    v.getPersistentData().putLong(TAG_CRYSTAL_UNTIL, now + 120L);
                    v.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 5, false, true));
                    v.addEffect(new MobEffectInstance(MobEffects.GLOWING, 120, 0, false, false));
                    WarframeParticleFx.emitCitrinePrismatic(level, v.position(), 1.6);
                    strike(player, level, v, 12.5f);
                }
                level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_CLUSTER_PLACE, SoundSource.PLAYERS, 1.1f, 0.85f);
            }

            // --- 12. Styanax ---
            case STYANAX_AXIOS_JAVELIN -> {
                Vec3 pt = raycastPoint(player, level, 22.0);
                VoxelEffects.emit(level, VoxelCue.Kind.TRACE, EffectProfile.ETHER, eye, pt, 1.25f);
                WarframeParticleFx.transitionRing(level, pt, 4.2, 20, 0x38D9FF, 0xFFE8A3, 1.5f, 0.2);
                for (LivingEntity v : hostilesAround(level, player, pt, 7.5)) {
                    Vec3 pull = pt.subtract(v.position()).scale(0.48).add(0, 0.2, 0);
                    v.push(pull.x, pull.y, pull.z);
                    v.hurtMarked = true;
                    strike(player, level, v, 15.0f);
                    ActiveStatusEngine.apply(player, v, StatusType.PUNCTURE, 3, 120);
                }
                level.playSound(null, BlockPos.containing(pt), SoundEvents.TRIDENT_HIT_GROUND, SoundSource.PLAYERS, 1.0f, 1.2f);
            }
            case STYANAX_THARROS_STRIKE -> {
                int hit = 0;
                for (LivingEntity v : hostilesInBox(level, player, 8.5)) {
                    if (centerOf(v).subtract(eye).normalize().dot(look) < 0.25) continue;
                    v.getPersistentData().putLong(TAG_THARROS_UNTIL, now + 180L);
                    v.getPersistentData().putFloat("CorpusShield", 0f);
                    ActiveStatusEngine.apply(player, v, StatusType.CORROSIVE, 6, 180);
                    strike(player, level, v, 12.0f);
                    Vec3 push = v.position().subtract(pos).normalize().scale(0.85);
                    v.push(push.x, 0.25, push.z);
                    v.hurtMarked = true;
                    hit++;
                }
                player.heal(Math.min(10.0f, hit * 2.5f));
                level.playSound(null, player.blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1.0f, 1.15f);
            }
            case STYANAX_RALLY_POINT -> {
                state.setRallyPointTicks(320);
                ActiveStatusEngine.addOverguard(player, 14.0f, 55.0f);
                for (Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(14.0), m -> isValidHostile(player, m))) {
                    mob.setTarget(player);
                }
                level.playSound(null, player.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.PLAYERS, 0.7f, 1.4f);
            }
            case STYANAX_FINAL_STAND -> {
                state.setFinalStandTicks(70);
                player.push(0, 0.65, 0);
                player.hurtMarked = true;
                player.fallDistance = 0f;
                level.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_RIPTIDE_2.value(), SoundSource.PLAYERS, 1.0f, 1.25f);
            }

            // --- 13. Gyre ---
            case GYRE_ARCSPHERE -> {
                Vec3 pt = raycastPoint(player, level, 18.0);
                state.setArcsphere(pt, 160);
                for (LivingEntity v : hostilesAround(level, player, pt, 5.5)) {
                    strike(player, level, v, 14.0f);
                    ActiveStatusEngine.apply(player, v, StatusType.ELECTRICITY, 3, 100);
                }
                level.playSound(null, BlockPos.containing(pt), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.75f, 1.5f);
            }
            case GYRE_COIL_HORIZON -> {
                if (state.coilHorizonTicks() > 2 && state.coilHorizonCenter() != null) {
                    state.setCoilHorizon(state.coilHorizonCenter(), 1);
                } else {
                    Vec3 pt = raycastPoint(player, level, 16.0);
                    state.setCoilHorizon(pt, 40);
                    for (LivingEntity v : hostilesAround(level, player, pt, 9.5)) {
                        Vec3 pull = pt.subtract(v.position()).scale(0.45).add(0, 0.2, 0);
                        v.push(pull.x, pull.y, pull.z);
                        v.hurtMarked = true;
                        ActiveStatusEngine.apply(player, v, StatusType.ELECTRICITY, 3, 120);
                    }
                    level.playSound(null, BlockPos.containing(pt), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.0f, 1.4f);
                }
            }
            case GYRE_CATHODE_GRACE -> {
                state.setCathodeGraceTicks(280);
                ActiveStatusEngine.apply(player, player, StatusType.AMPLIFIED, 1, 280);
                level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.9f, 1.65f);
            }
            case GYRE_ROTORSWELL -> {
                state.setRotorswellTicks(280);
                level.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 0.85f, 1.5f);
            }

            // --- 14. Caliban ---
            case CALIBAN_RAZOR_GYRE -> {
                Vec3 horiz = new Vec3(look.x, 0, look.z).normalize();
                if (horiz.lengthSqr() < 1e-4) horiz = new Vec3(0, 0, 1);
                state.setRazorGyre(horiz, 28);
                level.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_RIPTIDE_3.value(), SoundSource.PLAYERS, 0.95f, 0.95f);
            }
            case CALIBAN_SENTIENT_WRATH -> {
                WarframeParticleFx.emitEidolonPulse(level, pos, 6.0);
                for (LivingEntity v : hostilesInBox(level, player, 14.0)) {
                    v.getPersistentData().putLong(TAG_WRATH_UNTIL, now + 180L);
                    ActiveStatusEngine.apply(player, v, StatusType.SUSPEND, 1, 80);
                    strike(player, level, v, 15.0f);
                }
                level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 0.7f, 1.3f);
            }
            case CALIBAN_LETHAL_PROGENY -> {
                state.setProgeny(pos.add(look.multiply(1, 0, 1).normalize().scale(2.0)), 280);
                grantAbsorption(player, 6.0f);
                level.playSound(null, player.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.95f, 0.9f);
            }
            case CALIBAN_FUSION_STRIKE -> {
                Vec3 pt = raycastPoint(player, level, 20.0);
                Vec3 side = look.cross(new Vec3(0, 1, 0)).normalize();
                for (int b = -1; b <= 1; b++) {
                    VoxelEffects.emit(level, VoxelCue.Kind.TRACE, EffectProfile.RESONANCE, eye.add(side.scale(b * 0.9)), pt, 1.5f);
                }
                WarframeParticleFx.emitEidolonPulse(level, pt, 5.2);
                VoxelEffects.explosion(level, EffectProfile.RESONANCE, pt, 5.2f);
                for (LivingEntity v : hostilesAround(level, player, pt, 7.5)) {
                    ActiveStatusEngine.apply(player, v, StatusType.CORROSIVE, 10, 240);
                    v.getPersistentData().putFloat("CorpusShield", 0f);
                    strike(player, level, v, 28.0f);
                }
                level.playSound(null, BlockPos.containing(pt), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.0f, 0.9f);
            }

            // --- 15. Yareli ---
            case YARELI_SEA_SNARES -> {
                int n = 0;
                for (LivingEntity v : hostilesInBox(level, player, 15.0)) {
                    VoxelEffects.emit(level, VoxelCue.Kind.TRACE, EffectProfile.ETHER, eye, centerOf(v), 0.95f);
                    ActiveStatusEngine.apply(player, v, StatusType.SUSPEND, 1, 90);
                    ActiveStatusEngine.apply(player, v, StatusType.COLD, 4, 120);
                    ActiveStatusEngine.apply(player, v, StatusType.WEAKEN, 2, 140);
                    strike(player, level, v, 11.5f);
                    if (++n >= 5) break;
                }
                level.playSound(null, player.blockPosition(), SoundEvents.BUBBLE_COLUMN_UPWARDS_INSIDE, SoundSource.PLAYERS, 1.0f, 1.3f);
            }
            case YARELI_MERULINA_DASH -> {
                state.setMerulinaTicks(200);
                ActiveStatusEngine.cleanseNegativeStatuses(player);
                player.push(look.x * 1.30, 0.30, look.z * 1.30);
                player.hurtMarked = true;
                player.fallDistance = 0f;
                int snares = 0;
                for (LivingEntity v : hostilesInBox(level, player, 9.0)) {
                    ActiveStatusEngine.apply(player, v, StatusType.COLD, 3, 100);
                    ActiveStatusEngine.apply(player, v, StatusType.WEAKEN, 1, 100);
                    if (++snares >= 3) break;
                }
                level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.PLAYERS, 0.85f, 1.3f);
            }
            case YARELI_AQUABLADES -> {
                // Sneak-casting while Aquablades are active hurls a pressurized water blade projectile!
                if (state.aquabladesTicks() > 20 && player.isShiftKeyDown()) {
                    Vec3 pt = raycastPoint(player, level, 18.0);
                    VoxelEffects.emit(level, VoxelCue.Kind.TRACE, EffectProfile.ETHER, eye, pt, 1.25f);
                    for (LivingEntity v : hostilesAround(level, player, pt, 3.6)) {
                        strike(player, level, v, 18.0f);
                        ActiveStatusEngine.apply(player, v, StatusType.SLASH_BLEED, 4, 140);
                    }
                } else {
                    state.setAquabladesTicks(260);
                }
                level.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_RETURN, SoundSource.PLAYERS, 1.0f, 1.35f);
            }
            case YARELI_RIPTIDE -> {
                Vec3 center = raycastPoint(player, level, 16.0);
                state.setRiptide(center, 50);
                level.playSound(null, BlockPos.containing(center), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.PLAYERS, 1.0f, 0.95f);
            }

            // --- 16. Lavos (Valence Element Mixing: 0=Toxin, 1=Cold, 2=Electricity, 3=Heat) ---
            case LAVOS_OPHIDIAN_BITE -> {
                int prior = state.consumeLavosImbuedElement();
                state.setLavosImbuedElement(0); // Imbue Toxin for next cast
                WarframeParticleFx.emitLavosAlchemy(level, pos.add(look.scale(2.2)), 0, 2.8);
                float dealt = 0f;
                for (LivingEntity v : hostilesInBox(level, player, 8.5)) {
                    if (centerOf(v).subtract(eye).normalize().dot(look) < 0.35) continue;
                    strike(player, level, v, 15.5f);
                    ActiveStatusEngine.apply(player, v, StatusType.TOXIN, 4, 140);
                    applyLavosMixedStatus(player, v, 0, prior);
                    dealt += 15.5f;
                }
                if (dealt > 0f) player.heal(Math.min(12.0f, dealt * 0.25f));
                level.playSound(null, player.blockPosition(), SoundEvents.PHANTOM_BITE, SoundSource.PLAYERS, 1.0f, 0.9f);
            }
            case LAVOS_VIAL_RUSH -> {
                int prior = state.consumeLavosImbuedElement();
                state.setLavosImbuedElement(1); // Imbue Cold for next cast
                Vec3 dir = look.multiply(1.0, 0.15, 1.0).normalize();
                if (dir.lengthSqr() < 1e-4) dir = new Vec3(0, 0, 1);
                state.setVialRush(dir, 24);
                state.setVialPool(pos, 120);
                WarframeParticleFx.emitLavosAlchemy(level, pos, 1, 3.2);
                for (LivingEntity v : hostilesInBox(level, player, 5.0)) {
                    applyLavosMixedStatus(player, v, 1, prior);
                }
                level.playSound(null, player.blockPosition(), SoundEvents.SPLASH_POTION_BREAK, SoundSource.PLAYERS, 1.1f, 0.9f);
            }
            case LAVOS_TRANSMUTATION_PROBE -> {
                int prior = state.consumeLavosImbuedElement();
                state.setLavosImbuedElement(2); // Imbue Electricity for next cast
                Vec3 pt = raycastPoint(player, level, 16.0);
                VoxelEffects.emit(level, VoxelCue.Kind.TRACE, EffectProfile.ARC, eye, pt, 1.15f);
                WarframeParticleFx.emitLavosAlchemy(level, pt, 2, 3.4);
                int zapped = 0;
                for (LivingEntity v : hostilesAround(level, player, pt, 6.5)) {
                    strike(player, level, v, 12.0f);
                    ActiveStatusEngine.apply(player, v, StatusType.ELECTRICITY, 3, 120);
                    applyLavosMixedStatus(player, v, 2, prior);
                    zapped++;
                }
                if (zapped > 0) {
                    VoidBoundCombatEngine.siphonBinderCooldowns(player, 60);
                    state.shaveAllCooldowns(60);
                    level.addFreshEntity(new ItemEntity(level, pt.x, pt.y + 0.3, pt.z,
                            new ItemStack(ProgressionItems.item(ProgressionItems.PRIMARY_AMMO), 1)));
                    level.addFreshEntity(new ItemEntity(level, pt.x + 0.2, pt.y + 0.3, pt.z,
                            new ItemStack(ProgressionItems.item(ProgressionItems.ENERGY_ORB), 1)));
                }
                level.playSound(null, BlockPos.containing(pt), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.9f, 1.55f);
            }
            case LAVOS_CATALYZE -> {
                int prior = state.consumeLavosImbuedElement();
                state.setLavosImbuedElement(3); // Imbue Heat for next cast
                WarframeParticleFx.emitLavosAlchemy(level, pos, 3, 6.2);
                for (LivingEntity v : hostilesInBox(level, player, 16.0)) {
                    int statuses = Math.max(countActiveStatuses(v, now), ActiveStatusEngine.countHostileStatuses(v, now));
                    float dmg = 16.0f * (1.0f + Math.min(4.0f, statuses * 0.75f));
                    ActiveStatusEngine.apply(player, v, StatusType.HEAT, 4, 140);
                    applyLavosMixedStatus(player, v, 3, prior);
                    strike(player, level, v, dmg);
                }
                level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.1f, 0.95f);
            }

            // --- 17. Wukong ---
            case WUKONG_CELESTIAL_TWIN -> {
                state.setCelestialTwinTicks(400);
                state.setTwinPos(pos.add(look.cross(new Vec3(0, 1, 0)).normalize().scale(1.4)));
                WarframeParticleFx.helixSpiral(level, state.twinPos(), 1.9, 0.65, 12, 0xFFB703, 0xFFF3B0, 1.35f);
                level.playSound(null, player.blockPosition(), SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.PLAYERS, 1.0f, 1.15f);
            }
            case WUKONG_CLOUD_WALKER -> {
                state.setCloudWalkerTicks(60);
                state.setCloudWalkerLastPos(pos);
                ActiveStatusEngine.cleanseNegativeStatuses(player);
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 65, 3, false, false));
                player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 60, 0, false, false));
                player.push(look.x * 1.18, Math.max(0.38, look.y * 0.80), look.z * 1.18);
                player.hurtMarked = true;
                player.fallDistance = 0f;
                player.heal(4.0f);
                level.playSound(null, player.blockPosition(), SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), SoundSource.PLAYERS, 0.9f, 1.3f);
            }
            case WUKONG_DEFY -> {
                if (state.defyTicks() > 0) {
                    detonateWukongDefy(player, level, state);
                } else {
                    state.startDefy(60);
                    for (Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(12.0), m -> isValidHostile(player, m))) {
                        mob.setTarget(player);
                    }
                    level.playSound(null, player.blockPosition(), SoundEvents.ANVIL_PLACE, SoundSource.PLAYERS, 0.75f, 1.4f);
                }
            }

            // --- 18. Gauss ---
            case GAUSS_MACH_RUSH -> {
                state.addGaussBattery(22f);
                Vec3 horiz = look.multiply(1.0, 0.2, 1.0).normalize();
                if (horiz.lengthSqr() < 1e-4) horiz = new Vec3(0, 0, 1);
                state.setMachRush(horiz, 12);
                player.setDeltaMovement(horiz.x * 1.85, Math.max(0.15, horiz.y * 0.6), horiz.z * 1.85);
                player.hurtMarked = true;
                player.fallDistance = 0f;
                WarframeParticleFx.emitGaussMachBoom(level, pos, state.sunderMode() == 2, state.sunderMode() == 1);
                level.playSound(null, player.blockPosition(), SoundEvents.BREEZE_SHOOT, SoundSource.PLAYERS, 1.0f, 1.35f);
            }
            case GAUSS_KINETIC_PLATING -> {
                state.setKineticPlatingTicks(280);
                state.addGaussBattery(20f);
                WarframeParticleFx.transitionRing(level, pos, 2.2, 16, 0x00BBF9, 0xF15BB5, 1.35f, 0.9);
                level.playSound(null, player.blockPosition(), SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.PLAYERS, 1.0f, 1.35f);
            }
            case GAUSS_THERMAL_SUNDER -> {
                boolean heatCast = player.isShiftKeyDown();
                int newMode = heatCast ? 2 : 1;
                boolean redlineOverdrive = state.redlineTicks() > 0;
                boolean comboBlast = state.sunderTicks() > 0 && state.sunderCenter() != null
                        && state.sunderCenter().distanceToSqr(pos) <= 100.0
                        && state.sunderMode() != 0 && state.sunderMode() != newMode;

                WarframeParticleFx.emitThermalSunderRing(level, pos, newMode, comboBlast);
                for (LivingEntity v : hostilesInBox(level, player, 12.0)) {
                    boolean hadCold = ActiveStatusEngine.has(v, StatusType.COLD, now) || ActiveStatusEngine.has(v, StatusType.WF_FREEZE, now);
                    boolean hadHeat = ActiveStatusEngine.has(v, StatusType.HEAT, now);
                    if (comboBlast || (heatCast && hadCold) || (!heatCast && hadHeat)) {
                        // Thermal Sunder Blast fusion: implodes on Cold->Heat, explodes outward on Heat->Cold, strips armor!
                        strike(player, level, v, redlineOverdrive ? 30.0f : 22.0f);
                        ActiveStatusEngine.apply(player, v, StatusType.BLAST, 10, 100);
                        ActiveStatusEngine.apply(player, v, StatusType.CORROSIVE, redlineOverdrive ? 10 : 7, 200);
                        Vec3 impulse = heatCast
                                ? pos.subtract(v.position()).normalize().scale(0.65) // Cold -> Heat implosion pull
                                : v.position().subtract(pos).normalize().scale(0.85); // Heat -> Cold blast push
                        v.push(impulse.x, 0.32, impulse.z);
                        v.hurtMarked = true;
                    } else if (heatCast) {
                        strike(player, level, v, 15.5f);
                        ActiveStatusEngine.apply(player, v, StatusType.HEAT, redlineOverdrive ? 6 : 4, 160);
                    } else {
                        strike(player, level, v, 14.5f);
                        if (redlineOverdrive) {
                            ActiveStatusEngine.apply(player, v, StatusType.WF_FREEZE, 1, 120);
                        } else {
                            ActiveStatusEngine.apply(player, v, StatusType.COLD, 6, 160);
                        }
                    }
                }
                if (comboBlast) {
                    state.setThermalSunder(null, 0, 0);
                    state.addGaussBattery(15f);
                } else {
                    state.setThermalSunder(pos, newMode, 160);
                    state.addGaussBattery(heatCast ? -10f : 12f);
                }
                level.playSound(null, player.blockPosition(),
                        comboBlast ? SoundEvents.GENERIC_EXPLODE.value() : (heatCast ? SoundEvents.BLAZE_SHOOT : SoundEvents.GLASS_BREAK),
                        SoundSource.PLAYERS, 1.0f, 1.15f);
            }
            case GAUSS_REDLINE -> {
                state.setRedlineTicks(320);
                state.addGaussBattery(35f);
                state.addRedlineCounter(20f);
                ActiveStatusEngine.apply(player, player, StatusType.REDLINE_BUFF, 1, 320);
                WarframeParticleFx.emitGaussMachBoom(level, pos, true, false);
                level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0f, 1.75f);
            }

            // --- 19. Revenant ---
            case REVENANT_ENTHRALL -> {
                LivingEntity aimed = aimedHostile(player, level, 20.0);
                if (aimed == null) aimed = hostilesInBox(level, player, 10.0).stream().findFirst().orElse(null);
                if (aimed != null) {
                    aimed.getPersistentData().putLong("aa_wf_thrall_until", now + 280L);
                    aimed.getPersistentData().putUUID("aa_wf_thrall_owner", player.getUUID());
                    aimed.addEffect(new MobEffectInstance(MobEffects.GLOWING, 280, 0, false, false));
                    if (aimed instanceof Mob mob) {
                        retargetMobToNearestPeer(level, player, mob, 18.0);
                    }
                    WarframeParticleFx.emitEidolonPulse(level, aimed.position(), 2.2);
                }
                level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_TENDRIL_CLICKS, SoundSource.PLAYERS, 1.0f, 1.3f);
            }
            case REVENANT_MESMER_SKIN -> {
                ActiveStatusEngine.apply(player, player, StatusType.MESMER_SKIN, 10, 440);
                WarframeParticleFx.emitEidolonPulse(level, pos, 3.0);
                level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0f, 0.85f);
            }
            case REVENANT_REAVE -> {
                Vec3 end = raycastPoint(player, level, 12.0).subtract(look.scale(0.6));
                WarframeParticleFx.transitionRay(level, pos.add(0, 0.9, 0), end.add(0, 0.9, 0), 9, 0x48F5D4, 0xFF4D6D, 1.55f);
                VoxelEffects.emit(level, VoxelCue.Kind.TRACE, EffectProfile.VOID, pos.add(0, 0.9, 0), end.add(0, 0.9, 0), 1.5f);
                int thrallsLeeched = 0;
                for (LivingEntity v : level.getEntitiesOfClass(LivingEntity.class, new AABB(pos, end).inflate(2.4), e -> isValidHostile(player, e))) {
                    boolean thrall = v.getPersistentData().getLong("aa_wf_thrall_until") > now;
                    float pct = thrall ? 0.28f : 0.12f;
                    float drain = Math.max(8.0f, v.getMaxHealth() * pct);
                    strike(player, level, v, drain);
                    player.heal(thrall ? 5.0f : 3.0f);
                    grantAbsorption(player, thrall ? 3.5f : 2.0f);
                    if (thrall) thrallsLeeched++;
                }
                if (thrallsLeeched > 0) {
                    ActiveStatusEngine.apply(player, player, StatusType.MESMER_SKIN, thrallsLeeched, 440);
                }
                player.teleportTo(end.x, end.y, end.z);
                player.fallDistance = 0f;
                level.playSound(null, player.blockPosition(), SoundEvents.PHANTOM_FLAP, SoundSource.PLAYERS, 1.0f, 0.8f);
            }
            case REVENANT_DANSE_MACABRE -> {
                state.setDanseMacabreTicks(120);
                WarframeParticleFx.emitEidolonPulse(level, pos, 5.4);
                level.playSound(null, player.blockPosition(), SoundEvents.BEACON_AMBIENT, SoundSource.PLAYERS, 1.0f, 1.35f);
            }

            // --- 20. Wisp ---
            case WISP_RESERVOIRS -> {
                // Plants a persistent 30s (600t) Fused Tri-Mote Reservoir pod on the ground!
                state.setReservoir(pos, 600);
                WarframeParticleFx.emitWispMoteBloom(level, pos);
                applyWispMotesInArea(player, level, pos, 6.5);
                level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_CLUSTER_HIT, SoundSource.PLAYERS, 1.0f, 1.25f);
            }
            case WISP_WIL_O_WISP -> {
                if (state.wilOWispTicks() > 0 && state.wilOWispPos() != null) {
                    Vec3 dest = state.wilOWispPos();
                    player.teleportTo(dest.x, dest.y, dest.z);
                    player.fallDistance = 0f;
                    state.setWilOWisp(null, null, 0);
                    state.setRemediumInvulnTicks(60);
                    WarframeParticleFx.emitWispMoteBloom(level, dest);
                    for (LivingEntity foe : hostilesAround(level, player, dest, 8.5)) {
                        ActiveStatusEngine.apply(player, foe, StatusType.BLIND, 1, 140);
                        ActiveStatusEngine.apply(player, foe, StatusType.RADIATION, 2, 140);
                    }
                } else {
                    state.setWilOWisp(pos.add(0, 0.2, 0), look.scale(0.45), 80);
                    player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 80, 0, false, false));
                }
                level.playSound(null, player.blockPosition(), SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM, SoundSource.PLAYERS, 1.0f, 1.2f);
            }
            case WISP_BREACH_SURGE -> {
                // Synergy: aiming at your active Reservoir teleports Wisp to it and doubles Breach Surge radius!
                double surgeRadius = 15.0;
                if (state.reservoirTicks() > 0 && state.reservoirPos() != null) {
                    Vec3 toRes = state.reservoirPos().add(0, 0.8, 0).subtract(eye);
                    if (toRes.lengthSqr() <= 900.0 && toRes.lengthSqr() > 4.0 && toRes.normalize().dot(look) > 0.70) {
                        Vec3 oldPos = pos;
                        for (LivingEntity v : hostilesAround(level, player, oldPos, 15.0)) {
                            ActiveStatusEngine.apply(player, v, StatusType.BLIND, 1, 160);
                            v.getPersistentData().putLong("aa_wf_breach_until", now + 260L);
                        }
                        player.teleportTo(state.reservoirPos().x, state.reservoirPos().y, state.reservoirPos().z);
                        player.fallDistance = 0f;
                        pos = state.reservoirPos();
                        surgeRadius = 22.0;
                    }
                }
                WarframeParticleFx.transitionRing(level, pos, surgeRadius * 0.45, 26, 0xFF9F1C, 0xFFBF69, 1.7f, 0.6);
                for (LivingEntity v : hostilesAround(level, player, pos, surgeRadius)) {
                    ActiveStatusEngine.apply(player, v, StatusType.BLIND, 1, 160);
                    ActiveStatusEngine.apply(player, v, StatusType.RADIATION, 2, 180);
                    v.getPersistentData().putLong("aa_wf_breach_until", now + 260L);
                }
                level.playSound(null, player.blockPosition(), SoundEvents.END_PORTAL_FRAME_FILL, SoundSource.PLAYERS, 1.0f, 1.35f);
            }
            case WISP_SOL_GATE -> {
                state.setSolGateTicks(100);
                level.playSound(null, player.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.1f, 0.7f);
            }

            // --- 21. Nova ---
            case NOVA_NULL_STAR -> {
                state.setNullStarCharges(14);
                WarframeParticleFx.helixSpiral(level, pos, 1.8, 1.15, 14, 0x9D4EDD, 0x72EFDD, 1.3f);
                level.playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.9f, 1.4f);
            }
            case NOVA_ANTIMATTER_DROP -> {
                // Spawns an aim-steerable Antimatter Orb that absorbs player weapon fire at 4.0x before detonating!
                Vec3 startOrb = eye.add(look.scale(2.0));
                state.startAntimatterDrop(startOrb, 70);
                WarframeParticleFx.transitionRing(level, startOrb, 0.95, 12, 0x9D4EDD, 0x72EFDD, 1.4f, 0.0);
                player.displayClientMessage(Component.literal("Antimatter Drop launched: Shoot the orb to charge 4.0x blast (Recast to detonate)!")
                        .withStyle(ChatFormatting.LIGHT_PURPLE), true);
                level.playSound(null, player.blockPosition(), SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.PLAYERS, 0.95f, 1.45f);
            }
            case NOVA_WORMHOLE -> {
                Vec3 entry = pos.add(look.multiply(1, 0, 1).normalize().scale(1.8));
                Vec3 dest = raycastPoint(player, level, 24.0).subtract(look.scale(0.7));
                state.setWormhole(entry, dest, 160, 4);
                WarframeParticleFx.transitionRay(level, eye, dest.add(0, 1.0, 0), 12, 0x72EFDD, 0x9D4EDD, 1.5f);
                VoxelEffects.emit(level, VoxelCue.Kind.TRACE, EffectProfile.VOID, eye, dest.add(0, 1.0, 0), 1.5f);
                player.teleportTo(dest.x, dest.y, dest.z);
                player.fallDistance = 0f;
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 80, 2, false, false));
                level.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0f, 1.35f);
            }
            case NOVA_MOLECULAR_PRIME -> {
                // Physically expanding 22m antimatter wave shell (Tap = Slowva, Sneak = Speedva)!
                boolean speedva = player.isShiftKeyDown();
                state.startMolecularPrime(pos, 22.0f, speedva, 22);
                WarframeParticleFx.emitNovaAntimatterWave(level, pos, 2.5, speedva);
                level.playSound(null, player.blockPosition(), SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.PLAYERS, 1.0f, 0.85f);
            }

            // --- 22. Saryn ---
            case SARYN_SPORES -> {
                LivingEntity aimed = aimedHostile(player, level, 22.0);
                if (aimed != null) {
                    infectSarynSpores(player, level, aimed);
                } else {
                    hostilesInBox(level, player, 12.0).stream().findFirst().ifPresent(v -> infectSarynSpores(player, level, v));
                }
                level.playSound(null, player.blockPosition(), SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 1.0f, 1.25f);
            }
            case SARYN_MOLT -> {
                // If an active Molt exists, detonate the old one first!
                if (state.moltTicks() > 0 && state.moltCenter() != null) {
                    detonateSarynMolt(player, level, state);
                }
                ActiveStatusEngine.cleanseNegativeStatuses(player);
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 120, 2, false, true));
                state.startMolt(pos, 160);
                WarframeParticleFx.emitSarynContagion(level, pos, 2.8, false);
                for (Mob m : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(10.0), mb -> isValidHostile(player, mb))) {
                    m.setTarget(null);
                }
                level.playSound(null, player.blockPosition(), SoundEvents.SLIME_JUMP, SoundSource.PLAYERS, 1.0f, 0.9f);
            }
            case SARYN_TOXIC_LASH -> {
                ActiveStatusEngine.apply(player, player, StatusType.TOXIC_LASH, 1, 280);
                WarframeParticleFx.emitSarynContagion(level, pos, 2.2, false);
                level.playSound(null, player.blockPosition(), SoundEvents.BREWING_STAND_BREW, SoundSource.PLAYERS, 0.95f, 1.4f);
            }
            case SARYN_MIASMA -> {
                state.setMiasmaTicks(120);
                WarframeParticleFx.emitSarynContagion(level, pos, 7.5, true);
                for (LivingEntity v : hostilesInBox(level, player, 16.0)) {
                    boolean infected = v.getPersistentData().getLong("aa_wf_spores_until") > now
                            || ActiveStatusEngine.has(v, StatusType.TOXIN, now);
                    strike(player, level, v, infected ? 36.0f : 9.0f);
                    ActiveStatusEngine.apply(player, v, StatusType.VIRAL, 4, 180);
                    v.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 3, false, true));
                }
                level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.85f, 1.45f);
            }

            // --- 23. Dante (Live 2-Verse Noctua Sequence Tracking -> 4 Distinct Final Verses) ---
            case DANTE_LIGHT_VERSE -> {
                state.pushVerse(1);
                WarframeParticleFx.emitNoctuaVerseInscribe(level, pos, look, true);
                for (ServerPlayer ally : level.getEntitiesOfClass(ServerPlayer.class, player.getBoundingBox().inflate(14.0))) {
                    if (ally.isAlive() && !ally.isSpectator()) {
                        ally.heal(8.0f);
                        ActiveStatusEngine.addOverguard(ally, 15.0f, 65.0f);
                    }
                }
                player.displayClientMessage(Component.literal("Noctua Inscribed: " + state.verseSequenceHud())
                        .withStyle(ChatFormatting.GOLD), true);
                level.playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.1f, 1.35f);
            }
            case DANTE_DARK_VERSE -> {
                state.pushVerse(2);
                WarframeParticleFx.emitNoctuaVerseInscribe(level, pos, look, false);
                for (LivingEntity v : hostilesInBox(level, player, 14.0)) {
                    if (centerOf(v).subtract(eye).normalize().dot(look) < 0.28) continue;
                    Vec3 pull = pos.add(look.scale(2.2)).subtract(v.position()).normalize().scale(0.32);
                    v.push(pull.x, 0.12, pull.z);
                    v.hurtMarked = true;
                    strike(player, level, v, 16.5f);
                    ActiveStatusEngine.apply(player, v, StatusType.SLASH_BLEED, 4, 160);
                }
                player.displayClientMessage(Component.literal("Noctua Inscribed: " + state.verseSequenceHud())
                        .withStyle(ChatFormatting.RED), true);
                level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0f, 0.8f);
            }
            case DANTE_WORDWARDEN -> {
                state.setWordwardenTicks(320);
                for (ServerPlayer ally : level.getEntitiesOfClass(ServerPlayer.class, player.getBoundingBox().inflate(14.0))) {
                    if (ally.isAlive() && !ally.isSpectator()) {
                        ally.getPersistentData().putLong("aa_wf_wordwarden_until", now + 320L);
                    }
                }
                WarframeParticleFx.emitFinalVerseGrand(level, pos, 3);
                level.playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0f, 1.4f);
            }
            case DANTE_FINAL_VERSE -> {
                int v1 = state.verseSlot1();
                int v2 = state.verseSlot2();
                state.clearVerses();
                if (v1 == 1 && v2 == 1) {
                    // 1. L + L = TRIUMPH (+40 Overguard, raised cap 90, + 16s kill Overguard regeneration!)
                    state.setLastFinalVerseKind(1);
                    state.setTriumphRegenTicks(320);
                    WarframeParticleFx.emitFinalVerseGrand(level, pos, 1);
                    for (ServerPlayer ally : level.getEntitiesOfClass(ServerPlayer.class, player.getBoundingBox().inflate(16.0))) {
                        if (ally.isAlive() && !ally.isSpectator()) {
                            ActiveStatusEngine.addOverguard(ally, 40.0f, 90.0f);
                            ally.heal(12.0f);
                        }
                    }
                    player.displayClientMessage(Component.literal("FINAL VERSE: TRIUMPH (+40 Squad Overguard & 16s Kill Regen)")
                            .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true);
                } else if (v1 == 2 && v2 == 2) {
                    // 2. D + D = TRAGEDY (Instant 3.0x cashout detonation of all Slash/Heat/Toxin/Scorch/Gas DoTs!)
                    state.setLastFinalVerseKind(2);
                    WarframeParticleFx.emitFinalVerseGrand(level, pos, 2);
                    int detonated = 0;
                    for (LivingEntity foe : hostilesInBox(level, player, 16.0)) {
                        strike(player, level, foe, 14.0f);
                        float cashout = ActiveStatusEngine.detonateActiveDoTs(player, foe, 3.0f * pot(player));
                        if (cashout > 0f) {
                            detonated++;
                            WarframeParticleFx.transitionRing(level, foe.position(), 1.8, 12, 0xFF1744, 0x2B0514, 1.5f, 0.6);
                        } else {
                            ActiveStatusEngine.apply(player, foe, StatusType.SLASH_BLEED, 4, 140);
                        }
                    }
                    player.displayClientMessage(Component.literal("FINAL VERSE: TRAGEDY (3.0x DoT Detonation across " + detonated + " targets)")
                            .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD), true);
                } else if (v1 == 1 && v2 == 2) {
                    // 3. L + D = WORDWARDEN (18s Squad Noctua Tomes echoing all ranged & melee attacks!)
                    state.setLastFinalVerseKind(3);
                    state.setWordwardenTicks(360);
                    WarframeParticleFx.emitFinalVerseGrand(level, pos, 3);
                    for (ServerPlayer ally : level.getEntitiesOfClass(ServerPlayer.class, player.getBoundingBox().inflate(16.0))) {
                        if (ally.isAlive() && !ally.isSpectator()) {
                            ally.getPersistentData().putLong("aa_wf_wordwarden_until", now + 360L);
                        }
                    }
                    int opening = 0;
                    for (LivingEntity foe : hostilesInBox(level, player, 15.0)) {
                        VoxelEffects.emit(level, VoxelCue.Kind.TRACE, EffectProfile.SOLAR, eye.add(-0.5, 0.4, 0), centerOf(foe), 1.0f);
                        strike(player, level, foe, 14.0f);
                        ActiveStatusEngine.apply(player, foe, StatusType.SLASH_BLEED, 3, 140);
                        ActiveStatusEngine.apply(player, foe, StatusType.RADIATION, 2, 140);
                        if (++opening >= 3) break;
                    }
                    player.displayClientMessage(Component.literal("FINAL VERSE: WORDWARDEN (18s Squad Noctua Tomes)")
                            .withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD), true);
                } else {
                    // 4. D + L = PAGEFLIGHT (3 Autonomous Swooping Paragrimm Owls inflicting Slash + Vulnerability + Taunt!)
                    state.setLastFinalVerseKind(4);
                    state.setPageflightTicks(320);
                    WarframeParticleFx.emitFinalVerseGrand(level, pos, 4);
                    for (LivingEntity foe : hostilesInBox(level, player, 15.0)) {
                        foe.getPersistentData().putLong("aa_wf_paragrimm_until", now + 320L);
                        ActiveStatusEngine.apply(player, foe, StatusType.WEAKEN, 2, 240);
                        ActiveStatusEngine.apply(player, foe, StatusType.SLASH_BLEED, 3, 160);
                        strike(player, level, foe, 15.0f);
                    }
                    player.displayClientMessage(Component.literal("FINAL VERSE: PAGEFLIGHT (3 Swooping Paragrimm Owls)")
                            .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD), true);
                }
                level.playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.85f, 1.3f);
            }

            // --- 24. Protea ---
            case PROTEA_GRENADE_FAN -> {
                if (player.isShiftKeyDown()) {
                    // Sneak-cast: Shield Satellites (orbiting satellites restoring Overshields + Overguard!)
                    state.setShieldSatelliteTicks(240);
                    for (ServerPlayer ally : level.getEntitiesOfClass(ServerPlayer.class, player.getBoundingBox().inflate(14.0))) {
                        if (ally.isAlive() && !ally.isSpectator()) {
                            grantAbsorption(ally, 8.0f);
                            ActiveStatusEngine.addOverguard(ally, 12.0f, 50.0f);
                        }
                    }
                    WarframeParticleFx.transitionRing(level, pos, 3.2, 18, 0x00F5D4, 0xFFE66D, 1.4f, 0.9);
                } else {
                    // Tap-cast: 3 Lingering 6s Slash Shrapnel Vortexes in a fan!
                    Vec3 right = look.cross(new Vec3(0, 1, 0)).normalize();
                    for (int fan = -1; fan <= 1; fan++) {
                        Vec3 dir = look.add(right.scale(fan * 0.32)).normalize();
                        Vec3 vPos = raycastPoint(player, level, eye, dir, 12.0);
                        state.addShrapnelVortex(vPos, 120);
                        WarframeParticleFx.transitionRing(level, vPos, 2.4, 14, 0xFF9F1C, 0x38D9FF, 1.35f, 0.3);
                        for (LivingEntity v : hostilesAround(level, player, vPos, 4.2)) {
                            strike(player, level, v, 9.5f);
                            ActiveStatusEngine.apply(player, v, StatusType.SLASH_BLEED, 2, 120);
                            ActiveStatusEngine.apply(player, v, StatusType.IMPACT, 2, 80);
                        }
                    }
                }
                level.playSound(null, player.blockPosition(), SoundEvents.ARMOR_EQUIP_DIAMOND.value(), SoundSource.PLAYERS, 1.0f, 1.4f);
            }
            case PROTEA_BLAZE_ARTILLERY -> {
                state.setBlazeArtillery(pos.add(look.multiply(1, 0, 1).normalize().scale(1.6)).add(0, 1.1, 0), 160);
                level.playSound(null, player.blockPosition(), SoundEvents.DISPENSER_LAUNCH, SoundSource.PLAYERS, 1.0f, 1.2f);
            }
            case PROTEA_DISPENSARY -> {
                state.setDispensary(pos.add(look.multiply(1, 0, 1).normalize().scale(1.5)), 280);
                level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.9f, 1.5f);
            }
            case PROTEA_TEMPORAL_ANCHOR -> {
                if (state.temporalAnchorTicks() > 0) {
                    detonateTemporalAnchor(player, level, state);
                } else {
                    state.startTemporalAnchor(pos, player.getHealth(), state.energy(), 100);
                    WarframeParticleFx.helixSpiral(level, pos, 2.2, 0.95, 14, 0xFF9F1C, 0x72EFDD, 1.4f);
                    level.playSound(null, player.blockPosition(), SoundEvents.RESPAWN_ANCHOR_SET_SPAWN, SoundSource.PLAYERS, 1.0f, 1.5f);
                }
            }

            // --- 25. Rhino ---
            case RHINO_CHARGE -> {
                int combo = state.advanceRhinoChargeCombo(); // 1 -> 2 -> 3 (1x / 2x / 4x)
                float comboMult = combo == 1 ? 1.0f : (combo == 2 ? 2.0f : 4.0f);
                double dashDist = 9.0 + combo * 2.5;
                Vec3 end = raycastPoint(player, level, dashDist).subtract(look.scale(0.6));
                int hitCount = 0;
                for (LivingEntity v : level.getEntitiesOfClass(LivingEntity.class, new AABB(pos, end).inflate(2.4), e -> isValidHostile(player, e))) {
                    boolean stomped = ActiveStatusEngine.has(v, StatusType.SUSPEND, now);
                    strike(player, level, v, 14.0f * comboMult * (stomped ? 2.0f : 1.0f));
                    ActiveStatusEngine.apply(player, v, StatusType.IMPACT, 4, 100);
                    v.push(look.x * 1.15, 0.38, look.z * 1.15);
                    v.hurtMarked = true;
                    hitCount++;
                }
                if (hitCount > 0 && ActiveStatusEngine.has(player, StatusType.IRON_SKIN, now)) {
                    ActiveStatusEngine.addOverguard(player, hitCount * 4.0f, 120.0f);
                }
                player.teleportTo(end.x, end.y, end.z);
                player.fallDistance = 0f;
                level.playSound(null, player.blockPosition(), SoundEvents.RAVAGER_ATTACK, SoundSource.PLAYERS, 1.0f, 0.9f);
            }
            case RHINO_IRON_SKIN -> {
                // Cleanses debuffs and opens a 3s (60t) invulnerable absorption forge converting enemy fire 2.0x into Overguard!
                ActiveStatusEngine.cleanseNegativeStatuses(player);
                state.startIronSkinForge(60);
                ActiveStatusEngine.apply(player, player, StatusType.IRON_SKIN, 30, 480);
                ActiveStatusEngine.addOverguard(player, 32.0f, 120.0f);
                for (Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(12.0), m -> isValidHostile(player, m))) {
                    mob.setTarget(player);
                }
                WarframeParticleFx.emitRhinoStomp(level, pos, 3.0, true);
                level.playSound(null, player.blockPosition(), SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.9f, 1.15f);
            }
            case RHINO_ROAR -> {
                WarframeParticleFx.transitionRing(level, pos, 5.5, 24, 0xFFB703, 0xFB8500, 1.65f, 0.6);
                for (ServerPlayer ally : level.getEntitiesOfClass(ServerPlayer.class, player.getBoundingBox().inflate(16.0))) {
                    if (ally.isAlive() && !ally.isSpectator()) {
                        ally.getPersistentData().putLong("aa_roar_until", now + 400L);
                        ActiveStatusEngine.apply(player, ally, StatusType.ROAR_BUFF, 1, 400);
                    }
                }
                level.playSound(null, player.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 0.85f, 1.1f);
            }
            case RHINO_STOMP -> {
                WarframeParticleFx.emitRhinoStomp(level, pos, 7.5, false);
                int stomped = 0;
                for (LivingEntity v : hostilesInBox(level, player, 15.0)) {
                    strike(player, level, v, 25.0f);
                    ActiveStatusEngine.apply(player, v, StatusType.SUSPEND, 1, 160);
                    stomped++;
                }
                if (stomped > 0 && ActiveStatusEngine.has(player, StatusType.IRON_SKIN, now)) {
                    ActiveStatusEngine.addOverguard(player, stomped * 3.0f, 120.0f);
                }
                level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.1f, 0.65f);
            }

            // --- 26. Mirage ---
            case MIRAGE_HALL_OF_MIRRORS -> {
                state.setHallOfMirrorsTicks(320);
                ActiveStatusEngine.apply(player, player, StatusType.HALL_OF_MIRRORS, 1, 320);
                WarframeParticleFx.emitCitrinePrismatic(level, pos, 2.8);
                level.playSound(null, player.blockPosition(), SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.PLAYERS, 1.0f, 1.35f);
            }
            case MIRAGE_SLEIGHT_OF_HAND -> {
                // Plants 4 proximity Prism Jewels around Mirage (10s) + immediate pulse!
                for (int j = 0; j < 4; j++) {
                    double a = j * (Math.PI / 2.0) + player.getYRot() * (Math.PI / 180.0);
                    Vec3 jPos = pos.add(Math.cos(a) * 4.5, 0.15, Math.sin(a) * 4.5);
                    state.addSleightJewel(jPos, 200);
                    WarframeParticleFx.emitCitrinePrismatic(level, jPos, 1.4);
                }
                for (LivingEntity v : hostilesInBox(level, player, 10.0)) {
                    strike(player, level, v, 11.0f);
                    ActiveStatusEngine.apply(player, v, StatusType.BLIND, 1, 100);
                    ActiveStatusEngine.apply(player, v, StatusType.RADIATION, 3, 140);
                }
                level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0f, 1.6f);
            }
            case MIRAGE_ECLIPSE -> {
                // Sneak = lock Lunar (50% DR), Recast while active = lock Solar (+35% dmg), Tap fresh = dynamic light adaptation!
                if (player.isShiftKeyDown()) {
                    state.setEclipse(360, 2);
                    ActiveStatusEngine.remove(player, StatusType.ECLIPSE_SOLAR);
                    ActiveStatusEngine.apply(player, player, StatusType.ECLIPSE_LUNAR, 1, 360);
                } else if (state.eclipseTicks() > 0 && state.eclipseLockedMode() == 0) {
                    state.setEclipse(360, 1);
                    ActiveStatusEngine.remove(player, StatusType.ECLIPSE_LUNAR);
                    ActiveStatusEngine.apply(player, player, StatusType.ECLIPSE_SOLAR, 1, 360);
                } else {
                    state.setEclipse(360, 0);
                    refreshMirageEclipseByLight(player, level);
                }
                level.playSound(null, player.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.95f, 1.4f);
            }
            case MIRAGE_PRISM -> {
                Vec3 center = pos.add(look.scale(3.0)).add(0, 1.5, 0);
                state.setPrism(center, 140);
                level.playSound(null, BlockPos.containing(center), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0f, 1.5f);
            }
        }
    }

    public static void tickActiveEffects(ServerPlayer player) {
        WarframeAbilityState state = WarframeAbilityState.get(player.getUUID());
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        Vec3 pos = player.position();
        Vec3 look = player.getLookAngle().normalize();

        // Legacy bleed ticks
        if (player.tickCount % 10 == 0) {
            for (LivingEntity target : hostilesInBox(level, player, 28.0)) {
                CompoundTag data = target.getPersistentData();
                if (data.getLong(TAG_BLEED_UNTIL) >= now
                        && data.hasUUID(TAG_BLEED_OWNER)
                        && player.getUUID().equals(data.getUUID(TAG_BLEED_OWNER))) {
                    target.hurt(level.damageSources().playerAttack(player), Math.max(2.0f, data.getFloat(TAG_BLEED_DMG)));
                }
            }
        }

        // Uriel Infernalis & Brimstone
        if (state.infernalisTicks() > 0) {
            Vec3 vel = player.getDeltaMovement();
            if (vel.y < -0.05) {
                player.setDeltaMovement(vel.x * 1.04, look.y > 0.25 ? 0.08 : -0.05, vel.z * 1.04);
                player.hurtMarked = true;
                player.fallDistance = 0f;
            }
            if (player.tickCount % 10 == 0) {
                for (LivingEntity target : hostilesInBox(level, player, 5.5)) {
                    ActiveStatusEngine.apply(player, target, StatusType.HEAT, 2, 100);
                    strike(player, level, target, 5.5f);
                }
            }
        }
        if (state.brimstoneTicks() > 0 && state.brimstoneCenter() != null && player.tickCount % 12 == 0) {
            for (LivingEntity v : hostilesAround(level, player, state.brimstoneCenter(), 9.0)) {
                ActiveStatusEngine.apply(player, v, StatusType.HEAT, 3, 100);
                strike(player, level, v, 6.5f);
            }
        }

        // Mag Magnetize bubble (scales implosion with weapon damage absorbed!)
        if (state.magnetizeTicks() > 0 && state.magnetizeCenter() != null) {
            Vec3 mc = state.magnetizeCenter();
            if (player.tickCount % 6 == 0) {
                for (LivingEntity v : hostilesAround(level, player, mc, 6.5)) {
                    Vec3 pull = mc.subtract(v.position()).scale(0.32);
                    v.push(pull.x, 0.05, pull.z);
                    v.hurtMarked = true;
                    strike(player, level, v, 3.5f);
                }
            }
            if (state.magnetizeTicks() == 1) {
                float bonus = Math.min(45.0f, state.magnetizeStoredDamage());
                VoxelEffects.explosion(level, EffectProfile.MAGNETIC, mc, 4.8f);
                for (LivingEntity v : hostilesAround(level, player, mc, 7.5)) {
                    strike(player, level, v, 20.0f + bonus);
                }
            }
        }

        // Volt Speed, Carried/Static Electric Shield, & Discharge Tesla Coils
        if (state.voltSpeedTicks() > 0 && player.tickCount % 10 == 0) {
            for (LivingEntity v : hostilesInBox(level, player, 3.8)) {
                strike(player, level, v, 5.5f);
                ActiveStatusEngine.apply(player, v, StatusType.ELECTRICITY, 1, 60);
            }
        }
        if (state.voltShieldTicks() > 0 && state.voltShieldPos() != null) {
            if (!state.isVoltShieldCarried() && state.voltSpeedTicks() > 0 && pos.distanceToSqr(state.voltShieldPos()) < 2.25) {
                state.setVoltShieldCarried(true);
            }
            if (state.isVoltShieldCarried()) {
                Vec3 horiz = new Vec3(look.x, 0, look.z);
                horiz = horiz.lengthSqr() > 1e-4 ? horiz.normalize() : new Vec3(0, 0, 1);
                state.setVoltShield(pos.add(horiz.scale(1.8)), horiz, state.voltShieldTicks());
            }
            Vec3 sp = state.voltShieldPos();
            for (Projectile bolt : level.getEntitiesOfClass(Projectile.class, new AABB(sp, sp).inflate(3.2), b -> b.getOwner() != player)) {
                bolt.discard();
            }
        }
        if (player.tickCount % 15 == 0) {
            for (LivingEntity coil : hostilesInBox(level, player, 22.0)) {
                if (coil.getPersistentData().getLong("aa_wf_tesla_coil_until") > now
                        && coil.getPersistentData().hasUUID("aa_wf_tesla_owner")
                        && player.getUUID().equals(coil.getPersistentData().getUUID("aa_wf_tesla_owner"))) {
                    for (LivingEntity peer : hostilesAround(level, player, coil.position(), 6.0)) {
                        if (peer == coil) continue;
                        VoxelEffects.emit(level, VoxelCue.Kind.TRACE, EffectProfile.ARC, centerOf(coil), centerOf(peer), 0.85f);
                        strike(player, level, peer, 6.0f);
                        ActiveStatusEngine.apply(player, peer, StatusType.ELECTRICITY, 1, 60);
                    }
                }
            }
        }

        // Nyx Chaos & Absorb
        if (state.chaosTicks() > 0 && state.chaosCenter() != null && player.tickCount % 15 == 0) {
            tickNyxChaosField(player, level, state.chaosCenter());
        }
        if (state.absorbTicks() == 1) {
            detonateNyxAbsorb(player, level, state);
        }

        // Kullervo: Recompense Staggered Self-Stabs on Missed Daggers + Traveling Collective Curse Wave + Storm of Ukko!
        if (state.pollNextRecompenseSelfStab()) {
            float nextHp = Math.max(1.0f, player.getHealth() - 2.0f);
            player.setHealth(nextHp);
            player.hurtTime = 7;
            player.hurtDuration = 7;
            Vec3 jolt = look.scale(-0.14);
            player.push(jolt.x, 0.06, jolt.z);
            player.hurtMarked = true;
            WarframeParticleFx.emitKullervoSelfStab(level, player, state.recompenseSelfStabs());
            level.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_HIT, SoundSource.PLAYERS, 0.95f, 0.72f);
            level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_HURT, SoundSource.PLAYERS, 0.70f, 0.95f);
        }
        if (state.curseWaveTicks() > 0 && state.curseWaveOrigin() != null && state.curseWaveDir() != null) {
            int elapsed = 16 - state.curseWaveTicks();
            Vec3 waveCenter = state.curseWaveOrigin().add(state.curseWaveDir().scale(elapsed * 1.25));
            WarframeParticleFx.transitionRing(level, waveCenter, 2.2, 10, 0xFF1E4D, 0x3D071D, 1.35f, 0.0);
            for (LivingEntity v : hostilesAround(level, player, waveCenter, 3.6)) {
                if (v.getPersistentData().getLong("aa_wf_curse_until") <= now) {
                    v.getPersistentData().putLong("aa_wf_curse_until", now + 280L);
                    v.addEffect(new MobEffectInstance(MobEffects.GLOWING, 280, 0, false, false));
                    WarframeParticleFx.emitCurseChainLink(level, pos.add(0, 1.0, 0), centerOf(v));
                }
            }
        }
        if (state.ukkoTicks() > 0 && state.ukkoCenter() != null && player.tickCount % 8 == 0) {
            for (LivingEntity v : hostilesAround(level, player, state.ukkoCenter(), 6.8)) {
                strike(player, level, v, 6.0f);
                ActiveStatusEngine.apply(player, v, StatusType.SLASH_BLEED, 2, 100);
                if (state.wrathfulCritTicks() > 0) {
                    state.setWrathfulCritTicks(Math.min(260, state.wrathfulCritTicks() + 6));
                }
            }
        }

        // Frost Snow Globe
        if (state.snowGlobeTicks() > 0 && state.snowGlobeCenter() != null) {
            Vec3 gc = state.snowGlobeCenter();
            for (Projectile bolt : level.getEntitiesOfClass(Projectile.class, new AABB(gc, gc).inflate(5.5), b -> b.getOwner() != player)) {
                if (bolt.position().distanceToSqr(gc) <= 27.0) bolt.discard();
            }
            if (player.tickCount % 15 == 0) {
                for (LivingEntity v : hostilesAround(level, player, gc, 5.2)) {
                    ActiveStatusEngine.apply(player, v, StatusType.COLD, 3, 80);
                }
            }
            if (state.snowGlobeTicks() == 1) {
                WarframeParticleFx.emitFrostBurst(level, gc, 5.5);
                for (LivingEntity v : hostilesAround(level, player, gc, 6.0)) {
                    strike(player, level, v, 16.0f);
                }
            }
        }

        // Follie Inkwell Mirage & Plein Air Balloon Slam!
        if (state.inkwellTicks() > 0 && state.inkwellCenter() != null) {
            Vec3 ic = state.inkwellCenter();
            if (player.tickCount % 12 == 0) {
                for (LivingEntity v : hostilesAround(level, player, ic, 6.5)) {
                    ActiveStatusEngine.apply(player, v, StatusType.BLIND, 1, 50);
                    if (v instanceof Mob m) m.setTarget(null);
                }
            }
            if (state.inkwellTicks() == 1) {
                WarframeParticleFx.emitFollieInkSplash(level, ic, 4.5);
                for (LivingEntity v : hostilesAround(level, player, ic, 6.0)) {
                    strike(player, level, v, 16.0f);
                }
            }
        }
        if (state.pleinAirSlamTicks() == 1) {
            for (LivingEntity v : hostilesInBox(level, player, 20.0)) {
                if (v.getPersistentData().getLong("aa_wf_plein_air_until") >= now) {
                    v.getPersistentData().remove("aa_wf_plein_air_until");
                    ActiveStatusEngine.remove(v, StatusType.SUSPEND);
                    v.setDeltaMovement(0, -1.8, 0);
                    v.hurtMarked = true;
                    strike(player, level, v, 20.0f);
                    ActiveStatusEngine.apply(player, v, StatusType.IMPACT, 4, 100);
                    WarframeParticleFx.emitFollieInkSplash(level, v.position(), 2.2);
                }
            }
            level.playSound(null, player.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.85f, 0.85f);
        }

        // Styanax Final Stand
        if (state.finalStandTicks() > 0 && state.finalStandTicks() % 5 == 0) {
            player.setDeltaMovement(player.getDeltaMovement().x * 0.4, 0.03, player.getDeltaMovement().z * 0.4);
            player.hurtMarked = true;
            player.fallDistance = 0f;
            Vec3 pt = raycastPoint(player, level, 24.0);
            VoxelEffects.emit(level, VoxelCue.Kind.TRACE, EffectProfile.SOLAR, player.getEyePosition(), pt, 1.15f);
            for (LivingEntity v : hostilesAround(level, player, pt, 3.8)) {
                strike(player, level, v, 10.5f);
                ActiveStatusEngine.apply(player, v, StatusType.SLASH_BLEED, 1, 80);
            }
        }

        // Gyre Arcsphere & Coil Horizon
        if (state.arcsphereTicks() > 0 && state.arcsphereCenter() != null && player.tickCount % 12 == 0) {
            for (LivingEntity v : hostilesAround(level, player, state.arcsphereCenter(), 5.0)) {
                strike(player, level, v, 5.5f);
                ActiveStatusEngine.apply(player, v, StatusType.ELECTRICITY, 2, 80);
            }
        }
        if (state.coilHorizonTicks() == 1 && state.coilHorizonCenter() != null) {
            for (LivingEntity v : hostilesAround(level, player, state.coilHorizonCenter(), 8.5)) {
                strike(player, level, v, 19.0f);
                ActiveStatusEngine.apply(player, v, StatusType.ELECTRICITY, 4, 120);
            }
        }

        // Caliban Razor Gyre & Lethal Progeny
        if (state.razorGyreTicks() > 0 && state.razorGyreDir() != null) {
            Vec3 d = state.razorGyreDir();
            player.setDeltaMovement(d.x * 1.15, Math.max(-0.05, player.getDeltaMovement().y), d.z * 1.15);
            player.hurtMarked = true;
            if (state.razorGyreTicks() % 5 == 0) {
                for (LivingEntity v : hostilesInBox(level, player, 4.0)) {
                    boolean lifted = ActiveStatusEngine.has(v, StatusType.SUSPEND, now) || v.getPersistentData().getLong(TAG_WRATH_UNTIL) >= now;
                    strike(player, level, v, lifted ? 16.0f : 8.0f);
                    player.heal(1.5f);
                    grantAbsorption(player, 1.0f);
                }
            }
        }
        if (state.progenyTicks() > 0 && state.progenyCenter() != null && player.tickCount % 20 == 0) {
            grantAbsorption(player, 2.5f);
            hostilesAround(level, player, state.progenyCenter(), 14.0).stream().findFirst().ifPresent(v -> {
                VoxelEffects.emit(level, VoxelCue.Kind.TRACE, EffectProfile.RESONANCE, state.progenyCenter().add(0, 1.2, 0), centerOf(v), 1.0f);
                strike(player, level, v, 9.5f);
            });
        }

        // Yareli Aquablades & Riptide
        if (state.aquabladesTicks() > 0 && player.tickCount % 8 == 0) {
            for (LivingEntity v : hostilesInBox(level, player, 3.6)) {
                strike(player, level, v, 6.0f);
                ActiveStatusEngine.apply(player, v, StatusType.SLASH_BLEED, 2, 100);
            }
        }
        if (state.riptideTicks() > 0 && state.riptideCenter() != null) {
            Vec3 rc = state.riptideCenter();
            List<LivingEntity> captives = hostilesAround(level, player, rc, 8.5);
            if (state.riptideTicks() % 5 == 0) {
                for (LivingEntity v : captives) {
                    Vec3 pull = rc.subtract(v.position()).scale(0.38);
                    v.push(pull.x, 0.12, pull.z);
                    v.hurtMarked = true;
                }
            }
            if (state.riptideTicks() == 1) {
                float dmg = 18.0f * (1.0f + captives.size() * 0.35f);
                for (LivingEntity v : captives) {
                    strike(player, level, v, dmg);
                    ActiveStatusEngine.apply(player, v, StatusType.COLD, 6, 120);
                }
            }
        }

        // Lavos Vial Rush & Pool
        if (state.vialRushTicks() > 0 && state.vialRushDir() != null) {
            Vec3 d = state.vialRushDir();
            player.setDeltaMovement(d.x * 1.55, Math.max(-0.08, player.getDeltaMovement().y), d.z * 1.55);
            player.hurtMarked = true;
            player.fallDistance = 0f;
            if (state.vialRushTicks() % 4 == 0) {
                state.setVialPool(pos, 120);
                for (LivingEntity v : hostilesInBox(level, player, 4.0)) {
                    strike(player, level, v, 11.0f);
                    ActiveStatusEngine.apply(player, v, StatusType.COLD, 4, 100);
                    ActiveStatusEngine.apply(player, v, StatusType.TOXIN, 2, 100);
                }
            }
        }
        if (state.vialPoolTicks() > 0 && state.vialPoolCenter() != null && player.tickCount % 14 == 0) {
            for (LivingEntity v : hostilesAround(level, player, state.vialPoolCenter(), 5.5)) {
                ActiveStatusEngine.apply(player, v, StatusType.COLD, 2, 80);
                ActiveStatusEngine.apply(player, v, StatusType.TOXIN, 2, 80);
            }
        }

        // Wukong: Autonomous Roaming Weapon-Inverting Celestial Twin + Distance-Healing Cloud Walker + Defy!
        if (state.celestialTwinTicks() > 0) {
            var held = player.getMainHandItem().getItem();
            boolean playerUsingGun = held instanceof DestinyGunItem || held instanceof TennoGunItem;
            List<LivingEntity> foes = hostilesInBox(level, player, 16.0);
            LivingEntity target = null;
            if (state.twinMarkUuid() != null) {
                for (LivingEntity f : foes) {
                    if (f.getUUID().equals(state.twinMarkUuid())) { target = f; break; }
                }
            }
            if (target == null && !foes.isEmpty()) target = foes.getFirst();
            boolean isMarked = target != null && target.getUUID().equals(state.twinMarkUuid());

            Vec3 curTwin = state.twinPos() != null ? state.twinPos() : pos.add(1.2, 0, 1.2);
            if (target != null && playerUsingGun) {
                // Player holds gun -> Twin rushes into melee Iron Staff range!
                Vec3 goal = target.position();
                curTwin = curTwin.lerp(goal, 0.35);
                state.setTwinPos(curTwin);
                if (player.tickCount % 12 == 0 && curTwin.distanceToSqr(goal) <= 9.0) {
                    WarframeParticleFx.transitionRing(level, curTwin, 1.5, 10, 0xFFB703, 0xFFFDF0, 1.2f, 0.8);
                    strike(player, level, target, isMarked ? 18.0f : 9.0f);
                    ActiveStatusEngine.apply(player, target, StatusType.IMPACT, 2, 80);
                    ActiveStatusEngine.apply(player, target, StatusType.SLASH_BLEED, 2, 100);
                }
            } else {
                // Player holds blade/bare hand -> Twin hovers beside Wukong and fires ranged volleys!
                double ang = player.tickCount * 0.08;
                Vec3 orbit = pos.add(Math.cos(ang) * 1.8, 0.25, Math.sin(ang) * 1.8);
                curTwin = curTwin.lerp(orbit, 0.35);
                state.setTwinPos(curTwin);
                if (target != null && player.tickCount % 14 == 0) {
                    VoxelEffects.emit(level, VoxelCue.Kind.TRACE, EffectProfile.SOLAR, curTwin.add(0, 1.3, 0), centerOf(target), 0.95f);
                    strike(player, level, target, isMarked ? 16.0f : 8.0f);
                    ActiveStatusEngine.apply(player, target, StatusType.PUNCTURE, 2, 80);
                }
            }
        }
        if (state.cloudWalkerTicks() > 0) {
            Vec3 lastCw = state.cloudWalkerLastPos();
            if (lastCw != null) {
                double moved = pos.distanceTo(lastCw);
                if (moved > 0.05) player.heal((float) Math.min(2.5, moved * 0.55));
            }
            state.setCloudWalkerLastPos(pos);
            if (player.tickCount % 5 == 0) {
                for (LivingEntity v : hostilesInBox(level, player, 3.8)) {
                    ActiveStatusEngine.apply(player, v, StatusType.BLIND, 1, 60);
                }
            }
        }
        if (state.defyTicks() == 1) {
            detonateWukongDefy(player, level, state);
        }

        // Gauss: Mach Rush Wall/Crowd Crash + Persistent Thermal Sunder Ring + Redline Overdrive Counter!
        if (state.machRushTicks() > 0 && state.machRushDir() != null) {
            Vec3 d = state.machRushDir();
            player.setDeltaMovement(d.x * 1.75, Math.max(-0.04, player.getDeltaMovement().y), d.z * 1.75);
            player.hurtMarked = true;
            player.fallDistance = 0f;
            List<LivingEntity> hitFoes = hostilesInBox(level, player, 2.8);
            boolean hitWall = player.horizontalCollision;
            if (hitWall || !hitFoes.isEmpty() || state.machRushTicks() == 1) {
                if (hitWall || !hitFoes.isEmpty()) {
                    state.setMachRush(null, 0);
                    boolean inSunder = state.sunderTicks() > 0 && state.sunderCenter() != null
                            && pos.distanceToSqr(state.sunderCenter()) <= 144.0;
                    boolean heatWave = inSunder && state.sunderMode() == 2;
                    boolean coldWave = inSunder && state.sunderMode() == 1;
                    WarframeParticleFx.emitGaussMachBoom(level, pos, heatWave, coldWave);
                    for (LivingEntity v : hostilesInBox(level, player, 8.5)) {
                        strike(player, level, v, 17.5f);
                        ActiveStatusEngine.apply(player, v, StatusType.IMPACT, 4, 100);
                        if (heatWave) ActiveStatusEngine.apply(player, v, StatusType.HEAT, 4, 140);
                        if (coldWave) ActiveStatusEngine.apply(player, v, StatusType.COLD, 5, 140);
                        Vec3 push = v.position().subtract(pos).normalize().scale(0.9);
                        v.push(push.x, 0.35, push.z);
                        v.hurtMarked = true;
                    }
                    level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.85f, 1.3f);
                }
            }
        }
        if (state.sunderTicks() > 0 && state.sunderCenter() != null && player.tickCount % 16 == 0) {
            for (LivingEntity v : hostilesAround(level, player, state.sunderCenter(), 8.5)) {
                if (state.sunderMode() == 2) {
                    ActiveStatusEngine.apply(player, v, StatusType.HEAT, 2, 100);
                    strike(player, level, v, 4.5f);
                } else if (state.sunderMode() == 1) {
                    ActiveStatusEngine.apply(player, v, StatusType.COLD, 2, 100);
                    strike(player, level, v, 4.0f);
                }
            }
        }
        if (state.redlineTicks() > 0) {
            if (state.gaussBattery() >= 40f) state.addRedlineCounter(0.65f);
            int fireCadence = state.redlineCounter() >= 80f ? 8 : 14;
            if (player.tickCount % fireCadence == 0) {
                hostilesInBox(level, player, 12.0).stream().findFirst().ifPresent(v -> {
                    VoxelEffects.emit(level, VoxelCue.Kind.TRACE, EffectProfile.ARC, pos.add(0, 1.1, 0), centerOf(v), 0.9f);
                    strike(player, level, v, 7.5f + state.redlineCounter() * 0.06f);
                    ActiveStatusEngine.apply(player, v, StatusType.ELECTRICITY, 1, 80);
                    ActiveStatusEngine.apply(player, v, StatusType.PUNCTURE, 1, 80);
                });
            }
        }

        // Revenant: Thrall Death Energy Pillars + Adaptive 5-Beam Danse Macabre!
        if (!state.thrallPillars().isEmpty() && player.tickCount % 14 == 0) {
            for (WarframeAbilityState.TimedPoint pillar : state.thrallPillars()) {
                WarframeParticleFx.emitEidolonPulse(level, pillar.pos, 2.4);
                for (LivingEntity foe : hostilesAround(level, player, pillar.pos, 5.5)) {
                    strike(player, level, foe, 6.5f);
                    ActiveStatusEngine.apply(player, foe, StatusType.MAGNETIC, 2, 100);
                }
            }
        }
        if (state.danseMacabreTicks() > 0 && player.tickCount % 5 == 0) {
            for (LivingEntity v : hostilesInBox(level, player, 11.5)) {
                VoxelEffects.emit(level, VoxelCue.Kind.TRACE, EffectProfile.RESONANCE, pos.add(0, 1.1, 0), centerOf(v), 1.0f);
                strike(player, level, v, 9.0f);
                // Adaptive Sentient damage proc matching target defenses!
                if (v.getPersistentData().getFloat("CorpusShield") > 0f || v.getAbsorptionAmount() > 0f) {
                    ActiveStatusEngine.apply(player, v, StatusType.MAGNETIC, 3, 120);
                } else if (v.getArmorValue() > 2) {
                    ActiveStatusEngine.apply(player, v, StatusType.CORROSIVE, 3, 140);
                } else {
                    ActiveStatusEngine.apply(player, v, StatusType.GAS, 3, 120);
                    ActiveStatusEngine.apply(player, v, StatusType.HEAT, 2, 100);
                }
            }
        }

        // Wisp: Persistent Reservoir Pod + Flying Decoy Wil-O-Wisp + Ramping Sol Gate!
        if (state.reservoirTicks() > 0 && state.reservoirPos() != null && player.tickCount % 20 == 0) {
            applyWispMotesInArea(player, level, state.reservoirPos(), 5.8);
        }
        if (state.wilOWispTicks() > 0 && state.wilOWispPos() != null && state.wilOWispVel() != null) {
            Vec3 nextDecoy = state.wilOWispPos().add(state.wilOWispVel());
            if (!level.getBlockState(BlockPos.containing(nextDecoy)).isSolid()) {
                state.setWilOWisp(nextDecoy, state.wilOWispVel(), state.wilOWispTicks());
            }
            if (player.tickCount % 8 == 0) {
                for (Mob m : level.getEntitiesOfClass(Mob.class, new AABB(nextDecoy, nextDecoy).inflate(7.0), mb -> isValidHostile(player, mb))) {
                    m.getNavigation().moveTo(nextDecoy.x, nextDecoy.y, nextDecoy.z, 1.15);
                }
            }
        }
        if (state.solGateTicks() > 0 && player.tickCount % 4 == 0) {
            int ramp = state.nextSolGateRamp();
            float dmg = 8.5f * (1.0f + ramp * 0.20f);
            boolean hasMotes = ActiveStatusEngine.has(player, StatusType.SHOCK_MOTE, now)
                    || ActiveStatusEngine.has(player, StatusType.VITALITY_MOTE, now);
            Vec3 end = raycastPoint(player, level, 22.0);
            VoxelEffects.emit(level, VoxelCue.Kind.TRACE, EffectProfile.SOLAR, player.getEyePosition(), end, 1.80f);
            for (LivingEntity v : level.getEntitiesOfClass(LivingEntity.class, new AABB(player.getEyePosition(), end).inflate(1.7), e -> isValidHostile(player, e))) {
                strike(player, level, v, dmg);
                ActiveStatusEngine.apply(player, v, StatusType.HEAT, 3, 120);
                ActiveStatusEngine.apply(player, v, StatusType.RADIATION, 2, 120);
                if (hasMotes) ActiveStatusEngine.apply(player, v, StatusType.CORROSIVE, 3, 140);
            }
        }

        // Nova: Peeling Null Stars + Aim-Steered Antimatter Drop + Persistent Wormhole Portals + Expanding Molecular Prime!
        if (state.nullStarCharges() > 0 && player.tickCount % 12 == 0) {
            hostilesInBox(level, player, 11.0).stream().findFirst().ifPresent(foe -> {
                state.setNullStarCharges(state.nullStarCharges() - 1);
                WarframeParticleFx.transitionRay(level, pos.add(0, 1.2, 0), centerOf(foe), 5, 0x9D4EDD, 0x72EFDD, 1.2f);
                strike(player, level, foe, 8.0f);
                ActiveStatusEngine.apply(player, foe, StatusType.BLAST, 3, 100);
            });
        }
        if (state.antimatterTicks() > 0 && state.antimatterPos() != null) {
            Vec3 orb = state.antimatterPos();
            Vec3 aimPoint = player.getEyePosition().add(look.scale(14.0));
            Vec3 steer = aimPoint.subtract(orb);
            if (steer.lengthSqr() > 0.04) steer = steer.normalize().scale(0.32);
            Vec3 nextOrb = orb.add(steer);
            state.updateAntimatterPos(nextOrb);
            boolean hitTerrain = level.getBlockState(BlockPos.containing(nextOrb)).isSolid();
            boolean hitEnemy = !hostilesAround(level, player, nextOrb, 1.25).isEmpty();
            if (hitTerrain || hitEnemy || state.antimatterTicks() == 1) {
                detonateAntimatterDrop(player, level, state);
            }
        }
        if (state.wormholeTicks() > 0 && state.wormholeEntry() != null && state.wormholeExit() != null) {
            Vec3 ent = state.wormholeEntry();
            Vec3 ext = state.wormholeExit();
            for (ServerPlayer ally : level.getEntitiesOfClass(ServerPlayer.class, new AABB(ent, ent).inflate(1.35))) {
                if (ally.isAlive() && !ally.isSpectator() && state.consumeWormholeUse()) {
                    ally.teleportTo(ext.x, ext.y, ext.z);
                    ally.fallDistance = 0f;
                    ally.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 80, 2, false, false));
                    level.playSound(null, ally.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.9f, 1.4f);
                    break;
                }
            }
        }
        if (state.molPrimeTicks() > 0 && state.molPrimeOrigin() != null) {
            float prevR = state.molPrimeRadius();
            float nextR = Math.min(state.molPrimeMaxRadius(), prevR + 1.15f);
            state.setMolPrimeRadius(nextR);
            Vec3 org = state.molPrimeOrigin();
            if (player.tickCount % 2 == 0) {
                WarframeParticleFx.emitNovaAntimatterWave(level, org, nextR, state.isMolPrimeSpeedMode());
            }
            for (LivingEntity v : hostilesAround(level, player, org, nextR + 1.2)) {
                double d = v.position().distanceTo(org);
                if (d <= nextR + 1.0 && !ActiveStatusEngine.has(v, StatusType.MOLECULAR_PRIMED, now)) {
                    ActiveStatusEngine.apply(player, v, StatusType.MOLECULAR_PRIMED, 1, 260);
                    v.getPersistentData().putLong("aa_mol_prime_until", now + 260L);
                    if (state.isMolPrimeSpeedMode()) {
                        v.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 220, 1, false, false));
                    } else {
                        v.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 260, 2, false, true));
                    }
                }
            }
        }

        // Saryn: Escalating Spore Virulence Meter + Standing Taunting Molt + Miasma!
        if (player.tickCount % 20 == 0) {
            int activeHosts = 0;
            float tickDmg = state.sporeDamagePerTick();
            for (LivingEntity v : hostilesInBox(level, player, 28.0)) {
                if (v.getPersistentData().getLong("aa_wf_spores_until") > now) {
                    activeHosts++;
                    strike(player, level, v, tickDmg);
                    ActiveStatusEngine.apply(player, v, StatusType.CORROSIVE, 2, 120);
                }
            }
            state.adjustSporeDamage(activeHosts > 0 ? (0.45f + activeHosts * 0.15f) : -0.55f);
        }
        if (state.moltTicks() > 0 && state.moltCenter() != null) {
            Vec3 mc = state.moltCenter();
            if (player.tickCount % 10 == 0) {
                for (Mob m : level.getEntitiesOfClass(Mob.class, new AABB(mc, mc).inflate(9.0), mb -> isValidHostile(player, mb))) {
                    m.getNavigation().moveTo(mc.x, mc.y, mc.z, 1.15);
                    if (m.position().distanceToSqr(mc) <= 6.25) {
                        state.addMoltAbsorbed(4.5f);
                    }
                }
            }
            if (state.moltTicks() == 1) {
                detonateSarynMolt(player, level, state);
            }
        }
        if (state.miasmaTicks() > 0 && player.tickCount % 16 == 0) {
            for (LivingEntity v : hostilesInBox(level, player, 15.0)) {
                boolean spored = v.getPersistentData().getLong("aa_wf_spores_until") > now;
                ActiveStatusEngine.apply(player, v, StatusType.VIRAL, 2, 120);
                strike(player, level, v, spored ? 14.0f : 4.5f);
            }
        }

        // Dante: Autonomous Swooping Paragrimm Owls (Pageflight)!
        if (state.pageflightTicks() > 0 && player.tickCount % 12 == 0) {
            List<LivingEntity> foes = hostilesInBox(level, player, 15.0);
            for (int owl = 0; owl < Math.min(3, foes.size()); owl++) {
                LivingEntity prey = foes.get(owl);
                prey.getPersistentData().putLong("aa_wf_paragrimm_until", now + 120L);
                WarframeParticleFx.transitionRay(level, pos.add(0, 1.6, 0), centerOf(prey), 5, 0x72EFDD, 0xFFE699, 1.2f);
                strike(player, level, prey, 6.5f);
                ActiveStatusEngine.apply(player, prey, StatusType.SLASH_BLEED, 2, 120);
                ActiveStatusEngine.apply(player, prey, StatusType.WEAKEN, 2, 120);
                if (prey instanceof Mob m && m.getTarget() == player) {
                    m.setTarget(null);
                }
            }
        }

        // Protea: Lingering Shrapnel Vortexes + Shield Satellites + Piercing Blaze Artillery + Dispensary + Temporal Anchor!
        if (!state.shrapnelVortexes().isEmpty() && player.tickCount % 10 == 0) {
            for (WarframeAbilityState.TimedPoint sv : state.shrapnelVortexes()) {
                for (LivingEntity v : hostilesAround(level, player, sv.pos, 4.2)) {
                    strike(player, level, v, 5.0f);
                    ActiveStatusEngine.apply(player, v, StatusType.SLASH_BLEED, 2, 100);
                    ActiveStatusEngine.apply(player, v, StatusType.IMPACT, 1, 60);
                }
            }
        }
        if (state.shieldSatelliteTicks() > 0 && player.tickCount % 25 == 0) {
            grantAbsorption(player, 2.5f);
        }
        if (state.blazeArtilleryTicks() > 0 && state.blazeArtilleryCenter() != null && player.tickCount % 8 == 0) {
            Vec3 bc = state.blazeArtilleryCenter();
            hostilesAround(level, player, bc, 16.0).stream().findFirst().ifPresent(primary -> {
                Vec3 lineDir = centerOf(primary).subtract(bc).normalize();
                Vec3 lineEnd = bc.add(lineDir.scale(15.0));
                List<LivingEntity> pierced = level.getEntitiesOfClass(LivingEntity.class,
                        new AABB(bc, lineEnd).inflate(1.4), e -> isValidHostile(player, e));
                int combo = state.addBlazeArtilleryHits(Math.max(1, pierced.size()));
                VoxelEffects.emit(level, VoxelCue.Kind.TRACE, EffectProfile.SOLAR, bc, centerOf(primary), 1.15f);
                float salvoDmg = 6.0f * (1.0f + combo * 0.25f);
                for (LivingEntity hit : pierced) {
                    strike(player, level, hit, salvoDmg);
                    ActiveStatusEngine.apply(player, hit, StatusType.HEAT, 2, 100);
                }
            });
        }
        if (state.dispensaryTicks() > 0 && state.dispensaryCenter() != null && player.tickCount % 50 == 0) {
            Vec3 dc = state.dispensaryCenter();
            player.heal(5.0f);
            int cycle = (player.tickCount / 50) % 3;
            Item drop = cycle == 0 ? ProgressionItems.item(ProgressionItems.PRIMARY_AMMO)
                    : (cycle == 1 ? (Item) ModRegistries.SPECIAL_AMMO.get() : ProgressionItems.item(ProgressionItems.ENERGY_ORB));
            level.addFreshEntity(new ItemEntity(level, dc.x, dc.y + 0.4, dc.z, new ItemStack(drop, 1)));
        }
        if (state.temporalAnchorTicks() == 1) {
            detonateTemporalAnchor(player, level, state);
        }

        // Mirage: Proximity Sleight Jewels + Dynamic Light Eclipse + Light-Scaled Prism!
        if (!state.sleightJewels().isEmpty() && player.tickCount % 6 == 0) {
            Iterator<WarframeAbilityState.TimedPoint> jit = state.sleightJewels().iterator();
            while (jit.hasNext()) {
                WarframeAbilityState.TimedPoint jw = jit.next();
                List<LivingEntity> stepped = hostilesAround(level, player, jw.pos, 3.2);
                if (!stepped.isEmpty()) {
                    WarframeParticleFx.emitCitrinePrismatic(level, jw.pos, 3.5);
                    for (LivingEntity v : hostilesAround(level, player, jw.pos, 5.0)) {
                        strike(player, level, v, 15.0f);
                        ActiveStatusEngine.apply(player, v, StatusType.BLIND, 1, 120);
                        ActiveStatusEngine.apply(player, v, StatusType.RADIATION, 3, 140);
                        ActiveStatusEngine.apply(player, v, StatusType.ELECTRICITY, 2, 100);
                    }
                    level.playSound(null, BlockPos.containing(jw.pos), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.0f, 1.4f);
                    jit.remove();
                }
            }
        }
        if (state.eclipseTicks() > 0 && state.eclipseLockedMode() == 0 && player.tickCount % 20 == 0) {
            refreshMirageEclipseByLight(player, level);
        }
        if (state.prismTicks() > 0 && state.prismCenter() != null) {
            Vec3 pc = state.prismCenter().add(look.scale(0.18));
            state.setPrism(pc, state.prismTicks());
            if (player.tickCount % 6 == 0) {
                int light = Math.max(level.getBrightness(LightLayer.BLOCK, BlockPos.containing(pc)),
                        level.getBrightness(LightLayer.SKY, BlockPos.containing(pc)) - level.getSkyDarken());
                float lightScale = 0.85f + (Math.clamp(light, 0, 15) / 15.0f) * 0.65f;
                for (LivingEntity v : hostilesAround(level, player, pc, 11.0)) {
                    VoxelEffects.emit(level, VoxelCue.Kind.TRACE, EffectProfile.RESONANCE, pc, centerOf(v), 0.9f);
                    strike(player, level, v, 6.5f * lightScale);
                    ActiveStatusEngine.apply(player, v, StatusType.RADIATION, 2, 100);
                    ActiveStatusEngine.apply(player, v, StatusType.HEAT, 1, 80);
                }
            }
            if (state.prismTicks() == 1) {
                WarframeParticleFx.emitCitrinePrismatic(level, pc, 5.0);
                for (LivingEntity v : hostilesAround(level, player, pc, 15.0)) {
                    ActiveStatusEngine.apply(player, v, StatusType.BLIND, 1, 140);
                }
            }
        }
    }

    private static void applyLavosMixedStatus(ServerPlayer player, LivingEntity target, int currentElem, int priorElem) {
        if (priorElem < 0 || priorElem == currentElem) return;
        int lo = Math.min(currentElem, priorElem);
        int hi = Math.max(currentElem, priorElem);
        // 0=Toxin, 1=Cold, 2=Electricity, 3=Heat
        StatusType mixed;
        if (lo == 0 && hi == 1) mixed = StatusType.VIRAL;            // Toxin + Cold
        else if (lo == 0 && hi == 2) mixed = StatusType.CORROSIVE;   // Toxin + Electricity
        else if (lo == 0 && hi == 3) mixed = StatusType.GAS;         // Toxin + Heat
        else if (lo == 1 && hi == 2) mixed = StatusType.MAGNETIC;    // Cold + Electricity
        else if (lo == 1 && hi == 3) mixed = StatusType.BLAST;       // Cold + Heat
        else mixed = StatusType.RADIATION;                           // Electricity + Heat
        ActiveStatusEngine.apply(player, target, mixed, 4, 160);
    }

    private static void applyWispMotesInArea(ServerPlayer owner, ServerLevel level, Vec3 center, double radius) {
        for (ServerPlayer ally : level.getEntitiesOfClass(ServerPlayer.class, new AABB(center, center).inflate(radius))) {
            if (ally.isAlive() && !ally.isSpectator()) {
                ActiveStatusEngine.apply(owner, ally, StatusType.VITALITY_MOTE, 1, 400);
                ActiveStatusEngine.apply(owner, ally, StatusType.HASTE_MOTE, 1, 400);
                ActiveStatusEngine.apply(owner, ally, StatusType.SHOCK_MOTE, 1, 400);
            }
        }
    }

    private static void refreshMirageEclipseByLight(ServerPlayer player, ServerLevel level) {
        BlockPos bp = player.blockPosition();
        int light = Math.max(level.getBrightness(LightLayer.BLOCK, bp),
                level.getBrightness(LightLayer.SKY, bp) - level.getSkyDarken());
        if (light >= 10) {
            ActiveStatusEngine.remove(player, StatusType.ECLIPSE_LUNAR);
            ActiveStatusEngine.apply(player, player, StatusType.ECLIPSE_SOLAR, 1, 60);
        } else {
            ActiveStatusEngine.remove(player, StatusType.ECLIPSE_SOLAR);
            ActiveStatusEngine.apply(player, player, StatusType.ECLIPSE_LUNAR, 1, 60);
        }
    }

    private static void detonateAntimatterDrop(ServerPlayer player, ServerLevel level, WarframeAbilityState state) {
        Vec3 pt = state.antimatterPos();
        if (pt == null) {
            state.clearAntimatterDrop();
            return;
        }
        float absorbed = state.antimatterAbsorbed();
        state.clearAntimatterDrop();
        float blastDmg = Math.min(85.0f, 26.0f + absorbed);
        WarframeParticleFx.emitNovaAntimatterWave(level, pt, 5.8, false);
        VoxelEffects.explosion(level, EffectProfile.VOID, pt, 5.8f);
        for (LivingEntity v : hostilesAround(level, player, pt, 8.5)) {
            strike(player, level, v, blastDmg);
            ActiveStatusEngine.apply(player, v, StatusType.RADIATION, 5, 160);
            ActiveStatusEngine.apply(player, v, StatusType.BLAST, 8, 120);
        }
        level.playSound(null, BlockPos.containing(pt), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.1f, 0.95f);
    }

    private static void detonateSarynMolt(ServerPlayer player, ServerLevel level, WarframeAbilityState state) {
        Vec3 mc = state.moltCenter();
        float stored = state.clearMolt();
        if (mc == null) return;
        float dmg = Math.min(52.0f, 16.0f + stored * 1.5f);
        WarframeParticleFx.emitSarynContagion(level, mc, 4.8, false);
        for (LivingEntity v : hostilesAround(level, player, mc, 8.0)) {
            strike(player, level, v, dmg);
            ActiveStatusEngine.apply(player, v, StatusType.TOXIN, 5, 160);
        }
        level.playSound(null, BlockPos.containing(mc), SoundEvents.SLIME_ATTACK, SoundSource.PLAYERS, 1.0f, 0.8f);
    }

    public static void infectSecondaryThrall(ServerPlayer owner, ServerLevel level, LivingEntity victim) {
        long now = level.getGameTime();
        if (victim.getPersistentData().getLong("aa_wf_thrall_until") > now || !isValidHostile(owner, victim)) return;
        int activeCount = 0;
        for (LivingEntity e : hostilesInBox(level, owner, 24.0)) {
            if (e.getPersistentData().getLong("aa_wf_thrall_until") > now) activeCount++;
        }
        if (activeCount >= 7) return;
        victim.getPersistentData().putLong("aa_wf_thrall_until", now + 220L);
        victim.getPersistentData().putUUID("aa_wf_thrall_owner", owner.getUUID());
        victim.addEffect(new MobEffectInstance(MobEffects.GLOWING, 220, 0, false, false));
        if (victim instanceof Mob mob) {
            retargetMobToNearestPeer(level, owner, mob, 16.0);
        }
    }

    private static void castExcaliburSlashDash(ServerPlayer player, ServerLevel level, WarframeAbilityState state) {
        state.setSlashDashInvulnTicks(24);
        Vec3 cursor = player.position();
        Vec3 look = player.getLookAngle().normalize();
        Set<UUID> struck = new HashSet<>();
        for (int i = 0; i < 5; i++) {
            final Vec3 origin = cursor;
            LivingEntity next = hostilesAround(level, player, origin, 9.0).stream()
                    .filter(e -> !struck.contains(e.getUUID()))
                    .min(Comparator.comparingDouble(e -> e.distanceToSqr(origin)))
                    .orElse(null);
            if (next == null) break;
            struck.add(next.getUUID());
            VoxelEffects.emit(level, VoxelCue.Kind.TRACE, EffectProfile.ETHER, origin.add(0, 1.0, 0), centerOf(next), 1.3f);
            strike(player, level, next, 16.5f);
            ActiveStatusEngine.apply(player, next, StatusType.SLASH_BLEED, 4, 140);
            applyBleed(player, next, 100, 3.5f);
            cursor = next.position();
        }
        Vec3 end = struck.isEmpty() ? raycastPoint(player, level, 9.0).subtract(look.scale(0.6)) : cursor;
        player.teleportTo(end.x, end.y, end.z);
        player.fallDistance = 0f;
        level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0f, 1.25f);
    }

    private static void detonateNyxAbsorb(ServerPlayer player, ServerLevel level, WarframeAbilityState state) {
        float stored = state.consumeAbsorbedDamage();
        state.startAbsorb(0);
        float wave = Math.min(60.0f, 20.0f + stored * 1.8f);
        VoxelEffects.explosion(level, EffectProfile.VOID, player.position().add(0, 1.0, 0), 4.8f);
        for (LivingEntity v : hostilesInBox(level, player, 12.0)) {
            strike(player, level, v, wave);
            ActiveStatusEngine.apply(player, v, StatusType.MAGNETIC, 4, 120);
        }
        ActiveStatusEngine.apply(player, player, StatusType.ROAR_BUFF, 1, 160);
    }

    private static void detonateWukongDefy(ServerPlayer player, ServerLevel level, WarframeAbilityState state) {
        float stored = state.consumeDefyAbsorbed();
        state.startDefy(0);
        float sweep = Math.min(62.0f, 20.0f + stored * 2.5f);
        WarframeParticleFx.transitionRing(level, player.position(), 4.5, 22, 0xFFB703, 0xFFFDF0, 1.6f, 0.7);
        for (LivingEntity v : hostilesInBox(level, player, 10.0)) {
            strike(player, level, v, sweep);
            ActiveStatusEngine.apply(player, v, StatusType.IMPACT, 3, 100);
        }
        ActiveStatusEngine.apply(player, player, StatusType.IRON_SKIN, 20, 280);
        ActiveStatusEngine.addOverguard(player, 18.0f + Math.min(30.0f, stored), 70.0f);
    }

    private static void detonateTemporalAnchor(ServerPlayer player, ServerLevel level, WarframeAbilityState state) {
        Vec3 anchor = state.temporalAnchorPos();
        float accum = state.temporalAccumDamage();
        float savedHp = state.temporalAnchorHp();
        float savedEnergy = state.temporalAnchorEnergy();
        state.clearTemporalAnchor();
        float implosion = Math.min(72.0f, 22.0f + accum * 0.35f);
        VoxelEffects.explosion(level, EffectProfile.VOID, player.position().add(0, 1.0, 0), 5.2f);
        for (LivingEntity v : hostilesInBox(level, player, 11.5)) {
            strike(player, level, v, implosion);
            ActiveStatusEngine.apply(player, v, StatusType.BLAST, 6, 100);
            ActiveStatusEngine.apply(player, v, StatusType.CORROSIVE, 4, 140);
        }
        if (anchor != null) {
            player.teleportTo(anchor.x, anchor.y, anchor.z);
            player.fallDistance = 0f;
            if (savedHp > player.getHealth()) player.setHealth(Math.min(player.getMaxHealth(), savedHp));
            if (savedEnergy > state.energy()) state.addEnergy(savedEnergy - state.energy());
        }
    }

    private static void infectSarynSpores(ServerPlayer player, ServerLevel level, LivingEntity target) {
        target.getPersistentData().putLong("aa_wf_spores_until", level.getGameTime() + 300L);
        ActiveStatusEngine.apply(player, target, StatusType.CORROSIVE, 4, 240);
        WarframeParticleFx.emitSarynContagion(level, target.position(), 1.6, false);
    }

    public static void spreadSarynSpores(ServerPlayer player, ServerLevel level, LivingEntity host) {
        host.getPersistentData().remove("aa_wf_spores_until");
        int count = 0;
        for (LivingEntity near : hostilesAround(level, player, host.position(), 14.0)) {
            if (near == host) continue;
            infectSarynSpores(player, level, near);
            VoxelEffects.emit(level, VoxelCue.Kind.TRACE, EffectProfile.VIRAL, centerOf(host), centerOf(near), 0.85f);
            if (++count >= 5) break;
        }
    }

    public static void firePrismaticGemBeam(ServerPlayer owner, ServerLevel level, WarframeAbilityState state, LivingEntity target) {
        Vec3 gem = state.prismaticGemCenter();
        if (gem == null || target.position().distanceToSqr(gem) > 256.0) return;
        int elem = state.nextPrismaticElement();
        EffectProfile prof = switch (elem) {
            case 0 -> EffectProfile.SOLAR;
            case 1 -> EffectProfile.STASIS;
            case 2 -> EffectProfile.VIRAL;
            default -> EffectProfile.ARC;
        };
        StatusType st = switch (elem) {
            case 0 -> StatusType.HEAT;
            case 1 -> StatusType.COLD;
            case 2 -> StatusType.TOXIN;
            default -> StatusType.ELECTRICITY;
        };
        VoxelEffects.emit(level, VoxelCue.Kind.TRACE, prof, gem, centerOf(target), 0.95f);
        ActiveStatusEngine.apply(owner, target, st, 2, 120);
        target.hurt(level.damageSources().magic(), 5.5f);
    }

    public static void applyWarcryBuffs(ServerPlayer player, int ticks) {
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, ticks, 1, false, true));
        player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, ticks, 3, false, true));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, ticks, 1, false, true));
        grantAbsorption(player, 4.0f);
        ActiveStatusEngine.apply(player, player, StatusType.WARCRY_BUFF, 1, ticks);
    }

    private static void tickNyxChaosField(ServerPlayer owner, ServerLevel level, Vec3 center) {
        long now = level.getGameTime();
        List<LivingEntity> foes = hostilesAround(level, owner, center, 18.0);
        for (LivingEntity v : foes) {
            v.getPersistentData().putLong(TAG_CHAOS_UNTIL, now + 80L);
            ActiveStatusEngine.apply(owner, v, StatusType.RADIATION, 2, 80);
            if (v instanceof Mob mob) {
                retargetMobToNearestPeer(level, owner, mob, 18.0);
            }
        }
    }

    private static void retargetMobToNearestPeer(ServerLevel level, ServerPlayer owner, Mob mob, double radius) {
        LivingEntity peer = hostilesAround(level, owner, mob.position(), radius).stream()
                .filter(e -> e != mob)
                .min(Comparator.comparingDouble(e -> e.distanceToSqr(mob)))
                .orElse(null);
        if (peer != null) mob.setTarget(peer);
    }

    private static LivingEntity aimedHostile(ServerPlayer player, ServerLevel level, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        return hostilesInBox(level, player, range).stream()
                .filter(e -> centerOf(e).subtract(eye).normalize().dot(look) > 0.72)
                .min(Comparator.comparingDouble(e -> e.distanceToSqr(player)))
                .orElse(null);
    }

    // ==================== SHARED HELPERS ====================

    public static void applyBleed(ServerPlayer owner, LivingEntity target, int durationTicks, float tickDamage) {
        CompoundTag data = target.getPersistentData();
        data.putLong(TAG_BLEED_UNTIL, owner.serverLevel().getGameTime() + durationTicks);
        data.putFloat(TAG_BLEED_DMG, tickDamage);
        data.putUUID(TAG_BLEED_OWNER, owner.getUUID());
        ActiveStatusEngine.apply(owner, target, StatusType.SLASH_BLEED, 2, durationTicks);
    }

    public static void grantAbsorption(ServerPlayer player, float amount) {
        float next = Math.min(16.0f, player.getAbsorptionAmount() + amount);
        player.setAbsorptionAmount(next);
    }

    public static void chainArcLightning(ServerPlayer owner, ServerLevel level, LivingEntity primary, float damage, int extraTargets) {
        Set<UUID> hit = new HashSet<>();
        hit.add(primary.getUUID());
        Vec3 from = centerOf(primary);
        for (int i = 0; i < extraTargets; i++) {
            Vec3 origin = from;
            LivingEntity next = hostilesAround(level, owner, origin, 7.0).stream()
                    .filter(e -> !hit.contains(e.getUUID()))
                    .min(Comparator.comparingDouble(e -> e.distanceToSqr(origin)))
                    .orElse(null);
            if (next == null) break;
            hit.add(next.getUUID());
            VoxelEffects.emit(level, VoxelCue.Kind.TRACE, EffectProfile.ARC, origin, centerOf(next), 0.9f);
            next.hurt(level.damageSources().magic(), damage);
            ActiveStatusEngine.apply(owner, next, StatusType.ELECTRICITY, 2, 80);
            from = centerOf(next);
        }
    }

    private static int countActiveStatuses(LivingEntity target, long now) {
        int count = ActiveStatusEngine.countHostileStatuses(target, now);
        if (target.isOnFire()) count++;
        if (target.getTicksFrozen() > 0) count++;
        if (target.hasEffect(MobEffects.POISON)) count++;
        if (target.hasEffect(MobEffects.WITHER)) count++;
        return count;
    }

    private static Vec3 raycastPoint(ServerPlayer player, ServerLevel level, double maxDist) {
        return raycastPoint(player, level, player.getEyePosition(), player.getLookAngle().normalize(), maxDist);
    }

    private static Vec3 raycastPoint(ServerPlayer player, ServerLevel level, Vec3 start, Vec3 dir, double maxDist) {
        Vec3 end = start.add(dir.scale(maxDist));
        HitResult hit = level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return hit.getLocation();
    }

    public static Vec3 centerOf(LivingEntity e) {
        return e.getBoundingBox().getCenter();
    }

    public static List<LivingEntity> hostilesInBox(ServerLevel level, ServerPlayer player, double radius) {
        return level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(radius), e -> isValidHostile(player, e));
    }

    public static List<LivingEntity> hostilesAround(ServerLevel level, ServerPlayer owner, Vec3 center, double radius) {
        AABB box = new AABB(center, center).inflate(radius);
        return level.getEntitiesOfClass(LivingEntity.class, box, e -> isValidHostile(owner, e));
    }

    public static boolean isValidHostile(ServerPlayer owner, LivingEntity entity) {
        if (entity == null || !entity.isAlive() || entity == owner) return false;
        if (entity instanceof ServerPlayer otherPlayer) {
            return owner.canHarmPlayer(otherPlayer);
        }
        return entity instanceof Enemy || (entity instanceof Mob mob && mob.getTarget() == owner);
    }
}
