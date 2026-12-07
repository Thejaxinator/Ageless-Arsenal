package com.jax.destiny2mc.binder;

import com.jax.destiny2mc.ageless.WeaponProgram;
import com.jax.destiny2mc.ageless.WeaponPrograms;
import com.jax.destiny2mc.ageless.fx.EffectProfile;
import com.jax.destiny2mc.ageless.fx.VoxelCue.Kind;
import com.jax.destiny2mc.ageless.fx.VoxelEffects;
import com.jax.destiny2mc.armor.ArmorEffects;
import com.jax.destiny2mc.armor.ArmorPiece;
import com.jax.destiny2mc.frontier.CombatRules;
import com.jax.destiny2mc.frontier.FrontierProjectile;
import com.jax.destiny2mc.item.DestinyGunItem;
import com.jax.destiny2mc.progression.ElementalPrimerEngine;
import com.jax.destiny2mc.progression.ProgressionItems;
import com.jax.destiny2mc.status.ActiveStatusEngine;
import com.jax.destiny2mc.status.StatusType;
import com.jax.destiny2mc.subclass.SubclassCombatEngine;
import com.jax.destiny2mc.weapon.GunDataHelper;
import com.jax.destiny2mc.weapon.ServerBallisticsEngine;
import com.jax.destiny2mc.weapon.WeaponPerkRegistry;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import static com.jax.destiny2mc.binder.ActiveAbilities.Action;

/**
 * Pure Destiny Subclass targeting, Primer+Detonator execution, StatusType application,
 * and combat resolution for Subclass 3.0 abilities.
 * Preserves exact cue/cast/cone method signatures for BinderCombatFxMixin.
 */
final class AbilityCombat {
    private AbilityCombat() {}

    static Vec3 center(LivingEntity e) {
        return e.getBoundingBox().getCenter();
    }

    static boolean target(ServerPlayer p, LivingEntity e) {
        return CombatRules.canDamage(p, e) && (!(e instanceof Player) || p.serverLevel().getServer().isPvpAllowed());
    }

    static boolean friendly(ServerPlayer p, ServerPlayer e) {
        return e.isAlive() && !e.isSpectator() && (e == p || p.isAlliedTo(e) || p.getTeam() == null && e.getTeam() == null);
    }

    static List<LivingEntity> near(ServerPlayer p, Vec3 pos, double radius) {
        return p.serverLevel().getEntitiesOfClass(LivingEntity.class, new AABB(pos, pos).inflate(radius), e ->
                        target(p, e) && center(e).distanceToSqr(pos) <= radius * radius && CombatRules.visible(p, pos, e))
                .stream().sorted(Comparator.comparingDouble(e -> center(e).distanceToSqr(pos))).limit(14).toList();
    }

