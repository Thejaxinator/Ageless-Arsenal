package com.jax.destiny2mc.progression;

import com.jax.destiny2mc.ageless.fx.EffectProfile;
import com.jax.destiny2mc.ageless.fx.VoxelCue;
import com.jax.destiny2mc.ageless.fx.VoxelEffects;
import com.jax.destiny2mc.armor.ArmorEffects;
import com.jax.destiny2mc.armor.ArmorPiece;
import com.jax.destiny2mc.frontier.CombatRules;
import com.jax.destiny2mc.weapon.ServerBallisticsEngine;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Primer + Detonator Engine tracking active Destiny Elemental Verbs and Warframe Statuses on LivingEntity.
 * Inflicting 4+ cumulative status effects marks the target as PRIMED.
 * Striking a PRIMED target with any Energy Binder ability detonates all stacks simultaneously
 * in a radial Paracausal Elemental Cascade scaling with stack count.
 */
public final class ElementalPrimerEngine {
    private static final String TAG_STATUSES = "AgelessPrimerStatuses";

    public enum StatusVerb {
        // Destiny Elemental Verbs (9)
        SCORCH, JOLT, VOLATILE, WEAKEN, SUPPRESS, SLOW_FREEZE, UNRAVEL, SEVER, NECROTIC,
        // Warframe Statuses (11)
        SLASH, IMPACT, PUNCTURE, HEAT, COLD, ELECTRICITY, TOXIN, VIRAL, CORROSIVE, RADIATION, MAGNETIC
    }

    private ElementalPrimerEngine() {}

    public static void applyStatus(ServerPlayer source, LivingEntity target, StatusVerb verb, int durationTicks) {
        if (target == null || !target.isAlive() || target.level().isClientSide()) return;
        long now = target.level().getGameTime();
        int dur = durationTicks;
        if (source != null && ArmorEffects.hasSetPieces(source, ArmorPiece.Suit.OROKIN_VANGUARD, 3)) {
            dur = Math.round(dur * 1.30f); // Set #7 Orokin Vanguard 3pc: +30% Warframe status duration
        }

        CompoundTag pdata = target.getPersistentData();
        if (!pdata.contains(TAG_STATUSES, Tag.TAG_COMPOUND)) {
            pdata.put(TAG_STATUSES, new CompoundTag());
        }
        CompoundTag statuses = pdata.getCompound(TAG_STATUSES);
        statuses.putLong(verb.name(), now + Math.max(20, dur));

        int total = countActiveStatuses(target, now);
        if (total >= 4 && !pdata.getBoolean("aa_is_primed")) {
            pdata.putBoolean("aa_is_primed", true);
            target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 120, 0, false, false, true));
            if (target.level() instanceof ServerLevel sl) {
                Vec3 c = target.getBoundingBox().getCenter();
                VoxelEffects.emit(sl, VoxelCue.Kind.RING, EffectProfile.RESONANCE, c, c, 1.35f);
            }
        }
    }

    public static boolean hasStatus(LivingEntity target, StatusVerb verb, long now) {
        if (target == null) return false;
        CompoundTag pdata = target.getPersistentData();
        if (!pdata.contains(TAG_STATUSES, Tag.TAG_COMPOUND)) return false;
        return pdata.getCompound(TAG_STATUSES).getLong(verb.name()) > now;
    }

    public static int countActiveStatuses(LivingEntity target, long now) {
        if (target == null) return 0;
        CompoundTag pdata = target.getPersistentData();
        int count = 0;
        if (pdata.contains(TAG_STATUSES, Tag.TAG_COMPOUND)) {
            CompoundTag map = pdata.getCompound(TAG_STATUSES);
            for (String key : map.getAllKeys()) {
                if (map.getLong(key) > now) count++;
            }
        }
        if (target.isOnFire()) count++;
        if (target.getTicksFrozen() > 20) count++;
        if (target.hasEffect(MobEffects.POISON)) count++;
        if (target.hasEffect(MobEffects.WITHER)) count++;
        if (target.hasEffect(MobEffects.WEAKNESS)) count++;
        return count;
    }

    public static boolean isPrimed(LivingEntity target, long now) {
        return countActiveStatuses(target, now) >= 4;
    }

    /**
     * Called when an Energy Binder ability strikes a target.
     * If the target has 4+ cumulative statuses (PRIMED), detonates all stacks in a radial elemental cascade!
     */
    public static float tryDetonatePrimedTarget(ServerPlayer caster, LivingEntity target, String abilityId, String element) {
        if (caster == null || target == null || !(target.level() instanceof ServerLevel sl)) return 0.0f;
        long now = sl.getGameTime();
        int stacks = countActiveStatuses(target, now);
        if (stacks < 4) return 0.0f;

        boolean hasViral = hasStatus(target, StatusVerb.VIRAL, now) || target.hasEffect(MobEffects.WITHER);
        // Consume all primed status stacks
        target.getPersistentData().remove(TAG_STATUSES);
        target.getPersistentData().remove("aa_is_primed");

        float cascadeDamage = (10.0f + 3.8f * stacks) * (hasViral ? 2.0f : 1.0f);
        // Outbreak Perfected R20 [Parasitism]: +45% Void-Bound detonation damage on nanite-infested foes
        int nanites = target.getPersistentData().getInt("aa_siva_nanites");
        if (nanites > 0 && target.getPersistentData().getLong("aa_siva_until") > now) {
            cascadeDamage *= (1.0f + Math.min(0.45f, nanites * 0.12f));
        }

        Vec3 center = target.getBoundingBox().getCenter();
        double radius = Math.min(8.5, 4.0 + stacks * 0.45);
        VoxelEffects.emit(sl, VoxelCue.Kind.BURST, EffectProfile.named(
                "prismatic".equals(element) ? "resonance" : element, 0), center, center, (float) radius * 0.65f);
        ServerBallisticsEngine.playSound(sl, center.x, center.y, center.z,
                "entity.generic.explode", 0.95f, 1.35f);

        for (LivingEntity nearby : sl.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(radius),
                e -> e != caster && e.isAlive() && CombatRules.canDamage(caster, e))) {
            nearby.invulnerableTime = 0;
            float ratio = nearby == target ? 1.0f : 0.75f;
            nearby.hurt(caster.damageSources().indirectMagic(caster, caster), cascadeDamage * ratio);
        }

        // Set #7 Orokin Vanguard Carapace 3pc [Transference Harmony]: refunds 20% of detonating Binder cooldown
        if (ArmorEffects.hasSetPieces(caster, ArmorPiece.Suit.OROKIN_VANGUARD, 3) && abilityId != null) {
            VoidBoundCombatEngine.refundSpecificAbilityFraction(caster, abilityId, 0.20f);
        }

        // Set #12 Resonant Witness 3pc [The Upended]: spawns Resonant Splinter / Pervading Brilliance for 10s
        if (ArmorEffects.hasSetPieces(caster, ArmorPiece.Suit.RESONANT_WITNESS, 3)) {
            caster.getPersistentData().putLong("aa_pervading_brilliance_until", now + 200L);
            ItemEntity orb = new ItemEntity(sl, center.x, center.y + 0.3, center.z,
                    new ItemStack(ProgressionItems.item(ProgressionItems.ENERGY_ORB), 1));
            sl.addFreshEntity(orb);
        }

        return cascadeDamage;
    }
}
