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
import com.jax.destiny2mc.progression.VoidBoundCombatEngine;
import com.jax.destiny2mc.tenno.abilities.WarframeAbilityId;
import com.jax.destiny2mc.tenno.abilities.WarframeActiveAbilities;
import com.jax.destiny2mc.tenno.mods.ModCollection;
import com.jax.destiny2mc.tenno.mods.WeaponMod;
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
 * Shared targeting, 4-Status Primer+Detonator execution, weapon-perk synergies (Slice, Demolitionist, Pugilist),
 * and combat resolution for all 71 Energy Binder Slot 1-4 abilities.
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

        ElementalPrimerEngine.tryDetonatePrimedTarget(p, e, data.getString("aa_last_cast_id"), element);

        boolean wasAlive = e.isAlive();
        e.invulnerableTime = 0;
        e.hurt(p.damageSources().playerAttack(p), finalDmg);
        com.jax.destiny2mc.vendor.VendorBountyState.recordCombatEvent(p, p.getMainHandItem(), e, false, wasAlive && !e.isAlive(), true);

        if (wasAlive && !e.isAlive() && "grenade".equals(p.getPersistentData().getString("aa_last_cast_cat"))
                && ArmorEffects.isWearingAwakenedExotic(p, ArmorPiece.THE_ARMAMENTARIUM)) {
            p.serverLevel().addFreshEntity(new ItemEntity(p.serverLevel(), e.getX(), e.getY() + 0.3, e.getZ(),
                    new ItemStack(ProgressionItems.item(ProgressionItems.ENERGY_ORB), 1)));
        }
    }

    static void effect(LivingEntity e, Holder<MobEffect> type, int ticks, int amp) {
        e.addEffect(new MobEffectInstance(type, ticks, amp, false, true, true));
    }

    static void chill(LivingEntity e, int ticks, int amp) {
        effect(e, MobEffects.MOVEMENT_SLOWDOWN, ticks, amp);
        e.setTicksFrozen(Math.min(230, e.getTicksFrozen() + ticks));
        ElementalPrimerEngine.applyStatus(null, e, ElementalPrimerEngine.StatusVerb.SLOW_FREEZE, ticks);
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

    static boolean cast(ServerPlayer p, Action a) {
        Vec3 start = p.getEyePosition(), aim = p.getLookAngle().normalize(), foot = p.position().add(0, .12, 0);
        long now = p.level().getGameTime();
        String cat = a.definition.category();
        p.getPersistentData().putString("aa_last_cast_cat", cat);
        // Activate Slice (313) weapon perk window for 8s on any ability cast!
        p.getPersistentData().putLong("aa_slice_until", now + 160L);

        // Into the Fray Aspect: Strand or Class casts grant Woven Mail
        if (BinderState.hasPassive(p, "into_the_fray") && ("strand".equals(a.element()) || "class".equals(cat))) {
            effect(p, MobEffects.DAMAGE_RESISTANCE, 140, 0);
            p.setAbsorptionAmount(Math.max(p.getAbsorptionAmount(), 4.0f));
        }

        // Weapon Trait Synergies: Demolitionist (311) & Pugilist (312)
        ItemStack held = p.getMainHandItem();
        if (held.getItem() instanceof DestinyGunItem dg) {
            int t1 = WeaponPerkRegistry.getActivePerk(held, dg.spec, 2);
            if ("grenade".equals(cat) && t1 == 311) {
                accelerateReload(p, true);
            } else if ("melee".equals(cat) && t1 == 312) {
                GunDataHelper.setLong(held, "d2_pug_exp", now + 100L);
            }
        }

        switch (a) {
            case SOLAR_GRENADE, THERMITE_GRENADE, HEALING_GRENADE, SWARM_GRENADE, GUNPOWDER_GAMBLE,
                 PULSE_GRENADE, FLASHBANG, LUMINOUS_MOTH_CAGE, VORTEX_GRENADE, SCATTER_GRENADE,
                 SUPPRESSOR_GRENADE, DUSKFIELD_GRENADE, COLDSNAP_GRENADE, GLACIER_GRENADE,
                 SHACKLE_GRENADE, THREADLING_GRENADE, WHIRLING_MAELSTROM, LARVA, ENSNARE,
                 FREEZING_SINGULARITY, HAILFIRE_SPIKE, NOVA_BOMB_CATACLYSM, SILENCE_AND_SQUALL ->
                    AbilityWorld.throwShot(p, a, start, aim, true);

            case STRAND_GRAPPLE -> {
                var hit = p.level().clip(new ClipContext(start, start.add(aim.scale(18.0)),
                        ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
                Vec3 anchor = hit.getLocation();
                cue(p, "strand", Kind.TRACE, start, anchor, 1.2f);
                Vec3 pull = anchor.subtract(start).normalize().scale(1.55).add(0, 0.36, 0);
                move(p, pull);
                p.fallDistance = 0.0f;
                AbilityWorld.field(p, a, start, aim, 22);
            }

            case THROWING_HAMMER -> {
                p.getPersistentData().putLong("aa_radiant_until", now + 140L);
                AbilityWorld.throwShot(p, a, start, aim, false);
            }
            case SHIELD_THROW, POCKET_SINGULARITY, PENUMBRAL_BLAST, WITHERING_BLADE, THREADED_SPIKE, ARCANE_NEEDLE ->
                    AbilityWorld.throwShot(p, a, start, aim, false);

            case CONSECRATION_SLAM -> {
                move(p, aim.multiply(1, 0, 1).normalize().scale(0.85).add(0, 0.42, 0));
                p.fallDistance = 0.0f;
                cone(p, Action.INCINERATOR_SNAP, start, aim, false);
                AbilityWorld.field(p, a, foot, horizontal(p), 14);
            }
            case LIGHTNING_SURGE -> {
                var clip = p.level().clip(new ClipContext(start, start.add(aim.scale(8.5)),
                        ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
                Vec3 dest = clip.getLocation().subtract(aim.scale(0.6));
                cue(p, "arc", Kind.TRACE, start, dest, 1.6f);
                p.teleportTo(dest.x, dest.y, dest.z);
                p.fallDistance = 0.0f;
                cue(p, "arc", Kind.RING, dest, dest, 4.5f);
                burst(p, "arc", dest, 2.8f);
                for (var e : near(p, dest, 4.8)) {
                    hit(p, e, "arc", 13.5f);
                    ElementalPrimerEngine.applyStatus(p, e, ElementalPrimerEngine.StatusVerb.JOLT, 140);
                }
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
                for (int i = -1; i <= 1; i++) {
                    AbilityWorld.throwShot(p, Action.ARCANE_NEEDLE, start, aim.add(side.scale(0.14 * i)).normalize(), false);
                }
            }
            case NECROTIC_WAVE -> {
                cue(p, "strand", Kind.RING, start.add(aim.scale(2.2)), start.add(aim.scale(2.2)), 3.6f);
                for (var e : near(p, start, 6.2)) {
                    if (center(e).subtract(start).normalize().dot(aim) < 0.45) continue;
                    hit(p, e, "strand", 10.5f);
                    effect(e, MobEffects.POISON, 140, 1);
                    effect(e, MobEffects.WITHER, 100, 0);
                    ElementalPrimerEngine.applyStatus(p, e, ElementalPrimerEngine.StatusVerb.NECROTIC, 160);
                }
            }

            case SLASH_DASH -> WarframeActiveAbilities.castFromBinder(p, WarframeAbilityId.EXCALIBUR_SLASH_DASH);

            case TEMPEST_BARRAGE, VIRAL_PLUME -> {
                var ray = p.level().clip(new ClipContext(start, start.add(aim.scale(22.0)),
                        ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
                Vec3 impact = ray.getLocation();
                String el = a == Action.TEMPEST_BARRAGE ? "arc" : "strand";
                cue(p, el, Kind.RING, impact, impact, 4.2f);
                burst(p, el, impact, 2.5f);
                for (var e : near(p, impact, 5.0)) {
                    hit(p, e, el, 9.0f);
                    e.getPersistentData().putLong("aa_howl_weaken_until", now + 200L);
                    ElementalPrimerEngine.applyStatus(p, e,
                            a == Action.TEMPEST_BARRAGE ? ElementalPrimerEngine.StatusVerb.CORROSIVE : ElementalPrimerEngine.StatusVerb.VIRAL,
                            180);
                    if (a == Action.VIRAL_PLUME) effect(e, MobEffects.WITHER, 120, 0);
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
                move(p, dash.scale(1.1));
                AbilityWorld.field(p, a, start, dash, 6);
            }
            case CHAIN_LIGHTNING, STORM_SNARE -> {
                var primary = near(p, start, 5.5).stream()
                        .filter(e -> center(e).subtract(start).normalize().dot(aim) > .50).findFirst();
                if (primary.isEmpty()) return false;
                LivingEntity e = primary.get();
                if (a == Action.STORM_SNARE) {
                    effect(e, MobEffects.LEVITATION, 30, 0);
                    cue(p, "strand", Kind.TRACE, start, center(e), 1);
                }
                ElementalPrimerEngine.applyStatus(p, e, ElementalPrimerEngine.StatusVerb.JOLT, 100);
                chain(p, e, start, "arc", a == Action.CHAIN_LIGHTNING ? 8 : 6, 3);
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
                    p.getPersistentData().putLong("aa_radiant_until", now + 160L);
                    p.displayClientMessage(Component.literal("Radiant Active (8s) — Anti-Barrier & +20% Surge!").withStyle(ChatFormatting.GOLD), true);
                } else if (a == Action.THRUSTER) {
                    for (var e : near(p, start, 3.8)) {
                        ElementalPrimerEngine.applyStatus(p, e, ElementalPrimerEngine.StatusVerb.JOLT, 80);
                    }
                } else if (!near(p, start, 7).isEmpty()) {
                    BinderState.refreshMelee(p);
                }
            }
            case PHOENIX_DIVE -> {
                move(p, new Vec3(0, -1.15, 0));
                p.fallDistance = 0.0f;
                p.heal(6.0f);
                effect(p, MobEffects.REGENERATION, 100, 1);
                cue(p, "solar", Kind.RING, foot, foot, 4.5f);
                burst(p, "solar", foot, 2.5f);
                for (var ally : p.serverLevel().players()) {
                    if (friendly(p, ally) && ally.distanceToSqr(p) <= 36.0) {
                        ally.heal(5.0f);
                        effect(ally, MobEffects.REGENERATION, 80, 0);
                    }
                }
                for (var e : near(p, foot.add(0, 0.8, 0), 4.6)) {
                    hit(p, e, "solar", 8.5f);
                    e.igniteForSeconds(4);
                    ElementalPrimerEngine.applyStatus(p, e, ElementalPrimerEngine.StatusVerb.SCORCH, 120);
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
                p.getPersistentData().putLong("aa_radiant_until", now + 160L);
                AbilityWorld.field(p, a, foot, horizontal(p), 240);
            }
            case HAZARDOUS_VOLLEY -> {
                Vec3 back = horizontal(p).scale(-0.9).add(0, 0.24, 0);
                move(p, back);
                cue(p, "solar", Kind.BLINK_OUT, foot, foot, 1.0f);
                var foes = near(p, start, 18.0);
                for (int i = 0; i < 4; i++) {
                    Vec3 dir = aim.yRot((i - 1.5f) * 0.12f).add(0, 0.16, 0).normalize();
                    var rkt = FrontierProjectile.launch(p.serverLevel(), p, start.add(0, 0.2, 0), dir, 0.95f, 8.5f, 1, 8, 2.0f);
                    if (!foes.isEmpty()) rkt.target(foes.get(i % foes.size()));
                }
            }

            case ROAR -> {
                p.getPersistentData().putLong("aa_roar_until", now + 400L);
                cue(p, "solar", Kind.RING, foot, foot, 5.0f);
                for (var ally : p.serverLevel().players()) {
                    if (friendly(p, ally) && ally.distanceToSqr(p) <= 100.0) {
                        ally.getPersistentData().putLong("aa_roar_until", now + 400L);
                        effect(ally, MobEffects.DAMAGE_BOOST, 400, 0);
                    }
                }
            }
            case GLOOM -> {
                boolean next = !p.getPersistentData().getBoolean("aa_gloom_active");
                p.getPersistentData().putBoolean("aa_gloom_active", next);
                cue(p, "void", Kind.RING, foot, foot, 4.5f);
                if (next) {
                    AbilityWorld.field(p, a, foot, horizontal(p), 360);
                    p.displayClientMessage(Component.literal("Gloom Aura Active (Slow + 5% Weapon Lifesteal)").withStyle(ChatFormatting.DARK_PURPLE), true);
                } else {
                    p.displayClientMessage(Component.literal("Gloom Aura Deactivated").withStyle(ChatFormatting.GRAY), true);
                }
            }
            case PILLAGE -> {
                cue(p, "arc", Kind.RING, foot, foot, 8.0f);
                int stripped = 0;
                for (var e : near(p, start, 10.0)) {
                    e.getPersistentData().putLong("aa_elem_shield_broken_until", now + 240L);
                    e.getPersistentData().putFloat("CorpusShield", 0.0f);
                    ElementalPrimerEngine.applyStatus(p, e, ElementalPrimerEngine.StatusVerb.MAGNETIC, 120);
                    hit(p, e, "arc", 5.0f);
                    stripped++;
                }
                p.setAbsorptionAmount(Math.min(16.0f, p.getAbsorptionAmount() + Math.max(4.0f, stripped * 2.5f)));
            }
            case HEALING_RIFT, EMPOWERING_RIFT -> AbilityWorld.field(p, a, foot, horizontal(p), 160);
            case TOWERING_BARRICADE, RALLY_BARRICADE -> {
                Vec3 forward = horizontal(p), end = foot.add(forward.scale(1.8));
                if (p.level().clip(new ClipContext(foot.add(0, .5, 0), end.add(0, .5, 0),
                        ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getType() != HitResult.Type.MISS) return false;
                AbilityWorld.field(p, a, end, forward, a == Action.TOWERING_BARRICADE ? 160 : 140);
            }

            // --- Slot 4: 180s Ultimates / Supers ---
            case GOLDEN_GUN -> {
                boolean nighthawk = ArmorEffects.isWearingExotic(p, ArmorPiece.CELESTIAL_NIGHTHAWK);
                float baseShot = nighthawk ? 96.0f : 28.0f;
                int shots = nighthawk ? 1 : 3;
                ServerBallisticsEngine.playSound(p.level(), p.getX(), p.getY(), p.getZ(), "item.trident.thunder", 0.9f, 1.55f);
                var candidates = near(p, start, 36.0).stream()
                        .filter(e -> center(e).subtract(start).normalize().dot(aim) > (nighthawk ? 0.80 : 0.65))
                        .toList();
                if (candidates.isEmpty()) {
                    Vec3 end = p.level().clip(new ClipContext(start, start.add(aim.scale(36.0)),
                            ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getLocation();
                    cue(p, "solar", Kind.TRACE, start, end, 1.8f);
                    burst(p, "solar", end, 2.2f);
                } else {
                    for (int i = 0; i < Math.min(shots, candidates.size()); i++) {
                        LivingEntity v = candidates.get(i);
                        cue(p, "solar", Kind.TRACE, start, center(v), 1.8f);
                        hit(p, v, "solar", baseShot);
                        v.igniteForSeconds(6);
                        burst(p, "solar", center(v), nighthawk ? 3.5f : 1.8f);
                        if (nighthawk && !v.isAlive() && ArmorEffects.isWearingAwakenedExotic(p, ArmorPiece.CELESTIAL_NIGHTHAWK)) {
                            ServerBallisticsEngine.triggerAoE(p.serverLevel(), p, v.getX(), v.getY(), v.getZ(), 4.5, 18.0f, 1);
                            VoidBoundCombatEngine.siphonBinderCooldowns(p, 1188);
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
                    cue(p, "void", Kind.TRACE, start, hitPt, 1.6f);
                    cue(p, "void", Kind.RING, hitPt, hitPt, 4.8f);
                    burst(p, "void", hitPt, 3.0f);
                    for (var e : near(p, hitPt, 5.2)) {
                        move(e, hitPt.subtract(e.position()).scale(0.42).add(0, 0.2, 0));
                        ElementalPrimerEngine.applyStatus(p, e, ElementalPrimerEngine.StatusVerb.WEAKEN, 180);
                        ElementalPrimerEngine.applyStatus(p, e, ElementalPrimerEngine.StatusVerb.VOLATILE, 180);
                        hit(p, e, "void", 26.0f);
                    }
                }
            }
            case STORMS_EDGE -> {
                Vec3 strikePt = p.level().clip(new ClipContext(start, start.add(aim.scale(18.0)),
                        ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getLocation().subtract(aim.scale(0.8));
                cue(p, "arc", Kind.TRACE, start, strikePt, 2.0f);
                p.teleportTo(strikePt.x, strikePt.y, strikePt.z);
                p.fallDistance = 0.0f;
                effect(p, MobEffects.DAMAGE_RESISTANCE, 60, 2);
                cue(p, "arc", Kind.RING, strikePt, strikePt, 7.2f);
                burst(p, "arc", strikePt, 4.2f);
                for (var e : near(p, strikePt, 7.2)) {
                    hit(p, e, "arc", 44.0f);
                    ElementalPrimerEngine.applyStatus(p, e, ElementalPrimerEngine.StatusVerb.JOLT, 180);
                }
            }
            case NEEDLESTORM -> {
                var foes = near(p, start, 24.0);
                Vec3 impactCenter = p.level().clip(new ClipContext(start, start.add(aim.scale(20.0)),
                        ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getLocation();
                for (int n = 0; n < 7; n++) {
                    Vec3 pt = !foes.isEmpty() ? center(foes.get(n % foes.size()))
                            : impactCenter.add((n - 3) * 0.8, 0.2, ((n % 3) - 1) * 0.8);
                    cue(p, "strand", Kind.TRACE, start, pt, 1.3f);
                    burst(p, "strand", pt, 1.8f);
                }
                for (var e : near(p, impactCenter, 6.8)) {
                    hit(p, e, "strand", 34.0f);
                    ElementalPrimerEngine.applyStatus(p, e, ElementalPrimerEngine.StatusVerb.UNRAVEL, 180);
                }
                for (int t = 0; t < 5; t++) {
                    double ang = 2.0 * Math.PI * t / 5.0;
                    var th = FrontierProjectile.launch(p.serverLevel(), p, impactCenter.add(0, 0.4, 0),
                            new Vec3(Math.cos(ang), 0.35, Math.sin(ang)).normalize(), 0.78f, 9.0f, 5, 8, 1.5f);
                    if (!foes.isEmpty()) th.target(foes.get(t % foes.size()));
                }
            }
            case THUNDERCRASH -> {
                move(p, aim.scale(2.4).add(0, 0.45, 0));
                p.fallDistance = 0.0f;
                effect(p, MobEffects.DAMAGE_RESISTANCE, 50, 3);
                AbilityWorld.field(p, a, foot, aim, 30);
            }
            case WARD_OF_DAWN -> {
                effect(p, MobEffects.ABSORPTION, 300, 3);
                effect(p, MobEffects.DAMAGE_RESISTANCE, 300, 2);
                AbilityWorld.field(p, a, foot, horizontal(p), 300);
            }
            case WELL_OF_RADIANCE -> {
                p.getPersistentData().putLong("aa_radiant_until", now + 300L);
                AbilityWorld.field(p, a, foot, horizontal(p), 300);
            }
            case SONG_OF_FLAME -> {
                p.getPersistentData().putLong("aa_radiant_until", now + 280L);
                p.getPersistentData().putLong("aa_song_of_flame_until", now + 280L);
                effect(p, MobEffects.DAMAGE_RESISTANCE, 280, 1);
                AbilityWorld.field(p, a, foot, horizontal(p), 280);
            }
            case EXALTED_BLADE -> {
                float modScale = 1.0f + 0.15f * countUnlockedPackMods(p, "melee");
                for (int wave = -1; wave <= 1; wave++) {
                    Vec3 dir = aim.yRot(wave * 0.12f);
                    Vec3 end = start.add(dir.scale(16.0));
                    cue(p, "solar", Kind.TRACE, start, end, 1.5f);
                }
                for (var e : near(p, start, 16.0)) {
                    if (center(e).subtract(start).normalize().dot(aim) < 0.55) continue;
                    hit(p, e, "kinetic", 22.0f * modScale);
                    ElementalPrimerEngine.applyStatus(p, e, ElementalPrimerEngine.StatusVerb.SLASH, 120);
                }
            }
            case PEACEMAKER -> {
                float modScale = 1.0f + 0.15f * countUnlockedPackMods(p, "secondary");
                var targets = near(p, start, 22.0);
                if (targets.isEmpty()) return false;
                ServerBallisticsEngine.playSound(p.level(), p.getX(), p.getY(), p.getZ(), "entity.generic.explode", 0.7f, 1.8f);
                for (int i = 0; i < Math.min(8, targets.size() * 2); i++) {
                    LivingEntity v = targets.get(i % targets.size());
                    cue(p, "solar", Kind.TRACE, start, center(v), 1.2f);
                    hit(p, v, "solar", 14.0f * modScale);
                }
            }
            case MOLECULAR_PRIME -> {
                cue(p, "void", Kind.RING, foot, foot, 14.0f);
                for (var e : near(p, start, 16.0)) {
                    chill(e, 240, 2);
                    e.getPersistentData().putLong("aa_mol_prime_until", now + 240L);
                    ElementalPrimerEngine.applyStatus(p, e, ElementalPrimerEngine.StatusVerb.VOLATILE, 240);
                }
            }
        }
        return true;
    }

    private static int countUnlockedPackMods(ServerPlayer p, String packGroup) {
        int unlocked = 0;
        for (WeaponMod mod : WeaponMod.values()) {
            if (mod.forPack(packGroup) && ModCollection.rank(p, mod.id()) >= 0) {
                unlocked++;
            }
        }
        return Math.min(8, unlocked);
    }

    static void cone(ServerPlayer p, Action a, Vec3 at, Vec3 aim, boolean after) {
        boolean snap = a == Action.INCINERATOR_SNAP;
        String el = snap || after ? "solar" : a == Action.THUNDERCLAP ? "arc" : "stasis";
        double range = a == Action.THUNDERCLAP ? 7 : 5.2;
        Vec3 side = aim.cross(new Vec3(0, 1, 0)).normalize();
        for (int i = -2; i <= 2; i++) {
            Vec3 end = at.add(aim.add(side.scale(.22 * i)).normalize().scale(range));
            var ray = p.level().clip(new ClipContext(at, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
            cue(p, el, Kind.TRACE, at, ray.getLocation(), 1);
        }
        for (var e : near(p, at, range)) {
            if (center(e).subtract(at).normalize().dot(aim) < .60) continue;
            hit(p, e, el, a == Action.THUNDERCLAP ? 12 : after ? 7 : 8);
            if (el.equals("solar")) {
                e.igniteForSeconds(4);
                ElementalPrimerEngine.applyStatus(p, e, ElementalPrimerEngine.StatusVerb.SCORCH, 100);
            } else if (el.equals("stasis")) {
                chill(e, 55, 2);
            } else {
                ElementalPrimerEngine.applyStatus(p, e, ElementalPrimerEngine.StatusVerb.JOLT, 100);
                move(e, aim.scale(.9).add(0, .22, 0));
            }
        }
    }

    static void chain(ServerPlayer p, LivingEntity first, Vec3 from, String el, float damage, int count) {
        Set<UUID> struck = new HashSet<>();
        LivingEntity e = first;
        for (int i = 0; i < count && e != null; i++) {
            Vec3 end = center(e);
            cue(p, el, Kind.TRACE, from, end, 1);
            hit(p, e, el, i == 0 ? damage : damage * .75f);
            ElementalPrimerEngine.applyStatus(p, e, ElementalPrimerEngine.StatusVerb.JOLT, 90);
            struck.add(e.getUUID());
            from = end;
            e = near(p, end, 5.5).stream().filter(v -> !struck.contains(v.getUUID())).findFirst().orElse(null);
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