    static void hit(ServerPlayer p, LivingEntity e, String element, float damage) {
        long now = p.level().getGameTime();
        float potencyMult = Math.max(1.0f, p.getPersistentData().getFloat("aa_cast_potency_mult"));
        float finalDmg = damage * potencyMult;

        if (p.getPersistentData().getLong("aa_hoil_until") > now) {
            int stacks = Math.max(1, p.getPersistentData().getInt("aa_hoil_stacks"));
            finalDmg *= (1.0f + 0.20f * stacks);
        }

        if (ArmorEffects.isWearingAwakenedExotic(p, ArmorPiece.SYNTHOCEPS) && damage >= 16.0f) {
            finalDmg *= 1.35f;
        }

        var data = e.getPersistentData();
        data.putString("aa_binder_last_element", element);
        data.putUUID("aa_binder_last_owner", p.getUUID());
        data.putLong("aa_binder_last_tick", now);

        String lastCat = p.getPersistentData().getString("aa_last_cast_cat");
        if ("grenade".equals(lastCat)) {
            if ("void".equals(element) && (SubclassCombatEngine.hasAspectOrFragment(p, "echo_of_undermining")
                    || SubclassCombatEngine.hasAspectOrFragment(p, "facet_of_dominance")
                    || SubclassCombatEngine.hasAspectOrFragment(p, "chaos_accelerant"))) {
                ActiveStatusEngine.apply(p, e, StatusType.WEAKEN, 1, 120);
            }
            if ("arc".equals(element) && (SubclassCombatEngine.hasAspectOrFragment(p, "spark_of_shock")
                    || SubclassCombatEngine.hasAspectOrFragment(p, "facet_of_dominance")
                    || SubclassCombatEngine.hasAspectOrFragment(p, "touch_of_thunder"))) {
                ActiveStatusEngine.apply(p, e, StatusType.JOLT, 1, 120);
            }
        }

        ElementalPrimerEngine.tryDetonatePrimedTarget(p, e, p.getPersistentData().getString("aa_last_cast_id"), element);

        boolean wasAlive = e.isAlive();
        e.invulnerableTime = 0;
        e.hurt(p.damageSources().playerAttack(p), finalDmg);
        com.jax.destiny2mc.vendor.VendorBountyState.recordCombatEvent(p, p.getMainHandItem(), e, false, wasAlive && !e.isAlive(), true);

        if (wasAlive && !e.isAlive() && "grenade".equals(lastCat)
                && ArmorEffects.isWearingAwakenedExotic(p, ArmorPiece.THE_ARMAMENTARIUM)) {
            p.serverLevel().addFreshEntity(new ItemEntity(p.serverLevel(), e.getX(), e.getY() + 0.3, e.getZ(),
                    new ItemStack(ProgressionItems.item(ProgressionItems.ENERGY_ORB), 1)));
        }
    }

    static void effect(LivingEntity e, Holder<MobEffect> type, int ticks, int amp) {
        e.addEffect(new MobEffectInstance(type, ticks, amp, false, true, true));
    }

    static void chill(ServerPlayer src, LivingEntity e, int slowStacks, int ticks) {
        ActiveStatusEngine.apply(src, e, StatusType.STASIS_SLOW, slowStacks, ticks);
    }

    static void freeze(ServerPlayer src, LivingEntity e, int ticks) {
        ActiveStatusEngine.apply(src, e, StatusType.STASIS_FREEZE, 1, ticks);
    }

    static void move(LivingEntity e, Vec3 push) {
        e.push(push.x, push.y, push.z);
        e.hurtMarked = true;
    }

    static EffectProfile profile(String element) {
        return EffectProfile.named(element.equals("prismatic") ? "resonance" : element, 0);
    }

    static void cue(ServerPlayer p, String el, Kind kind, Vec3 from, Vec3 to, float size) {
        VoxelEffects.emit(p.serverLevel(), kind, profile(el), from, to, size);
    }

    static void burst(ServerPlayer p, String el, Vec3 pos, float radius) {
        cue(p, el, Kind.BURST, pos, pos, radius);
    }

    static Vec3 horizontal(ServerPlayer p) {
        double yaw = Math.toRadians(p.getYRot());
        return new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
    }

    private static void grantBoltCharge(ServerPlayer p, LivingEntity sampleTarget, int stacksToAdd) {
        long now = p.level().getGameTime();
        int cur = ActiveStatusEngine.stacks(p, StatusType.BOLT_CHARGE, now);
        if (cur + stacksToAdd >= 10 && sampleTarget != null) {
            ActiveStatusEngine.remove(p, StatusType.BOLT_CHARGE);
            Vec3 c = center(sampleTarget);
            cue(p, "arc", Kind.TRACE, c.add(0, 7.0, 0), c, 1.8f);
            burst(p, "arc", c, 3.2f);
            for (LivingEntity foe : near(p, c, 4.5)) {
                hit(p, foe, "arc", 22.0f);
                ActiveStatusEngine.apply(p, foe, StatusType.JOLT, 1, 140);
            }
        } else {
            ActiveStatusEngine.apply(p, p, StatusType.BOLT_CHARGE, stacksToAdd, 240);
        }
    }

