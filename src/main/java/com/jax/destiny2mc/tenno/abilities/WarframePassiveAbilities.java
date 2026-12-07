package com.jax.destiny2mc.tenno.abilities;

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
import com.jax.destiny2mc.tenno.melee.TennoMeleeItem;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.phys.Vec3;

/**
 * Void-Bound passives across all 26 Warframes equipped in the Energy Binder's shared passive slots,
 * plus continuous ranged & melee weapon synergy hooks for Volt Electric Shield, Mirage Hall of Mirrors,
 * Dante Wordwarden & Triumph, Wukong Celestial Twin, Nova Antimatter Drop, Saryn Toxic Lash & Spores,
 * Wisp Breach Surge, Citrine Prismatic Gem, Protea Temporal Anchor, Voruna Fangs/Lycath, and Rhino Iron Skin.
 */
public final class WarframePassiveAbilities {
    private static final ThreadLocal<Boolean> IN_PROC = ThreadLocal.withInitial(() -> Boolean.FALSE);

    private WarframePassiveAbilities() {}

    public static void tick(ServerPlayer player) {
        if (player == null || player.isSpectator() || !player.isAlive()) {
            return;
        }
        WarframeAbilityState state = WarframeAbilityState.get(player.getUUID());
        state.tickTimers();
        WarframeActiveAbilities.tickActiveEffects(player);

        ServerLevel level = player.serverLevel();
        Vec3 pos = player.position();
        Vec3 prev = state.lastPosition();
        double horizontalDist = (prev != null) ? Math.hypot(pos.x - prev.x, pos.z - prev.z) : 0.0;
        boolean moving = horizontalDist > 0.05 && horizontalDist < 6.0;

        // 1. Uriel: Hellfire Body
        if (BinderState.hasPassive(player, WarframeBinderCatalog.PASSIVE_URIEL)) {
            boolean nearFire = player.isOnFire() || player.isInLava();
            if (player.isOnFire()) player.clearFire();
            if (player.tickCount % 40 == 0) {
                player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 80, 0, true, false));
                if (!nearFire) {
                    for (LivingEntity e : WarframeActiveAbilities.hostilesInBox(level, player, 8.0)) {
                        if (e.isOnFire() || ActiveStatusEngine.has(e, StatusType.HEAT, level.getGameTime())) {
                            nearFire = true;
                            break;
                        }
                    }
                }
                if (nearFire) {
                    player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 0, true, false));
                }
            }
        }

        // 2. Excalibur: Swordsmanship
        if (BinderState.hasPassive(player, WarframeBinderCatalog.PASSIVE_EXCALIBUR)) {
            var heldItem = player.getMainHandItem().getItem();
            if ((heldItem instanceof SwordItem || heldItem instanceof TennoMeleeItem) && player.tickCount % 20 == 0) {
                player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 40, 1, true, false));
            }
        }

        // 3. Mag: Magnetic Vacuum
        if (BinderState.hasPassive(player, WarframeBinderCatalog.PASSIVE_MAG) && player.tickCount % 5 == 0) {
            Vec3 center = pos.add(0.0, 0.6, 0.0);
            boolean pulledAny = false;
            for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(11.0))) {
                if (!item.hasPickUpDelay()) {
                    item.setDeltaMovement(center.subtract(item.position()).normalize().scale(0.38));
                    pulledAny = true;
                }
            }
            for (ExperienceOrb orb : level.getEntitiesOfClass(ExperienceOrb.class, player.getBoundingBox().inflate(11.0))) {
                orb.setDeltaMovement(center.subtract(orb.position()).normalize().scale(0.38));
                pulledAny = true;
            }
            if (pulledAny && state.tryConsumeMagLootShield()) {
                WarframeActiveAbilities.grantAbsorption(player, 1.5f);
            }
        }

        // 4. Volt: Static Discharge
        if (BinderState.hasPassive(player, WarframeBinderCatalog.PASSIVE_VOLT)) {
            if (prev != null && player.onGround() && horizontalDist > 0.01 && horizontalDist < 4.5) {
                state.addVoltStaticCharge((float) (horizontalDist * 10.0));
            }
        }

        // 7. Voruna: Pack Stride
        if (BinderState.hasPassive(player, WarframeBinderCatalog.PASSIVE_VORUNA) && player.tickCount % 20 == 0) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, 1, true, false));
            player.addEffect(new MobEffectInstance(MobEffects.JUMP, 40, 0, true, false));
        }

        // 8. Valkyr: Nimble Landing
        if (BinderState.hasPassive(player, WarframeBinderCatalog.PASSIVE_VALKYR)) {
            if (player.fallDistance > 3.0f && player.onGround()) player.fallDistance = 0.0f;
        }

        // 10. Follie: Inkblot
        if (BinderState.hasPassive(player, WarframeBinderCatalog.PASSIVE_FOLLIE) && player.isSprinting() && player.tickCount % 6 == 0) {
            Vec3 back = player.getLookAngle().multiply(1.0, 0.0, 1.0).normalize().scale(-1.5);
            Vec3 wake = pos.add(back);
            WarframeParticleFx.emitFollieInkSplash(level, wake, 1.4);
            for (LivingEntity target : WarframeActiveAbilities.hostilesAround(level, player, wake, 3.5)) {
                ActiveStatusEngine.apply(player, target, StatusType.BLIND, 1, 50);
                target.hurt(level.damageSources().magic(), 3.0f);
            }
        }

        // 11. Citrine: Geoluminescence
        if (BinderState.hasPassive(player, WarframeBinderCatalog.PASSIVE_CITRINE) && player.tickCount % 40 == 0) {
            float heal = 1.0f + Math.min(1.5f, state.citrineKillStacks() * 0.1f);
            for (ServerPlayer ally : level.getEntitiesOfClass(ServerPlayer.class, player.getBoundingBox().inflate(10.0))) {
                if (ally.isAlive() && !ally.isSpectator() && ally.getHealth() < ally.getMaxHealth()) {
                    ally.heal(heal);
                }
            }
        }

        // 14. Caliban: Adaptive Armor
        if (BinderState.hasPassive(player, WarframeBinderCatalog.PASSIVE_CALIBAN)
                && state.calibanAdaptiveStacks() > 0 && player.tickCount % 20 == 0) {
            for (ServerPlayer ally : level.getEntitiesOfClass(ServerPlayer.class, player.getBoundingBox().inflate(12.0))) {
                if (ally != player && ally.isAlive() && !ally.isSpectator()) {
                    ally.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 35, 0, true, false));
                }
            }
        }

        // 15. Yareli: Critical Flow
        if (BinderState.hasPassive(player, WarframeBinderCatalog.PASSIVE_YARELI)) {
            if (state.updateYareliMovement(moving) && player.tickCount % 20 == 0) {
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 30, 0, true, false));
            }
        }

        // 16. Lavos: Valence Alchemist
        if (BinderState.hasPassive(player, WarframeBinderCatalog.PASSIVE_LAVOS) && player.tickCount % 15 == 0) {
            ActiveStatusEngine.cleanseNegativeStatuses(player);
            player.removeEffect(MobEffects.POISON);
            player.removeEffect(MobEffects.WITHER);
            player.removeEffect(MobEffects.BLINDNESS);
            player.removeEffect(MobEffects.WEAKNESS);
            player.removeEffect(MobEffects.DIG_SLOWDOWN);
            player.removeEffect(MobEffects.HUNGER);
        }

        // 18. Gauss: Kinetic Battery (charges passively when Gauss passive OR Kinetic Plating/Redline is active)
        if (BinderState.hasPassive(player, WarframeBinderCatalog.PASSIVE_GAUSS)
                || state.kineticPlatingTicks() > 0 || state.redlineTicks() > 0) {
            state.addGaussBattery(moving ? 0.75f : (state.redlineTicks() > 0 ? 0.15f : -0.20f));
            if (BinderState.hasPassive(player, WarframeBinderCatalog.PASSIVE_GAUSS)
                    && state.gaussBattery() >= 50f && player.tickCount % 20 == 0) {
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 30, 0, true, false));
            }
        }

        // 20. Wisp: Phased (airborne stealth)
        if (BinderState.hasPassive(player, WarframeBinderCatalog.PASSIVE_WISP)) {
            if (!player.onGround() && player.tickCount % 5 == 0) {
                player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 18, 0, true, false));
                for (Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(8.0), m -> m.getTarget() == player)) {
                    mob.setTarget(null);
                }
            }
        }

        // 26. Mirage: Acrobat's Grace
        if (BinderState.hasPassive(player, WarframeBinderCatalog.PASSIVE_MIRAGE) && player.isSprinting() && player.tickCount % 20 == 0) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 30, 0, true, false));
        }

        state.setLastPosition(pos);
    }

    public static float modifyOutgoingMeleeDamage(ServerPlayer attacker, LivingEntity target, float baseDamage) {
        return modifyOutgoingDamage(attacker, target, attacker.damageSources().playerAttack(attacker), baseDamage);
    }

    public static float modifyOutgoingDamage(ServerPlayer attacker, LivingEntity target, DamageSource source, float baseDamage) {
        if (IN_PROC.get() || attacker == target) return baseDamage;
        WarframeAbilityState state = WarframeAbilityState.get(attacker.getUUID());
        ServerLevel level = attacker.serverLevel();
        long now = level.getGameTime();
        float damage = baseDamage;
        var heldItem = attacker.getMainHandItem().getItem();
        boolean holdingGun = heldItem instanceof DestinyGunItem || heldItem instanceof TennoGunItem;
        boolean holdingBlade = heldItem instanceof SwordItem || heldItem instanceof TennoMeleeItem;
        boolean isMelee = (source == null || source.isDirect()) && !holdingGun;

        CompoundTag targetData = target.getPersistentData();

        // Nyx Mind Control: striking the controlled target during its windup/lifetime pumps its outgoing damage!
        if (state.mindControlTicks() > 0 && target.getUUID().equals(state.mindControlTargetUuid())) {
            state.pumpMindControlDamage(baseDamage);
            targetData.putFloat("aa_wf_mc_mult", state.mindControlBonusMult());
            return 0.0f;
        }

        if (targetData.getLong(WarframeActiveAbilities.TAG_WRATH_UNTIL) >= now) damage *= 1.45f;
        if (targetData.getLong(WarframeActiveAbilities.TAG_THARROS_UNTIL) >= now) damage *= 1.40f;
        if (targetData.getLong(WarframeActiveAbilities.TAG_CHAOS_UNTIL) >= now) damage *= 1.35f;
        if (targetData.getLong("aa_wf_paragrimm_until") >= now) damage *= 1.35f;

        boolean crystalShatter = targetData.getLong(WarframeActiveAbilities.TAG_CRYSTAL_UNTIL) >= now;
        if (crystalShatter) {
            damage *= 2.0f;
            targetData.remove(WarframeActiveAbilities.TAG_CRYSTAL_UNTIL);
            WarframeParticleFx.emitCitrinePrismatic(level, target.position(), 2.8);
            VoxelEffects.emit(level, VoxelCue.Kind.BURST, EffectProfile.RESONANCE, WarframeActiveAbilities.centerOf(target), WarframeActiveAbilities.centerOf(target), 3.5f);
        }

        // Melee-only passives & buffs
        if (isMelee) {
            if (BinderState.hasPassive(attacker, WarframeBinderCatalog.PASSIVE_EXCALIBUR) && holdingBlade) damage *= 1.25f;
            if (BinderState.hasPassive(attacker, WarframeBinderCatalog.PASSIVE_KULLERVO)) {
                damage *= 1.25f;
                if (state.incrementKullervoHits() == 0) {
                    damage *= 1.50f;
                    level.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY() + 1.0, target.getZ(), 14, 0.35, 0.4, 0.35, 0.12);
                }
            }
            if (state.warcryTicks() > 0 || ActiveStatusEngine.has(attacker, StatusType.WARCRY_BUFF, now)) {
                attacker.heal(Math.min(5.0f, damage * 0.18f));
            }
            if (state.kineticPlatingTicks() > 0 && state.gaussBattery() >= 80f) {
                ActiveStatusEngine.apply(attacker, target, StatusType.SLASH_BLEED, 2, 100);
            }
        }

        // Volt Electric Shield shoot-through check: +50% crit damage + guaranteed Electricity!
        if (!isMelee && state.voltShieldTicks() > 0 && state.voltShieldPos() != null && state.voltShieldDir() != null) {
            if (shotPassesThroughVoltShield(attacker.getEyePosition(), WarframeActiveAbilities.centerOf(target),
                    state.voltShieldPos(), state.voltShieldDir())) {
                damage *= 1.50f;
                ActiveStatusEngine.apply(attacker, target, StatusType.ELECTRICITY, 3, 120);
                VoxelEffects.emit(level, VoxelCue.Kind.TRACE, EffectProfile.ARC,
                        state.voltShieldPos().add(0, 1.0, 0), WarframeActiveAbilities.centerOf(target), 1.25f);
            }
        }

        if (state.wrathfulCritTicks() > 0 || ActiveStatusEngine.has(attacker, StatusType.WRATHFUL_CRIT, now)) {
            damage *= isMelee ? 2.20f : 1.45f;
        }
        if (state.cathodeGraceTicks() > 0) damage *= 1.50f;

        if (state.shroudTicks() > 0) {
            state.setShroudTicks(0);
            attacker.removeEffect(MobEffects.INVISIBILITY);
            state.setDynarAmbushTicks(80);
        }
        if (state.dynarAmbushTicks() > 0) {
            damage *= 2.0f;
            ActiveStatusEngine.apply(attacker, target, StatusType.SLASH_BLEED, 3, 100);
        }

        if (BinderState.hasPassive(attacker, WarframeBinderCatalog.PASSIVE_FROST)
                && (target.getTicksFrozen() > 0 || target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN))) {
            damage *= 1.15f;
        }
        if (BinderState.hasPassive(attacker, WarframeBinderCatalog.PASSIVE_STYANAX)
                && (attacker.getHealth() >= attacker.getMaxHealth() * 0.75f || attacker.getAbsorptionAmount() > 0.0f)) {
            damage *= 1.20f;
        }
        if (BinderState.hasPassive(attacker, WarframeBinderCatalog.PASSIVE_YARELI) && state.isYareliCriticalFlowActive()) {
            damage *= 1.35f;
        }
        if (BinderState.hasPassive(attacker, WarframeBinderCatalog.PASSIVE_GYRE)
                && (target.hasEffect(MobEffects.GLOWING) || target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN))) {
            damage *= 1.25f;
        }
        if (BinderState.hasPassive(attacker, WarframeBinderCatalog.PASSIVE_DANTE)
                && ActiveStatusEngine.countHostileStatuses(target, now) >= 2) {
            damage *= 1.25f;
        }

        IN_PROC.set(Boolean.TRUE);
        try {
            if (crystalShatter) {
                for (LivingEntity splash : WarframeActiveAbilities.hostilesAround(level, attacker, target.position(), 4.5)) {
                    if (splash != target) splash.hurt(level.damageSources().magic(), 10.0f);
                }
            }
            // Mag Magnetize: absorbs 25% of shots dealt to magnetized zone into the implosion core
            if (state.magnetizeTicks() > 0 && state.magnetizeCenter() != null
                    && target.position().distanceToSqr(state.magnetizeCenter()) <= 49.0) {
                state.addMagnetizeDamage(damage * 0.35f);
            }
            // Nova Antimatter Drop: shooting while orb is in flight feeds 4.0x damage into the antimatter sphere!
            if (!isMelee && state.antimatterTicks() > 0 && state.antimatterPos() != null) {
                Vec3 eye = attacker.getEyePosition();
                Vec3 toOrb = state.antimatterPos().subtract(eye);
                if (toOrb.lengthSqr() < 400.0 && toOrb.normalize().dot(attacker.getLookAngle().normalize()) > 0.78) {
                    state.addAntimatterAbsorbed(damage * 4.0f);
                    WarframeParticleFx.transitionRing(level, state.antimatterPos(), 1.1, 10, 0x9D4EDD, 0x72EFDD, 1.35f, 0.0);
                }
            }
            if (BinderState.hasPassive(attacker, WarframeBinderCatalog.PASSIVE_VOLT) && state.voltStaticCharge() >= 15.0f) {
                float bonus = state.consumeVoltStaticCharge() * 0.12f;
                damage += bonus;
                ActiveStatusEngine.apply(attacker, target, StatusType.ELECTRICITY, 2, 100);
                WarframeActiveAbilities.chainArcLightning(attacker, level, target, Math.max(4.0f, bonus * 0.6f), 2);
            }
            if (state.rotorswellTicks() > 0) {
                target.hurt(level.damageSources().magic(), 12.0f);
                ActiveStatusEngine.apply(attacker, target, StatusType.ELECTRICITY, 2, 100);
                VoxelEffects.emit(level, VoxelCue.Kind.TRACE, EffectProfile.ARC, WarframeActiveAbilities.centerOf(attacker), WarframeActiveAbilities.centerOf(target), 1.1f);
                WarframeActiveAbilities.chainArcLightning(attacker, level, target, 8.0f, 2);
            } else if (BinderState.hasPassive(attacker, WarframeBinderCatalog.PASSIVE_GYRE) && attacker.getRandom().nextFloat() < 0.30f) {
                WarframeActiveAbilities.chainArcLightning(attacker, level, target, 6.0f, 1);
            }

            if (state.prismaticGemTicks() > 0 && state.prismaticGemCenter() != null) {
                WarframeActiveAbilities.firePrismaticGemBeam(attacker, level, state, target);
            }
            // Mirage Hall of Mirrors: 4 flanking hologram clones fire real multishot volleys!
            if (state.hallOfMirrorsTicks() > 0 || ActiveStatusEngine.has(attacker, StatusType.HALL_OF_MIRRORS, now)) {
                Vec3 right = attacker.getLookAngle().cross(new Vec3(0, 1, 0)).normalize();
                Vec3 c1 = attacker.getEyePosition().add(right.scale(1.15));
                Vec3 c2 = attacker.getEyePosition().subtract(right.scale(1.15));
                VoxelEffects.emit(level, VoxelCue.Kind.TRACE, EffectProfile.RESONANCE, c1, WarframeActiveAbilities.centerOf(target), 0.75f);
                VoxelEffects.emit(level, VoxelCue.Kind.TRACE, EffectProfile.RESONANCE, c2, WarframeActiveAbilities.centerOf(target), 0.75f);
                target.hurt(level.damageSources().magic(), Math.max(3.5f, baseDamage * 0.40f));
            }
            // Dante Wordwarden (from ability 3 OR Final Verse L+D on self/allies)
            if (state.wordwardenTicks() > 0 || attacker.getPersistentData().getLong("aa_wf_wordwarden_until") > now) {
                Vec3 tomePos = attacker.getEyePosition().add(-0.55, 0.45, 0);
                VoxelEffects.emit(level, VoxelCue.Kind.TRACE, EffectProfile.SOLAR, tomePos, WarframeActiveAbilities.centerOf(target), 0.90f);
                target.hurt(level.damageSources().magic(), Math.max(4.0f, baseDamage * 0.35f));
                ActiveStatusEngine.apply(attacker, target, StatusType.SLASH_BLEED, 2, 120);
                ActiveStatusEngine.apply(attacker, target, StatusType.RADIATION, 1, 120);
            }
            if (state.temporalAnchorTicks() > 0) {
                state.addTemporalDamage(damage);
            }

            // Saryn Toxic Lash + Spore burst on both ranged and melee hits!
            boolean hasToxicLash = ActiveStatusEngine.has(attacker, StatusType.TOXIC_LASH, now);
            if (hasToxicLash) {
                ActiveStatusEngine.apply(attacker, target, StatusType.TOXIN, isMelee ? 4 : 2, 140);
            }
            if (targetData.getLong("aa_wf_spores_until") > now && (hasToxicLash || attacker.getRandom().nextFloat() < 0.65f)) {
                WarframeActiveAbilities.spreadSarynSpores(attacker, level, target);
            }

            // Wisp Breach Surge: weapon hits release seeking 1.8x Radiation surge sparks!
            if (targetData.getLong("aa_wf_breach_until") > now && attacker.getRandom().nextFloat() < 0.65f) {
                for (LivingEntity other : WarframeActiveAbilities.hostilesAround(level, attacker, target.position(), 10.0)) {
                    if (other != target) {
                        VoxelEffects.emit(level, VoxelCue.Kind.TRACE, EffectProfile.SOLAR, WarframeActiveAbilities.centerOf(target), WarframeActiveAbilities.centerOf(other), 1.05f);
                        other.hurt(level.damageSources().magic(), Math.max(9.0f, damage * 1.80f));
                        ActiveStatusEngine.apply(attacker, other, StatusType.RADIATION, 3, 140);
                        break;
                    }
                }
            }

            if (BinderState.hasPassive(attacker, WarframeBinderCatalog.PASSIVE_LAVOS) && state.tryConsumeLavosElement()) {
                int elem = state.nextLavosElement();
                switch (elem) {
                    case 0 -> ActiveStatusEngine.apply(attacker, target, StatusType.HEAT, 3, 100);
                    case 1 -> ActiveStatusEngine.apply(attacker, target, StatusType.COLD, 4, 100);
                    case 2 -> ActiveStatusEngine.apply(attacker, target, StatusType.TOXIN, 3, 100);
                    default -> ActiveStatusEngine.apply(attacker, target, StatusType.ELECTRICITY, 2, 100);
                }
            }
        } finally {
            IN_PROC.set(Boolean.FALSE);
        }
        return damage;
    }

    private static boolean shotPassesThroughVoltShield(Vec3 eye, Vec3 targetCenter, Vec3 shieldBase, Vec3 shieldNormal) {
        Vec3 ray = targetCenter.subtract(eye);
        double denom = ray.dot(shieldNormal);
        if (denom <= 0.08) return false;
        Vec3 planeCenter = shieldBase.add(0, 1.05, 0);
        double t = planeCenter.subtract(eye).dot(shieldNormal) / denom;
        if (t < 0.0 || t > 1.0) return false;
        Vec3 hit = eye.add(ray.scale(t));
        double dy = Math.abs(hit.y - planeCenter.y);
        double dh = Math.hypot(hit.x - planeCenter.x, hit.z - planeCenter.z);
        return dy <= 1.65 && dh <= 2.45;
    }

    /** Returns -1f to cancel damage completely, or the modified incoming damage amount. */
    public static float modifyIncomingDamage(ServerPlayer defender, LivingEntity attacker, float amount) {
        WarframeAbilityState state = WarframeAbilityState.get(defender.getUUID());
        ServerLevel level = defender.serverLevel();
        long now = level.getGameTime();

        if (state.slashDashInvulnTicks() > 0 || state.remediumInvulnTicks() > 0 || state.cloudWalkerTicks() > 0) {
            return -1.0f;
        }
        // Rhino Iron Skin 3s invulnerable absorption forge: converts incoming damage 2.0x into bonus Overguard!
        if (state.ironSkinForgeTicks() > 0) {
            state.addIronSkinForgeDamage(amount);
            ActiveStatusEngine.addOverguard(defender, amount * 2.0f, 120.0f);
            return -1.0f;
        }
        if (state.absorbTicks() > 0) {
            state.addAbsorbedDamage(amount);
            return -1.0f;
        }
        if (state.defyTicks() > 0) {
            state.addDefyAbsorbed(amount);
            return -1.0f;
        }
        // Mirage Hall of Mirrors 35% hologram hit evasion
        if ((state.hallOfMirrorsTicks() > 0 || ActiveStatusEngine.has(defender, StatusType.HALL_OF_MIRRORS, now))
                && defender.getRandom().nextFloat() < 0.35f) {
            return -1.0f;
        }

        // Protea Temporal Anchor cheat-death rewind!
        if (state.temporalAnchorTicks() > 0 && state.temporalAnchorPos() != null
                && amount >= defender.getHealth() + defender.getAbsorptionAmount()) {
            Vec3 anchor = state.temporalAnchorPos();
            state.clearTemporalAnchor();
            defender.teleportTo(anchor.x, anchor.y, anchor.z);
            defender.fallDistance = 0f;
            defender.setHealth(Math.max(6.0f, defender.getMaxHealth() * 0.50f));
            state.setRemediumInvulnTicks(40);
            ActiveStatusEngine.cleanseNegativeStatuses(defender);
            VoxelEffects.emit(level, VoxelCue.Kind.RING, EffectProfile.VOID, anchor.add(0, 0.5, 0), anchor.add(0, 0.5, 0), 4.5f);
            level.playSound(null, defender.blockPosition(), SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.PLAYERS, 1.0f, 1.35f);
            return -1.0f;
        }

        // Wukong: Five Levels of Mortality cheat-death
        if (BinderState.hasPassive(defender, WarframeBinderCatalog.PASSIVE_WUKONG)
                && amount >= defender.getHealth() + defender.getAbsorptionAmount()
                && state.tryTriggerWukongImmortal()) {
            defender.setHealth(Math.max(6.0f, defender.getMaxHealth() * 0.50f));
            state.setRemediumInvulnTicks(40);
            ActiveStatusEngine.apply(defender, defender, StatusType.OVERGUARD, 15, 240);
            VoxelEffects.emit(level, VoxelCue.Kind.RING, EffectProfile.SOLAR, defender.position().add(0, 0.5, 0), defender.position().add(0, 0.5, 0), 4.0f);
            return -1.0f;
        }

        if (BinderState.hasPassive(defender, WarframeBinderCatalog.PASSIVE_NYX) && defender.getRandom().nextFloat() < 0.25f) {
            if (attacker != null && WarframeActiveAbilities.isValidHostile(defender, attacker)) {
                attacker.hurt(level.damageSources().magic(), 8.0f);
                ActiveStatusEngine.apply(defender, attacker, StatusType.WEAKEN, 1, 80);
                VoxelEffects.emit(level, VoxelCue.Kind.TRACE, EffectProfile.VOID, WarframeActiveAbilities.centerOf(defender), WarframeActiveAbilities.centerOf(attacker), 0.8f);
            }
            return -1.0f;
        }

        if (BinderState.hasPassive(defender, WarframeBinderCatalog.PASSIVE_FROST)
                && attacker != null && defender.getRandom().nextFloat() < 0.35f) {
            ActiveStatusEngine.apply(defender, attacker, StatusType.WF_FREEZE, 1, 80);
            attacker.hurt(level.damageSources().freeze(), 6.0f);
        }

        if (BinderState.hasPassive(defender, WarframeBinderCatalog.PASSIVE_URIEL)
                && attacker != null && WarframeActiveAbilities.isValidHostile(defender, attacker)) {
            ActiveStatusEngine.apply(defender, attacker, StatusType.HEAT, 2, 80);
        }

        if (BinderState.hasPassive(defender, WarframeBinderCatalog.PASSIVE_NOVA) && amount >= 6.0f && attacker != null) {
            for (LivingEntity foe : WarframeActiveAbilities.hostilesInBox(level, defender, 6.0)) {
                ActiveStatusEngine.apply(defender, foe, StatusType.BLAST, 3, 100);
            }
        }

        if (BinderState.hasPassive(defender, WarframeBinderCatalog.PASSIVE_REVENANT)
                && defender.getAbsorptionAmount() > 0f && amount >= defender.getAbsorptionAmount()) {
            WarframeParticleFx.emitEidolonPulse(level, defender.position(), 5.5);
            for (LivingEntity foe : WarframeActiveAbilities.hostilesInBox(level, defender, 7.0)) {
                ActiveStatusEngine.apply(defender, foe, StatusType.WEAKEN, 1, 100);
                Vec3 push = foe.position().subtract(defender.position()).normalize().scale(0.8);
                foe.push(push.x, 0.3, push.z);
                foe.hurtMarked = true;
            }
        }

        if (state.kineticPlatingTicks() > 0) {
            float batRatio = Math.max(0.35f, state.gaussBattery() / 100.0f);
            float dr = 0.25f + 0.60f * batRatio; // 25%..85% DR scaled by Kinetic Battery!
            state.addEnergy(Math.min(20.0f, amount * 1.6f));
            amount *= (1.0f - dr);
        }
        if (state.merulinaTicks() > 0) {
            amount *= 0.25f;
        }
        if (state.nullStarCharges() > 0) {
            float dr = Math.min(0.75f, state.nullStarCharges() * 0.055f);
            amount *= (1.0f - dr);
            state.setNullStarCharges(state.nullStarCharges() - 1);
            if (attacker != null && WarframeActiveAbilities.isValidHostile(defender, attacker)) {
                ActiveStatusEngine.apply(defender, attacker, StatusType.BLAST, 4, 100);
            }
        }
        if (state.selfPortraitTicks() > 0) {
            float dr = Math.min(0.75f, 0.20f + state.selfPortraitStacks() * 0.08f);
            amount *= (1.0f - dr);
        }

        if (BinderState.hasPassive(defender, WarframeBinderCatalog.PASSIVE_CALIBAN)) {
            int stacks = state.calibanAdaptiveStacks();
            state.addCalibanAdaptiveStack();
            if (stacks > 0) {
                amount *= (1.0f - Math.min(0.50f, stacks * 0.10f));
            }
        }

        return amount;
    }

    public static void onEnemyKilled(ServerPlayer killer, LivingEntity victim) {
        onEnemyKilled(killer, victim, null);
    }

    public static void onEnemyKilled(ServerPlayer killer, LivingEntity victim, DamageSource source) {
        if (killer == null || victim == null || !WarframeActiveAbilities.isValidHostile(killer, victim)) {
            return;
        }
        WarframeAbilityState state = WarframeAbilityState.get(killer.getUUID());
        ServerLevel level = killer.serverLevel();
        long now = level.getGameTime();
        var held = killer.getMainHandItem().getItem();
        boolean isGunKill = (source != null && !source.isDirect()) || held instanceof DestinyGunItem || held instanceof TennoGunItem;

        if (state.warcryTicks() > 0) {
            int next = Math.min(400, state.warcryTicks() + 40);
            state.setWarcryTicks(next);
            WarframeActiveAbilities.applyWarcryBuffs(killer, next);
        }
        if (state.dynarAmbushTicks() > 0) {
            state.setDynarAmbushTicks(Math.min(160, state.dynarAmbushTicks() + 60));
            killer.heal(3.0f);
        }
        // Voruna Fangs of Raksh: spread all 5 elemental statuses across 9m on prey death!
        if (victim.getPersistentData().getLong("aa_wf_raksh_until") > now) {
            StatusType[] spreadTypes = {StatusType.HEAT, StatusType.COLD, StatusType.TOXIN, StatusType.ELECTRICITY, StatusType.VIRAL, StatusType.SLASH_BLEED};
            for (LivingEntity near : WarframeActiveAbilities.hostilesAround(level, killer, victim.position(), 9.0)) {
                if (near == victim) continue;
                for (StatusType st : spreadTypes) {
                    int stk = ActiveStatusEngine.stacks(victim, st, now);
                    if (stk > 0) ActiveStatusEngine.apply(killer, near, st, Math.min(10, stk * 2), 160);
                }
            }
            WarframeParticleFx.transitionRing(level, victim.position(), 4.5, 22, 0xFF4D6D, 0x52F296, 1.55f, 0.4);
        }
        // Voruna Lycath's Hunt: melee kills spawn Energy/Power Orbs; ranged kills heal + extend duration!
        if (state.lycathHuntTicks() > 0) {
            state.setLycathHuntTicks(Math.min(400, state.lycathHuntTicks() + 40));
            if (isGunKill) {
                killer.heal(5.0f);
            } else {
                Item orb = ProgressionItems.item(ProgressionItems.ENERGY_ORB);
                level.addFreshEntity(new ItemEntity(level, victim.getX(), victim.getY() + 0.4, victim.getZ(), new ItemStack(orb, 1)));
                VoidBoundCombatEngine.siphonBinderCooldowns(killer, 35);
            }
        }
        // Citrine Fractured Blast mark drops Energy Orbs on kill
        if (victim.getPersistentData().getLong("aa_wf_fractured_until") > now) {
            Item orb = ProgressionItems.item(ProgressionItems.ENERGY_ORB);
            level.addFreshEntity(new ItemEntity(level, victim.getX(), victim.getY() + 0.4, victim.getZ(), new ItemStack(orb, 1)));
        }
        // Dante Final Verse: Triumph kill Overguard regeneration!
        if (state.triumphRegenTicks() > 0) {
            for (ServerPlayer ally : level.getEntitiesOfClass(ServerPlayer.class, killer.getBoundingBox().inflate(16.0))) {
                if (ally.isAlive() && !ally.isSpectator()) {
                    ActiveStatusEngine.addOverguard(ally, 5.0f, 90.0f);
                }
            }
        }
        // Nova Null Star: killing a Molecular Primed foe refunds +2 Null Star antimatter spheres!
        if (ActiveStatusEngine.has(victim, StatusType.MOLECULAR_PRIMED, now) && state.nullStarCharges() > 0) {
            state.setNullStarCharges(state.nullStarCharges() + 2);
        }
        if (state.rotorswellTicks() > 0) {
            state.setRotorswellTicks(Math.min(360, state.rotorswellTicks() + 40));
        }
        if (state.cathodeGraceTicks() > 0) {
            state.setCathodeGraceTicks(Math.min(360, state.cathodeGraceTicks() + 40));
            state.addEnergy(12.0f);
            for (LivingEntity near : WarframeActiveAbilities.hostilesAround(level, killer, victim.position(), 5.5)) {
                if (near != victim) ActiveStatusEngine.apply(killer, near, StatusType.ELECTRICITY, 2, 80);
            }
        }
        if (state.rallyPointTicks() > 0) {
            ActiveStatusEngine.addOverguard(killer, 6.0f, 55.0f);
            state.addEnergy(10.0f);
        }
        if (state.selfPortraitTicks() > 0) {
            state.addSelfPortraitStack();
        }
        if (victim.getPersistentData().getLong("aa_wf_spores_until") > now) {
            WarframeActiveAbilities.spreadSarynSpores(killer, level, victim);
        }
        if (BinderState.hasPassive(killer, WarframeBinderCatalog.PASSIVE_CITRINE)) {
            state.addCitrineKillStack();
        }
        if (BinderState.hasPassive(killer, WarframeBinderCatalog.PASSIVE_STYANAX)) {
            WarframeActiveAbilities.grantAbsorption(killer, 2.0f);
        }
    }

    public static boolean onPlayerLanded(ServerPlayer player, float fallDistance) {
        boolean valkyr = BinderState.hasPassive(player, WarframeBinderCatalog.PASSIVE_VALKYR);
        boolean rhino = BinderState.hasPassive(player, WarframeBinderCatalog.PASSIVE_RHINO);
        if (!valkyr && !rhino) return false;

        if (fallDistance >= (rhino ? 3.0f : 4.0f)) {
            ServerLevel level = player.serverLevel();
            WarframeParticleFx.emitRhinoStomp(level, player.position(), 5.5, false);
            VoxelEffects.emit(level, VoxelCue.Kind.RING, EffectProfile.SOLAR, player.position().add(0, 0.2, 0), player.position().add(0, 0.2, 0), 5.5f);
            for (LivingEntity target : WarframeActiveAbilities.hostilesInBox(level, player, 6.0)) {
                target.hurt(level.damageSources().playerAttack(player), 10.0f);
                ActiveStatusEngine.apply(player, target, StatusType.IMPACT, 2, 80);
                Vec3 push = target.position().subtract(player.position()).normalize().scale(0.9);
                target.push(push.x, 0.35, push.z);
                target.hurtMarked = true;
            }
            level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.75f, 1.3f);
        }
        return valkyr;
    }

    public static boolean onPlayerDamaged(ServerPlayer defender, LivingEntity attacker) {
        return modifyIncomingDamage(defender, attacker, 1.0f) < 0.0f;
    }
}