    static boolean cast(ServerPlayer p, Action a) {
        Vec3 start = p.getEyePosition(), aim = p.getLookAngle().normalize(), foot = p.position().add(0, .12, 0);
        long now = p.level().getGameTime();
        String cat = a.definition.category();
        p.getPersistentData().putString("aa_last_cast_cat", cat);
        p.getPersistentData().putString("aa_last_cast_id", a.definition.id());
        p.getPersistentData().putLong("aa_slice_until", now + 160L);

        if (SubclassCombatEngine.hasAspectOrFragment(p, "into_the_fray") && ("strand".equals(a.element()) || "class".equals(cat))) {
            ActiveStatusEngine.apply(p, p, StatusType.WOVEN_MAIL, 1, 140);
        }

        ItemStack held = p.getMainHandItem();
        if (held.getItem() instanceof DestinyGunItem dg) {
            if ("grenade".equals(cat) && WeaponPerkRegistry.hasActivePerkAnywhere(held, dg.spec, 311)) {
                accelerateReload(p, true);
            } else if ("melee".equals(cat) && WeaponPerkRegistry.hasActivePerkAnywhere(held, dg.spec, 312)) {
                GunDataHelper.setLong(held, "d2_pug_exp", now + 100L);
            }
        }

        switch (a) {
            case SOLAR_GRENADE, THERMITE_GRENADE, HEALING_GRENADE, SWARM_GRENADE, GUNPOWDER_GAMBLE,
                 PULSE_GRENADE, FLASHBANG, LUMINOUS_MOTH_CAGE, VORTEX_GRENADE, SCATTER_GRENADE,
                 SUPPRESSOR_GRENADE, DUSKFIELD_GRENADE, COLDSNAP_GRENADE, GLACIER_GRENADE,
                 SHACKLE_GRENADE, THREADLING_GRENADE, WHIRLING_MAELSTROM,
                 FREEZING_SINGULARITY, HAILFIRE_SPIKE, ELECTRIFIED_SNARE,
                 NOVA_BOMB_CATACLYSM, SILENCE_AND_SQUALL ->
                    AbilityWorld.throwShot(p, a, start, aim, true);

            case STRAND_GRAPPLE -> {
                var hit = p.level().clip(new ClipContext(start, start.add(aim.scale(18.0)),
                        ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
                Vec3 anchor = hit.getLocation();
                cue(p, "strand", Kind.TRACE, start, anchor, 1.2f);
                Vec3 pull = anchor.subtract(start).normalize().scale(1.55).add(0, 0.36, 0);
                move(p, pull);
                p.fallDistance = 0.0f;
                ActiveStatusEngine.apply(p, p, StatusType.WOVEN_MAIL, 1, 120);
                AbilityWorld.field(p, a, start, aim, 22);
            }

            case THROWING_HAMMER -> {
                ActiveStatusEngine.apply(p, p, StatusType.RADIANT, 1, 140);
                AbilityWorld.throwShot(p, a, start, aim, false);
            }
            case SHIELD_THROW, POCKET_SINGULARITY, PENUMBRAL_BLAST, WITHERING_BLADE, THREADED_SPIKE, ARCANE_NEEDLE ->
                    AbilityWorld.throwShot(p, a, start, aim, false);

            case CONSECRATION_SLAM -> {
                move(p, aim.multiply(1, 0, 1).normalize().scale(0.85).add(0, 0.42, 0));
                p.fallDistance = 0.0f;
                Vec3 side = aim.cross(new Vec3(0, 1, 0)).normalize();
                for (int i = -1; i <= 1; i++) {
                    Vec3 end = start.add(aim.add(side.scale(0.22 * i)).normalize().scale(5.5));
                    cue(p, "solar", Kind.TRACE, start, end, 1.1f);
                }
                for (var e : near(p, start, 5.8)) {
                    if (center(e).subtract(start).normalize().dot(aim) < 0.45) continue;
                    hit(p, e, "solar", 9.5f);
                    ActiveStatusEngine.apply(p, e, StatusType.SCORCH, 65, 140);
                }
                AbilityWorld.field(p, a, foot, horizontal(p), 14);
            }
            case LIGHTNING_SURGE -> {
                var clip = p.level().clip(new ClipContext(start, start.add(aim.scale(8.5)),
                        ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
                Vec3 dest = clip.getLocation().subtract(aim.scale(0.6));
                cue(p, "arc", Kind.TRACE, start, dest, 1.6f);
                p.teleportTo(dest.x, dest.y, dest.z);
                p.fallDistance = 0.0f;
                ActiveStatusEngine.apply(p, p, StatusType.AMPLIFIED, 1, 200);
                cue(p, "arc", Kind.RING, dest, dest, 4.5f);
                burst(p, "arc", dest, 2.8f);
                List<LivingEntity> foes = near(p, dest, 4.8);
                for (var e : foes) {
                    hit(p, e, "arc", 14.5f);
                    ActiveStatusEngine.apply(p, e, StatusType.JOLT, 1, 140);
                }
                if (!foes.isEmpty()) grantBoltCharge(p, foes.getFirst(), 3);
            }
            case BALLISTIC_SLAM -> {
                move(p, aim.scale(1.65).add(0, -0.55, 0));
                p.fallDistance = 0.0f;
                AbilityWorld.field(p, a, foot, aim, 16);
            }
            case FLECHETTE_STORM -> {
                move(p, new Vec3(0, 0.58, 0));
                p.fallDistance = 0.0f;
                Vec3 side = aim.cross(new Vec3(0, 1, 0)).normalize();
                for (int i = -2; i <= 2; i++) {
                    AbilityWorld.throwShot(p, Action.ARCANE_NEEDLE, start, aim.add(side.scale(0.11 * i)).normalize(), false);
                }
            }
            case NECROTIC_WAVE -> {
                cue(p, "strand", Kind.RING, start.add(aim.scale(2.2)), start.add(aim.scale(2.2)), 3.8f);
                for (var e : near(p, start, 6.5)) {
                    if (center(e).subtract(start).normalize().dot(aim) < 0.42) continue;
                    hit(p, e, "strand", 11.5f);
                    ActiveStatusEngine.apply(p, e, StatusType.NECROTIC, 3, 180);
                }
            }

            case INCINERATOR_SNAP, PRISM_CLEAVE -> {
                cone(p, a, start, aim, false);
                if (a == Action.PRISM_CLEAVE) AbilityWorld.field(p, a, start, aim, 12);
            }
            case THUNDERCLAP -> {
                cue(p, "arc", Kind.RING, foot, foot, 1.35f);
                AbilityWorld.field(p, a, start, aim, 10);
            }
            case SHIVER_STRIKE -> {
                Vec3 dash = aim.multiply(1, .35, 1).normalize();
                move(p, dash.scale(1.15));
                AbilityWorld.field(p, a, start, dash, 6);
            }
            case CHAIN_LIGHTNING, STORM_SNARE -> {
                var primary = near(p, start, 6.0).stream()
                        .filter(e -> center(e).subtract(start).normalize().dot(aim) > .48).findFirst();
                if (primary.isEmpty()) return false;
                LivingEntity e = primary.get();
                if (a == Action.STORM_SNARE) {
                    ActiveStatusEngine.apply(p, e, StatusType.SUSPEND, 1, 80);
                    cue(p, "strand", Kind.TRACE, start, center(e), 1);
                }
                ActiveStatusEngine.apply(p, e, StatusType.JOLT, 1, 120);
                grantBoltCharge(p, e, 2);
                chain(p, e, start, "arc", a == Action.CHAIN_LIGHTNING ? 9.5f : 7.5f, 3);
            }

            case MARKSMANS_DODGE, GAMBLERS_DODGE, ACROBATS_DODGE, THRUSTER -> {
                Vec3 velocity = p.getDeltaMovement().multiply(1, 0, 1);
                Vec3 dir = velocity.lengthSqr() > .008 ? velocity.normalize() : horizontal(p);
                double boost = a == Action.THRUSTER ? 1.25 : 0.96;
                move(p, dir.scale(boost).add(0, a == Action.ACROBATS_DODGE ? .34 : .12, 0));
                cue(p, a.element(), Kind.BLINK_OUT, foot, foot, .95f);
                if (a == Action.MARKSMANS_DODGE) {
                    accelerateReload(p, true);
                } else if (a == Action.ACROBATS_DODGE) {
                    for (var ally : p.serverLevel().players()) {
                        if (friendly(p, ally) && ally.distanceToSqr(p) <= 64.0) {
                            ActiveStatusEngine.apply(p, ally, StatusType.RADIANT, 1, 160);
                        }
                    }
                    p.displayClientMessage(Component.literal("Radiant Active (8s): Anti-Barrier & +25% Weapon Surge.").withStyle(ChatFormatting.GOLD), true);
                } else if (a == Action.THRUSTER) {
                    ActiveStatusEngine.apply(p, p, StatusType.BOLT_CHARGE, 2, 200);
                    for (var e : near(p, start, 3.8)) {
                        ActiveStatusEngine.apply(p, e, StatusType.JOLT, 1, 90);
                    }
                } else if (!near(p, start, 7.5).isEmpty()) {
                    SubclassCombatEngine.refreshMelee(p);
                }
            }
            case PHOENIX_DIVE -> {
                move(p, new Vec3(0, -1.15, 0));
                p.fallDistance = 0.0f;
                cue(p, "solar", Kind.RING, foot, foot, 4.5f);
                burst(p, "solar", foot, 2.5f);
                for (var ally : p.serverLevel().players()) {
                    if (friendly(p, ally) && ally.distanceToSqr(p) <= 49.0) {
                        ActiveStatusEngine.apply(p, ally, StatusType.CURE, 2, 45);
                        ActiveStatusEngine.apply(p, ally, StatusType.RESTORATION, 1, 120);
                    }
                }
                for (var e : near(p, foot.add(0, 0.8, 0), 4.8)) {
                    hit(p, e, "solar", 9.5f);
                    ActiveStatusEngine.apply(p, e, StatusType.SCORCH, 50, 120);
                }
            }
            case BLEAK_WATCHER -> {
                Vec3 turretPos = p.level().clip(new ClipContext(start, start.add(aim.scale(10.0)),
                        ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getLocation().add(0, 0.4, 0);
                burst(p, "stasis", turretPos, 1.4f);
                AbilityWorld.field(p, a, turretPos, horizontal(p), 240);
            }
            case VOID_SOUL -> {
                Vec3 soulPos = p.level().clip(new ClipContext(start, start.add(aim.scale(14.0)),
                        ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getLocation().add(0, 0.5, 0);
                cue(p, "void", Kind.TRACE, start, soulPos, 1.1f);
                AbilityWorld.field(p, a, soulPos, horizontal(p), 200);
            }
            case HELLION_MORTAR -> {
                ActiveStatusEngine.apply(p, p, StatusType.RADIANT, 1, 160);
                AbilityWorld.field(p, a, foot, horizontal(p), 240);
            }
            case HAZARDOUS_VOLLEY -> {
                Vec3 back = horizontal(p).scale(-0.9).add(0, 0.24, 0);
                move(p, back);
                cue(p, "solar", Kind.BLINK_OUT, foot, foot, 1.0f);
                var foes = near(p, start, 18.0);
                for (int i = 0; i < 4; i++) {
                    Vec3 dir = aim.yRot((i - 1.5f) * 0.12f).add(0, 0.16, 0).normalize();
                    var rkt = FrontierProjectile.launch(p.serverLevel(), p, start.add(0, 0.2, 0), dir, 0.95f, 9.5f, 1, 8, 2.2f);
                    if (!foes.isEmpty()) rkt.target(foes.get(i % foes.size()));
                }
            }
            case HEALING_RIFT, EMPOWERING_RIFT -> AbilityWorld.field(p, a, foot, horizontal(p), 160);
            case TOWERING_BARRICADE, RALLY_BARRICADE -> {
                Vec3 forward = horizontal(p), end = foot.add(forward.scale(1.8));
                if (p.level().clip(new ClipContext(foot.add(0, .5, 0), end.add(0, .5, 0),
                        ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getType() != HitResult.Type.MISS) return false;
                AbilityWorld.field(p, a, end, forward, a == Action.TOWERING_BARRICADE ? 160 : 140);
            }

            // --- Supers ---
            case GOLDEN_GUN -> {
                boolean nighthawk = ArmorEffects.isWearingExotic(p, ArmorPiece.CELESTIAL_NIGHTHAWK);
                float baseShot = nighthawk ? 120.0f : 34.0f;
                int shots = nighthawk ? 1 : 3;
                ActiveStatusEngine.apply(p, p, StatusType.RADIANT, 1, 200);
                ServerBallisticsEngine.playSound(p.level(), p.getX(), p.getY(), p.getZ(), "item.trident.thunder", 1.0f, 1.55f);
                var candidates = near(p, start, 38.0).stream()
                        .filter(e -> center(e).subtract(start).normalize().dot(aim) > (nighthawk ? 0.78 : 0.62))
                        .toList();
                if (candidates.isEmpty()) {
                    Vec3 end = p.level().clip(new ClipContext(start, start.add(aim.scale(38.0)),
                            ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getLocation();
                    cue(p, "solar", Kind.TRACE, start, end, 2.0f);
                    burst(p, "solar", end, 2.6f);
                } else {
                    for (int i = 0; i < shots; i++) {
                        LivingEntity v = candidates.get(i % candidates.size());
                        if (!v.isAlive()) {
                            v = candidates.stream().filter(LivingEntity::isAlive).findFirst().orElse(v);
                        }
                        cue(p, "solar", Kind.TRACE, start, center(v), 2.0f);
                        hit(p, v, "solar", baseShot);
                        ActiveStatusEngine.apply(p, v, StatusType.SCORCH, 45, 140);
                        burst(p, "solar", center(v), nighthawk ? 3.8f : 2.1f);
                        if (i == shots - 1 && v.isAlive()) {
                            ActiveStatusEngine.triggerIgnition(p, v, now);
                        }
                        if (nighthawk && !v.isAlive() && ArmorEffects.isWearingAwakenedExotic(p, ArmorPiece.CELESTIAL_NIGHTHAWK)) {
                            ServerBallisticsEngine.triggerAoE(p.serverLevel(), p, v.getX(), v.getY(), v.getZ(), 5.0, 22.0f, 1);
                            SubclassCombatEngine.addSuperEnergy(p, 330);
                        }
                    }
                }
            }
            case TWILIGHT_ARSENAL -> {
                Vec3 side = aim.cross(new Vec3(0, 1, 0)).normalize();
                for (int ax = -1; ax <= 1; ax++) {
                    Vec3 axeAim = aim.add(side.scale(ax * 0.14)).normalize();
                    Vec3 hitPt = p.level().clip(new ClipContext(start, start.add(axeAim.scale(26.0)),
                            ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getLocation();
                    cue(p, "void", Kind.TRACE, start, hitPt, 1.8f);
                    cue(p, "void", Kind.RING, hitPt, hitPt, 5.2f);
                    burst(p, "void", hitPt, 3.4f);
                    for (var e : near(p, hitPt, 5.5)) {
                        move(e, hitPt.subtract(e.position()).scale(0.45).add(0, 0.22, 0));
                        ActiveStatusEngine.apply(p, e, StatusType.WEAKEN, 2, 200);
                        ActiveStatusEngine.apply(p, e, StatusType.VOLATILE, 1, 200);
                        hit(p, e, "void", 30.0f);
                    }
                }
            }
            case STORMS_EDGE -> {
                Vec3 strikePt = p.level().clip(new ClipContext(start, start.add(aim.scale(18.0)),
                        ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getLocation().subtract(aim.scale(0.8));
                cue(p, "arc", Kind.TRACE, start, strikePt, 2.2f);
                p.teleportTo(strikePt.x, strikePt.y, strikePt.z);
                p.fallDistance = 0.0f;
                ActiveStatusEngine.apply(p, p, StatusType.AMPLIFIED, 1, 240);
                effect(p, MobEffects.DAMAGE_RESISTANCE, 80, 2);
                cue(p, "arc", Kind.RING, strikePt, strikePt, 7.5f);
                burst(p, "arc", strikePt, 4.5f);
                for (var e : near(p, strikePt, 7.5)) {
                    hit(p, e, "arc", 54.0f);
                    ActiveStatusEngine.apply(p, e, StatusType.JOLT, 1, 200);
                }
            }
            case NEEDLESTORM -> {
                var foes = near(p, start, 24.0);
                Vec3 impactCenter = p.level().clip(new ClipContext(start, start.add(aim.scale(20.0)),
                        ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getLocation();
                for (int n = 0; n < 9; n++) {
                    Vec3 pt = !foes.isEmpty() ? center(foes.get(n % foes.size()))
                            : impactCenter.add((n - 4) * 0.65, 0.2, ((n % 3) - 1) * 0.65);
                    cue(p, "strand", Kind.TRACE, start, pt, 1.35f);
                    burst(p, "strand", pt, 1.9f);
                }
                for (var e : near(p, impactCenter, 7.2)) {
                    hit(p, e, "strand", 42.0f);
                    ActiveStatusEngine.apply(p, e, StatusType.UNRAVEL, 1, 200);
                }
                for (int t = 0; t < 5; t++) {
                    double ang = 2.0 * Math.PI * t / 5.0;
                    var th = FrontierProjectile.launch(p.serverLevel(), p, impactCenter.add(0, 0.4, 0),
                            new Vec3(Math.cos(ang), 0.35, Math.sin(ang)).normalize(), 0.82f, 11.0f, 5, 8, 1.8f);
                    if (!foes.isEmpty()) th.target(foes.get(t % foes.size()));
                }
            }
            case THUNDERCRASH -> {
                move(p, aim.scale(2.5).add(0, 0.45, 0));
                p.fallDistance = 0.0f;
                ActiveStatusEngine.apply(p, p, StatusType.AMPLIFIED, 1, 240);
                effect(p, MobEffects.DAMAGE_RESISTANCE, 60, 3);
                AbilityWorld.field(p, a, foot, aim, 32);
            }
            case WARD_OF_DAWN -> {
                ActiveStatusEngine.apply(p, p, StatusType.VOID_OVERSHIELD, 1, 300);
                ActiveStatusEngine.apply(p, p, StatusType.WEAPONS_OF_LIGHT, 1, 300);
                AbilityWorld.field(p, a, foot, horizontal(p), 300);
            }
            case WELL_OF_RADIANCE -> {
                ActiveStatusEngine.apply(p, p, StatusType.RADIANT, 1, 300);
                ActiveStatusEngine.apply(p, p, StatusType.RESTORATION, 2, 300);
                AbilityWorld.field(p, a, foot, horizontal(p), 300);
            }
            case SONG_OF_FLAME -> {
                ActiveStatusEngine.apply(p, p, StatusType.RADIANT, 1, 280);
                ActiveStatusEngine.apply(p, p, StatusType.SONG_OF_FLAME_BUFF, 1, 280);
                p.getPersistentData().putLong("aa_song_of_flame_until", now + 280L);
                AbilityWorld.field(p, a, foot, horizontal(p), 280);
            }
        }
        return true;
    }

    static void cone(ServerPlayer p, Action a, Vec3 at, Vec3 aim, boolean after) {
        boolean snap = a == Action.INCINERATOR_SNAP;
        String el = snap || after ? "solar" : a == Action.THUNDERCLAP ? "arc" : "stasis";
        double range = a == Action.THUNDERCLAP ? 7.2 : 5.6;
        long now = p.level().getGameTime();
        Vec3 side = aim.cross(new Vec3(0, 1, 0)).normalize();
        for (int i = -2; i <= 2; i++) {
            Vec3 end = at.add(aim.add(side.scale(.22 * i)).normalize().scale(range));
            var ray = p.level().clip(new ClipContext(at, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
            cue(p, el, Kind.TRACE, at, ray.getLocation(), 1);
        }
        List<LivingEntity> struck = near(p, at, range);
        LivingEntity firstArc = null;
        for (var e : struck) {
            if (center(e).subtract(at).normalize().dot(aim) < .55) continue;
            hit(p, e, el, a == Action.THUNDERCLAP ? 15.0f : after ? 10.0f : 9.5f);
            if (el.equals("solar")) {
                ActiveStatusEngine.apply(p, e, StatusType.SCORCH, 60, 120);
                if (e.isAlive()) {
                    ActiveStatusEngine.triggerIgnition(p, e, now);
                }
            } else if (el.equals("stasis")) {
                freeze(p, e, 80);
            } else {
                ActiveStatusEngine.apply(p, e, StatusType.JOLT, 1, 120);
                move(e, aim.scale(.95).add(0, .25, 0));
                if (firstArc == null) firstArc = e;
            }
        }
        if (firstArc != null) grantBoltCharge(p, firstArc, 3);
    }

    static void chain(ServerPlayer p, LivingEntity first, Vec3 from, String el, float damage, int count) {
        Set<UUID> struck = new HashSet<>();
        LivingEntity e = first;
        for (int i = 0; i < count && e != null; i++) {
            Vec3 end = center(e);
            cue(p, el, Kind.TRACE, from, end, 1);
            hit(p, e, el, i == 0 ? damage : damage * .75f);
            ActiveStatusEngine.apply(p, e, StatusType.JOLT, 1, 100);
            struck.add(e.getUUID());
            from = end;
            e = near(p, end, 5.8).stream().filter(v -> !struck.contains(v.getUUID())).findFirst().orElse(null);
        }
    }

    static void accelerateReload(ServerPlayer p, boolean start) {
        var stack = p.getMainHandItem();
        if (com.jax.destiny2mc.cleanroom.spec.CleanroomProfileResolver.isCleanroomGun(stack)) {
            com.jax.destiny2mc.cleanroom.state.CleanroomServerEngine.advanceOrCompleteReload(p, stack, start);
            return;
        }
        if (!(stack.getItem() instanceof DestinyGunItem gun)) return;
        var prog = WeaponPrograms.server(gun.spec);
        if (prog != null && prog.feed() == WeaponProgram.Feed.CAPACITOR) return;
        long tick = p.level().getGameTime(), end = GunDataHelper.getLong(stack, "d2_rel_end");
        if (start && end <= tick && GunDataHelper.getMag(stack, gun.spec) < WeaponPerkRegistry.getEffectiveMagSize(stack, gun.spec))
            GunDataHelper.setLong(stack, "d2_rel_end", Math.max(1, tick));
        else if (end > tick) GunDataHelper.setLong(stack, "d2_rel_end", start ? tick : Math.max(tick + 1, end - 3));
    }
}
