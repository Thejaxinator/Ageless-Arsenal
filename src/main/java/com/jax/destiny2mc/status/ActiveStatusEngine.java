package com.jax.destiny2mc.status;

import com.jax.destiny2mc.ageless.fx.EffectProfile;
import com.jax.destiny2mc.ageless.fx.GunFxArchetype;
import com.jax.destiny2mc.ageless.fx.VoxelCue;
import com.jax.destiny2mc.ageless.fx.VoxelEffects;
import com.jax.destiny2mc.binder.BinderState;
import com.jax.destiny2mc.binder.FactionEnemies;
import com.jax.destiny2mc.binder.WarframeBinderCatalog;
import com.jax.destiny2mc.frontier.CombatRules;
import com.jax.destiny2mc.item.DestinyGunItem;
import com.jax.destiny2mc.progression.VoidBoundCombatEngine;
import com.jax.destiny2mc.progression.WeaponTierClassifier;
import com.jax.destiny2mc.tenno.abilities.WarframeParticleFx;
import com.jax.destiny2mc.weapon.GunDataHelper;
import com.jax.destiny2mc.weapon.ServerBallisticsEngine;
import com.jax.destiny2mc.weapon.WeaponPerkRegistry;
import com.jax.destiny2mc.weapon.WeaponSpec;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Authoritative server-side combat engine for Destiny Elemental Verbs, Warframe Status Procs,
 * Subclass/Warframe Buffs & Debuffs, Overguard, and Weapon Perk / Exotic Buff tracking.
 */
@EventBusSubscriber(modid = "destiny2mc")
public final class ActiveStatusEngine {
    public static final String NBT_PRIMER_MAP = "AgelessPrimerStatuses";
    public static final String NBT_VANGUARD_LIST = "VanguardCustomStatuses";
    public static final String NBT_OVERGUARD = "AgelessOverguard";
    public static final String NBT_OVERGUARD_GATE = "AgelessOverguardGateUntil";

    private static final Map<LivingEntity, EnumMap<StatusType, StatusInstance>> STORE = new WeakHashMap<>();

    private ActiveStatusEngine() {}

    private static EnumMap<StatusType, StatusInstance> mapOf(LivingEntity entity) {
        return STORE.computeIfAbsent(entity, k -> new EnumMap<>(StatusType.class));
    }

    public static float getOverguard(LivingEntity entity) {
        if (entity == null) return 0f;
        return Math.max(0f, entity.getPersistentData().getFloat(NBT_OVERGUARD));
    }

    public static void addOverguard(LivingEntity entity, float amount, float cap) {
        if (entity == null || entity.level().isClientSide() || amount <= 0f) return;
        float next = Math.min(Math.max(cap, getOverguard(entity)), getOverguard(entity) + amount);
        entity.getPersistentData().putFloat(NBT_OVERGUARD, next);
        int stacks = Math.clamp(Math.round(next), 1, StatusType.OVERGUARD.maxStacks());
        applyRaw(null, entity, StatusType.OVERGUARD, stacks, 400, next, true);
    }

    public static void apply(@Nullable ServerPlayer source, LivingEntity target, StatusType type,
                             int stacksToAdd, int durationTicks) {
        apply(source, target, type, stacksToAdd, durationTicks, 1.0f);
    }

    public static void apply(@Nullable ServerPlayer source, LivingEntity target, StatusType type,
                             int stacksToAdd, int durationTicks, float potency) {
        applyRaw(source, target, type, stacksToAdd, durationTicks, potency, false);
    }

    private static void applyRaw(@Nullable ServerPlayer source, LivingEntity target, StatusType type,
                                 int stacksToAdd, int durationTicks, float potency, boolean forceSetStacks) {
        if (target == null || type == null || !target.isAlive() || target.level().isClientSide()) return;

        // Overguard grants complete immunity to hostile debuffs and elemental procs
        if (!type.isBeneficial() && getOverguard(target) > 0.05f) {
            return;
        }

        long now = target.level().getGameTime();
        int dur = Math.max(20, durationTicks);
        float effPotency = potency;

        // Saryn Passive: Potent Contagion (+25% status duration, +15% periodic DoT potency)
        if (source != null && source != target && !type.isBeneficial()
                && BinderState.hasPassive(source, WarframeBinderCatalog.PASSIVE_SARYN)) {
            dur = Math.round(dur * 1.25f);
            effPotency *= 1.15f;
        }
        // Dante Pageflight Paragrimm mark: +35% status duration & potency on marked prey
        if (!type.isBeneficial() && target.getPersistentData().getLong("aa_wf_paragrimm_until") > now) {
            dur = Math.round(dur * 1.35f);
            effPotency *= 1.25f;
        }

        if (type == StatusType.CURE) {
            int tier = Math.clamp(stacksToAdd, 1, 2);
            target.heal(4.0f * tier * effPotency);
            dur = 45;
        }

        EnumMap<StatusType, StatusInstance> active = mapOf(target);
        StatusInstance existing = active.get(type);
        UUID srcId = source != null ? source.getUUID() : (existing != null ? existing.sourceUuid() : null);

        if (existing == null || existing.expiresAtTick() <= now) {
            int initStacks = Math.clamp(stacksToAdd, 1, type.maxStacks());
            existing = new StatusInstance(type, initStacks, now + dur, dur, effPotency, srcId);
            active.put(type, existing);
        } else {
            int nextStacks = forceSetStacks
                    ? stacksToAdd
                    : switch (type.stackRule()) {
                        case REFRESH_DURATION -> Math.max(existing.stacks(), stacksToAdd);
                        case THRESHOLD_100, CAPPED_STACKS, INDEPENDENT_DOT -> existing.stacks() + Math.max(1, stacksToAdd);
                    };
            existing.setStacks(nextStacks);
            existing.setExpiresAtTick(Math.max(existing.expiresAtTick(), now + dur), Math.max(existing.maxDurationTicks(), dur));
            existing.setPotency(Math.max(existing.potency(), effPotency));
            if (srcId != null) existing.setSourceUuid(srcId);
        }

        // Immediate threshold conversions and side effects
        if (type == StatusType.SCORCH) {
            target.igniteForSeconds(Math.max(2, dur / 20));
            if (existing.stacks() >= 100) {
                active.remove(StatusType.SCORCH);
                triggerIgnition(source, target, now);
            }
        } else if (type == StatusType.HEAT) {
            target.igniteForSeconds(Math.max(3, dur / 20));
        } else if (type == StatusType.STASIS_SLOW) {
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, dur, Math.min(3, existing.stacks() / 30), false, false, false));
            target.setTicksFrozen(Math.min(220, target.getTicksFrozen() + stacksToAdd * 2));
            if (existing.stacks() >= 100) {
                active.remove(StatusType.STASIS_SLOW);
                applyRaw(source, target, StatusType.STASIS_FREEZE, 1, 90, effPotency, true);
            }
        } else if (type == StatusType.COLD) {
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, dur, Math.min(3, existing.stacks() / 3), false, false, false));
            if (existing.stacks() >= 10) {
                active.remove(StatusType.COLD);
                applyRaw(source, target, StatusType.WF_FREEZE, 1, 80, effPotency, true);
            }
        } else if (type == StatusType.STASIS_FREEZE || type == StatusType.WF_FREEZE) {
            target.setTicksFrozen(240);
            target.setDeltaMovement(0, Math.min(0, target.getDeltaMovement().y), 0);
            if (target instanceof Mob mob) {
                mob.getNavigation().stop();
            }
            if (target.level() instanceof ServerLevel sl) {
                Vec3 c = target.getBoundingBox().getCenter();
                VoxelEffects.abilityEffect(sl, target, GunFxArchetype.ABILITY_DUSKFIELD_DOME, EffectProfile.STASIS,
                        target.position(), c, 1.4f, 0.7f, 0);
            }
        } else if (type == StatusType.SUSPEND) {
            target.setDeltaMovement(0, 0.28, 0);
            target.hurtMarked = true;
            if (target instanceof Mob mob) {
                mob.getNavigation().stop();
                mob.setTarget(null);
            }
        } else if (type == StatusType.BLIND) {
            target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, dur, 0, false, false, false));
            if (target instanceof Mob mob) {
                mob.getNavigation().stop();
                mob.setTarget(null);
            }
        } else if (type == StatusType.BLAST && existing.stacks() >= 10) {
            active.remove(StatusType.BLAST);
            triggerBlastDetonation(source, target);
        } else if (type == StatusType.RADIANT && target instanceof ServerPlayer sp) {
            sp.getPersistentData().putLong("aa_radiant_until", now + dur);
        } else if (type == StatusType.VOID_OVERSHIELD || type == StatusType.VITALITY_MOTE) {
            target.setAbsorptionAmount(Math.max(target.getAbsorptionAmount(), 6.0f));
        }

        // Loose Change synergy for source player when inflicting any elemental debuff
        if (source != null && source != target && !type.isBeneficial()) {
            ItemStack held = source.getMainHandItem();
            if (held.getItem() instanceof DestinyGunItem dg
                    && WeaponPerkRegistry.hasActivePerkAnywhere(held, dg.spec, 324)) {
                GunDataHelper.setLong(held, "d2_lc_exp", now + 120L);
                applyRaw(source, source, StatusType.LOOSE_CHANGE, 1, 120, 1.0f, true);
            }
        }

        mirrorToPersistentData(target, active, now);
        if (!(target instanceof ServerPlayer)) {
            StatusNetwork.broadcastEntitySnapshot(target, buildWireEntries(target, now));
        }
    }

    public static boolean has(LivingEntity entity, StatusType type, long now) {
        if (entity == null || type == null) return false;
        EnumMap<StatusType, StatusInstance> map = STORE.get(entity);
        if (map == null) return false;
        StatusInstance inst = map.get(type);
        return inst != null && inst.expiresAtTick() > now;
    }

    public static int stacks(LivingEntity entity, StatusType type, long now) {
        if (entity == null || type == null) return 0;
        EnumMap<StatusType, StatusInstance> map = STORE.get(entity);
        if (map == null) return 0;
        StatusInstance inst = map.get(type);
        return (inst != null && inst.expiresAtTick() > now) ? inst.stacks() : 0;
    }

    public static void remove(LivingEntity entity, StatusType type) {
        if (entity == null || type == null) return;
        EnumMap<StatusType, StatusInstance> map = STORE.get(entity);
        if (map != null && map.remove(type) != null) {
            long now = entity.level().getGameTime();
            mirrorToPersistentData(entity, map, now);
            if (!(entity instanceof ServerPlayer)) {
                StatusNetwork.broadcastEntitySnapshot(entity, buildWireEntries(entity, now));
            }
        }
    }

    public static void cleanseNegativeStatuses(LivingEntity entity) {
        if (entity == null) return;
        entity.clearFire();
        entity.setTicksFrozen(0);
        EnumMap<StatusType, StatusInstance> map = STORE.get(entity);
        if (map != null) {
            map.entrySet().removeIf(e -> !e.getKey().isBeneficial());
            mirrorToPersistentData(entity, map, entity.level().getGameTime());
        }
    }

    public static int countHostileStatuses(LivingEntity entity, long now) {
        if (entity == null) return 0;
        EnumMap<StatusType, StatusInstance> map = STORE.get(entity);
        if (map == null) return 0;
        int n = 0;
        for (StatusInstance inst : map.values()) {
            if (!inst.type().isBeneficial() && inst.expiresAtTick() > now) {
                n++;
            }
        }
        return n;
    }

    public static void triggerIgnition(@Nullable ServerPlayer source, LivingEntity centerTarget, long now) {
        if (!(centerTarget.level() instanceof ServerLevel sl)) return;
        Vec3 pos = centerTarget.getBoundingBox().getCenter();
        applyRaw(source, centerTarget, StatusType.IGNITION, 1, 30, 1.0f, true);

        VoxelEffects.abilityEffect(sl, null, GunFxArchetype.ORDNANCE_EXPLOSION, EffectProfile.SOLAR, pos, pos, 5.2f, 1.25f, 0);
        VoxelEffects.emit(sl, VoxelCue.Kind.RING, EffectProfile.SOLAR, pos, pos, 6.5f);
        ServerBallisticsEngine.playSound(sl, pos.x, pos.y, pos.z, "entity.generic.explode", 1.05f, 1.15f);

        for (LivingEntity foe : sl.getEntitiesOfClass(LivingEntity.class, new AABB(pos, pos).inflate(6.5),
                e -> e.isAlive() && (source == null || CombatRules.canDamage(source, e)))) {
            foe.invulnerableTime = 0;
            float dmg = foe == centerTarget ? 26.0f : 18.0f;
            if (source != null) {
                foe.hurt(source.damageSources().playerAttack(source), dmg);
                BinderState.addSuperEnergy(source, 25);
            } else {
                foe.hurt(sl.damageSources().onFire(), dmg);
            }
            if (foe != centerTarget && foe.isAlive()) {
                foe.igniteForSeconds(4);
                EnumMap<StatusType, StatusInstance> nMap = mapOf(foe);
                StatusInstance sc = nMap.get(StatusType.SCORCH);
                int cur = (sc != null && sc.expiresAtTick() > now) ? sc.stacks() : 0;
                if (cur < 70) {
                    applyRaw(source, foe, StatusType.SCORCH, 30, 100, 1.0f, false);
                }
            }
        }
    }

    public static void triggerShatter(@Nullable ServerPlayer source, LivingEntity frozenTarget) {
        if (!(frozenTarget.level() instanceof ServerLevel sl)) return;
        remove(frozenTarget, StatusType.STASIS_FREEZE);
        remove(frozenTarget, StatusType.WF_FREEZE);
        frozenTarget.setTicksFrozen(0);

        Vec3 pos = frozenTarget.getBoundingBox().getCenter();
        VoxelEffects.abilityEffect(sl, null, GunFxArchetype.ABILITY_SNOW_GLOBE, EffectProfile.STASIS,
                frozenTarget.position(), pos, 3.8f, 1.15f, 1);
        ServerBallisticsEngine.playSound(sl, pos.x, pos.y, pos.z, "block.glass.break", 1.15f, 0.75f);

        for (LivingEntity foe : sl.getEntitiesOfClass(LivingEntity.class, new AABB(pos, pos).inflate(5.2),
                e -> e.isAlive() && (source == null || CombatRules.canDamage(source, e)))) {
            foe.invulnerableTime = 0;
            float dmg = foe == frozenTarget ? 22.0f : 14.0f;
            if (source != null) {
                foe.hurt(source.damageSources().playerAttack(source), dmg);
            } else {
                foe.hurt(sl.damageSources().freeze(), dmg);
            }
        }
    }

    private static void triggerBlastDetonation(@Nullable ServerPlayer source, LivingEntity target) {
        if (!(target.level() instanceof ServerLevel sl)) return;
        Vec3 pos = target.getBoundingBox().getCenter();
        VoxelEffects.explosion(sl, EffectProfile.BLAST, pos, 3.8f);
        for (LivingEntity foe : sl.getEntitiesOfClass(LivingEntity.class, new AABB(pos, pos).inflate(4.5),
                e -> e.isAlive() && (source == null || CombatRules.canDamage(source, e)))) {
            foe.invulnerableTime = 0;
            float dmg = foe == target ? 16.0f : 10.5f;
            if (source != null) foe.hurt(source.damageSources().playerAttack(source), dmg);
            else foe.hurt(sl.damageSources().magic(), dmg);
        }
    }

    /** Cash out all active DoT ticks at once (used by Dante's Final Verse: Tragedy & Harmony). */
    public static float detonateActiveDoTs(ServerPlayer caster, LivingEntity target, float mult) {
        EnumMap<StatusType, StatusInstance> map = STORE.get(target);
        if (map == null || map.isEmpty()) return 0f;
        long now = target.level().getGameTime();
        float total = 0f;
        StatusType[] dots = {StatusType.SLASH_BLEED, StatusType.HEAT, StatusType.TOXIN, StatusType.SCORCH, StatusType.GAS, StatusType.NECROTIC};
        for (StatusType dt : dots) {
            StatusInstance inst = map.remove(dt);
            if (inst != null && inst.expiresAtTick() > now) {
                int ticksLeft = Math.max(1, inst.remainingTicks(now) / 15);
                total += (1.8f + inst.stacks() * 0.85f) * Math.min(8, ticksLeft) * mult;
            }
        }
        if (total > 0f) {
            mirrorToPersistentData(target, map, now);
            target.invulnerableTime = 0;
            target.hurt(caster.damageSources().playerAttack(caster), total);
            StatusNetwork.broadcastEntitySnapshot(target, buildWireEntries(target, now));
        }
        return total;
    }

    private static void mirrorToPersistentData(LivingEntity entity, EnumMap<StatusType, StatusInstance> map, long now) {
        CompoundTag pdata = entity.getPersistentData();
        CompoundTag primer = new CompoundTag();
        ListTag vanguardList = new ListTag();

        for (StatusInstance inst : map.values()) {
            if (inst.expiresAtTick() <= now) continue;
            if (!inst.type().isBeneficial()) {
                primer.putLong(inst.type().name(), inst.expiresAtTick());
            }
            CompoundTag row = new CompoundTag();
            row.putString("id", inst.type().id());
            row.putInt("s", inst.stacks());
            row.putInt("r", inst.remainingTicks(now));
            row.putInt("m", inst.maxDurationTicks());
            row.putInt("c", inst.type().argbColor());
            vanguardList.add(row);
        }
        if (primer.isEmpty()) pdata.remove(NBT_PRIMER_MAP);
        else pdata.put(NBT_PRIMER_MAP, primer);

        if (vanguardList.isEmpty()) pdata.remove(NBT_VANGUARD_LIST);
        else pdata.put(NBT_VANGUARD_LIST, vanguardList);
    }

    public static List<StatusInstance.WireEntry> buildWireEntries(LivingEntity entity, long now) {
        List<StatusInstance.WireEntry> out = new ArrayList<>();
        EnumMap<StatusType, StatusInstance> map = STORE.get(entity);
        if (map != null) {
            for (StatusInstance inst : map.values()) {
                int rem = inst.remainingTicks(now);
                if (rem > 0) {
                    out.add(new StatusInstance.WireEntry(inst.type(), inst.stacks(), rem, inst.maxDurationTicks()));
                }
            }
        }
        if (entity instanceof ServerPlayer sp) {
            appendHeldWeaponBuffs(sp, out, now);
        }
        out.sort(Comparator.comparing((StatusInstance.WireEntry e) -> !e.type().isBeneficial())
                .thenComparingInt(e -> -e.stacks()));
        return out;
    }

    private static void appendHeldWeaponBuffs(ServerPlayer player, List<StatusInstance.WireEntry> out, long now) {
        ItemStack held = player.getMainHandItem();
        if (held.isEmpty()) return;
        Set<StatusType> already = java.util.EnumSet.noneOf(StatusType.class);
        for (StatusInstance.WireEntry w : out) already.add(w.type());

        if (held.getItem() instanceof DestinyGunItem dg) {
            WeaponSpec spec = dg.spec;
            addIfGunTimer(out, already, held, "d2_rmp_exp", "d2_rmp_stk", StatusType.RAMPAGE, 90, now);
            addIfGunTimer(out, already, held, "d2_kc_exp", null, StatusType.KILL_CLIP, 100, now);
            if (GunDataHelper.getLong(held, "d2_frz_exp") > now && now - GunDataHelper.getLong(held, "d2_frz_st") >= 120L) {
                addOnce(out, already, StatusType.FRENZY, 1, (int) (GunDataHelper.getLong(held, "d2_frz_exp") - now), 120);
            }
            addIfGunTimer(out, already, held, "d2_pm_exp", "d2_pm_stk", StatusType.PERPETUAL_MOTION, 80, now);
            addIfGunTimer(out, already, held, "d2_rh_exp", "d2_rh_stk", StatusType.RAPID_HIT, 80, now);
            addIfGunTimer(out, already, held, "d2_bns_exp", null, StatusType.BAIT_AND_SWITCH, 160, now);
            addIfGunTimer(out, already, held, "d2_desp_rk", null, StatusType.DESPERADO, 120, now);
            addIfGunTimer(out, already, held, "d2_ons_exp", "d2_ons_stk", StatusType.ONSLAUGHT, 100, now);
            addIfGunTimer(out, already, held, "d2_tl_exp", "d2_tl_stk", StatusType.TARGET_LOCK, 45, now);
            addIfGunTimer(out, already, held, "d2_sl_exp", "d2_sl_tier", StatusType.SWORD_LOGIC, 140, now);
            addIfGunTimer(out, already, held, "d2_dm_exp", "d2_dm_stk", StatusType.DESPERATE_MEASURES, 140, now);
            addIfGunTimer(out, already, held, "d2_gt_exp", "d2_gt_tier", StatusType.GOLDEN_TRICORN, 160, now);
            int kt = GunDataHelper.getInt(held, "d2_ktally_stk", 0);
            if (kt > 0 && WeaponPerkRegistry.hasActivePerkAnywhere(held, spec, 428)) {
                addOnce(out, already, StatusType.KILLING_TALLY, kt, 200, 200);
            }
            int el = GunDataHelper.getInt(held, "d2_explight_stk", 0);
            if (el > 0 && WeaponPerkRegistry.hasActivePerkAnywhere(held, spec, 429)) {
                addOnce(out, already, StatusType.EXPLOSIVE_LIGHT, el, 200, 200);
            }
            addIfGunTimer(out, already, held, "d2_pi_exp", "d2_pi_stk", StatusType.PRECISION_INSTRUMENT, 70, now);
            addIfGunTimer(out, already, held, "d2_cp_exp", null, StatusType.CASCADE_POINT, 90, now);

            String wid = WeaponTierClassifier.itemId(held);
            if ("ace_of_spades".equals(wid)) {
                int mm = GunDataHelper.getInt(held, "aa_memento_rounds", 0);
                if (mm > 0) addOnce(out, already, StatusType.MEMENTO_MORI, mm, 200, 200);
            }
            if ("monte_carlo".equals(wid) && GunDataHelper.getLong(held, "d2_pexp") > now) {
                addOnce(out, already, StatusType.MARKOV_CHAIN, Math.max(1, GunDataHelper.getInt(held, "d2_pstack", 1)),
                        (int) (GunDataHelper.getLong(held, "d2_pexp") - now), 140);
            }
            if ("dead_mans_tale".equals(wid)) {
                addIfGunTimer(out, already, held, "aa_cranial_exp", "aa_cranial_stk", StatusType.CRANIAL_SPIKE, 100, now);
            }
            if ("the_chaperone".equals(wid)) {
                addIfGunTimer(out, already, held, "aa_roadborn_exp", null, StatusType.THE_ROADBORN, 160, now);
            }
            if ("vex_mythoclast".equals(wid)) {
                int oc = GunDataHelper.getInt(held, "aa_mytho_stacks", 0);
                if (oc > 0) addOnce(out, already, StatusType.TEMPORAL_UNLIMITER, oc, 200, 200);
            }
        } else if (held.getItem() instanceof com.jax.destiny2mc.tenno.TennoGunItem) {
            int mm = GunDataHelper.getInt(held, "wf_memento_rounds", 0);
            if (mm > 0) addOnce(out, already, StatusType.MEMENTO_MORI, mm, 200, 200);
        }
    }

    private static void addIfGunTimer(List<StatusInstance.WireEntry> out, Set<StatusType> already, ItemStack st,
                                      String expKey, @Nullable String stkKey, StatusType type, int maxDur, long now) {
        long exp = GunDataHelper.getLong(st, expKey);
        if (exp > now) {
            int stk = stkKey != null ? Math.max(1, GunDataHelper.getInt(st, stkKey, 1)) : 1;
            addOnce(out, already, type, stk, (int) (exp - now), maxDur);
        }
    }

    private static void addOnce(List<StatusInstance.WireEntry> out, Set<StatusType> already,
                                StatusType type, int stacks, int rem, int max) {
        if (already.add(type)) {
            out.add(new StatusInstance.WireEntry(type, stacks, rem, max));
        }
    }

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity entity) || !(entity.level() instanceof ServerLevel sl)) return;
        if (!entity.isAlive()) return;
        EnumMap<StatusType, StatusInstance> map = STORE.get(entity);
        if (map == null || map.isEmpty()) return;

        long now = sl.getGameTime();
        boolean dirty = false;

        Iterator<Map.Entry<StatusType, StatusInstance>> it = map.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<StatusType, StatusInstance> entry = it.next();
            StatusType type = entry.getKey();
            StatusInstance inst = entry.getValue();
            if (inst.expiresAtTick() <= now) {
                if (type == StatusType.OVERGUARD) {
                    entity.getPersistentData().putFloat(NBT_OVERGUARD, 0f);
                }
                it.remove();
                dirty = true;
                continue;
            }

            ServerPlayer source = inst.sourceUuid() != null && sl.getPlayerByUUID(inst.sourceUuid()) instanceof ServerPlayer sp ? sp : null;

            switch (type) {
                case SCORCH -> {
                    if (entity.tickCount % 12 == 0) {
                        float dmg = (0.6f + inst.stacks() * 0.045f) * inst.potency();
                        hurtDoT(sl, source, entity, dmg, false);
                    }
                }
                case HEAT -> {
                    if (entity.tickCount % 15 == 0) {
                        float dmg = (1.2f + inst.stacks() * 0.55f) * inst.potency();
                        hurtDoT(sl, source, entity, dmg, false);
                    }
                }
                case SLASH_BLEED -> {
                    if (entity.tickCount % 15 == 0) {
                        float dmg = (1.5f + inst.stacks() * 0.70f) * inst.potency();
                        hurtDoT(sl, source, entity, dmg, true);
                    }
                }
                case TOXIN -> {
                    if (entity.tickCount % 15 == 0) {
                        float dmg = (1.3f + inst.stacks() * 0.60f) * inst.potency();
                        hurtBypassingShield(sl, source, entity, dmg);
                    }
                }
                case NECROTIC -> {
                    if (entity.tickCount % 15 == 0) {
                        float dmg = (1.4f + inst.stacks() * 0.65f) * inst.potency();
                        hurtDoT(sl, source, entity, dmg, true);
                    }
                }
                case ELECTRICITY -> {
                    if (entity.tickCount % 20 == 0) {
                        float dmg = (1.5f + inst.stacks() * 0.50f) * inst.potency();
                        hurtDoT(sl, source, entity, dmg, false);
                        Vec3 c = entity.getBoundingBox().getCenter();
                        int arcs = 0;
                        for (LivingEntity near : sl.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(3.8),
                                e -> e != entity && e.isAlive() && (source == null || CombatRules.canDamage(source, e)))) {
                            VoxelEffects.emit(sl, VoxelCue.Kind.TRACE, EffectProfile.ARC, c, near.getBoundingBox().getCenter(), 0.75f);
                            hurtDoT(sl, source, near, dmg * 0.55f, false);
                            if (++arcs >= 2) break;
                        }
                    }
                }
                case GAS -> {
                    if (entity.tickCount % 18 == 0) {
                        Vec3 c = entity.getBoundingBox().getCenter();
                        VoxelEffects.emit(sl, VoxelCue.Kind.RING, EffectProfile.GAS, c, c, 3.2f);
                        float dmg = (1.1f + inst.stacks() * 0.45f) * inst.potency();
                        for (LivingEntity near : sl.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(3.5),
                                e -> e.isAlive() && (source == null || CombatRules.canDamage(source, e)))) {
                            hurtDoT(sl, source, near, dmg, false);
                        }
                    }
                }
                case STASIS_FREEZE, WF_FREEZE -> {
                    entity.setTicksFrozen(235);
                    entity.setDeltaMovement(0, Math.min(0, entity.getDeltaMovement().y), 0);
                    entity.hurtMarked = true;
                    if (entity instanceof Mob mob) {
                        mob.getNavigation().stop();
                        mob.setTarget(null);
                    }
                }
                case SUSPEND -> {
                    double targetY = entity.onGround() ? 0.24 : (entity.getDeltaMovement().y < -0.02 ? 0.04 : 0.0);
                    entity.setDeltaMovement(entity.getDeltaMovement().x * 0.15, targetY, entity.getDeltaMovement().z * 0.15);
                    entity.hurtMarked = true;
                    if (entity instanceof Mob mob) {
                        mob.getNavigation().stop();
                        mob.setTarget(null);
                    }
                    if (entity.tickCount % 12 == 0) {
                        Vec3 c = entity.getBoundingBox().getCenter();
                        VoxelEffects.emit(sl, VoxelCue.Kind.TRACE, EffectProfile.STRAND, c.add(0, 1.4, 0), c, 0.7f);
                    }
                }
                case RADIATION -> {
                    if (entity instanceof Mob mob && entity.tickCount % 15 == 0) {
                        List<Mob> rivals = sl.getEntitiesOfClass(Mob.class, entity.getBoundingBox().inflate(14.0),
                                m -> m != mob && m.isAlive() && m instanceof Enemy);
                        if (!rivals.isEmpty()) {
                            mob.setTarget(rivals.get(entity.tickCount % rivals.size()));
                        }
                    }
                }
                case RESTORATION -> {
                    if (entity.tickCount % 15 == 0) {
                        entity.heal(0.85f * inst.stacks() * inst.potency());
                    }
                }
                case VITALITY_MOTE -> {
                    if (entity.tickCount % 20 == 0) {
                        entity.heal(1.0f);
                        if (entity.getAbsorptionAmount() < 6.0f) entity.setAbsorptionAmount(6.0f);
                    }
                }
                case HASTE_MOTE, AMPLIFIED -> {
                    if (entity.tickCount % 15 == 0) {
                        entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 30, 1, false, false, false));
                    }
                }
                case SHOCK_MOTE -> {
                    if (entity instanceof ServerPlayer sp && entity.tickCount % 25 == 0) {
                        Vec3 c = sp.getBoundingBox().getCenter();
                        for (LivingEntity foe : sl.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(4.5),
                                e -> e != sp && e.isAlive() && CombatRules.canDamage(sp, e))) {
                            VoxelEffects.emit(sl, VoxelCue.Kind.TRACE, EffectProfile.ARC, c, foe.getBoundingBox().getCenter(), 0.7f);
                            hurtDoT(sl, sp, foe, 2.5f, false);
                            foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 25, 2, false, false, false));
                            break;
                        }
                    }
                }
                default -> {}
            }
        }

        if (dirty || entity.tickCount % 10 == 0) {
            mirrorToPersistentData(entity, map, now);
            if (!(entity instanceof ServerPlayer)) {
                StatusNetwork.broadcastEntitySnapshot(entity, buildWireEntries(entity, now));
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.isAlive()) return;
        long now = player.level().getGameTime();

        float og = getOverguard(player);
        if (og > 0.05f) {
            EnumMap<StatusType, StatusInstance> m = mapOf(player);
            StatusInstance oInst = m.get(StatusType.OVERGUARD);
            int dispStacks = Math.clamp(Math.round(og), 1, StatusType.OVERGUARD.maxStacks());
            if (oInst == null) {
                m.put(StatusType.OVERGUARD, new StatusInstance(StatusType.OVERGUARD, dispStacks, now + 400, 400, og, player.getUUID()));
            } else {
                oInst.setStacks(dispStacks);
                oInst.setExpiresAtTick(now + 400, 400);
            }
        } else {
            EnumMap<StatusType, StatusInstance> m = STORE.get(player);
            if (m != null) m.remove(StatusType.OVERGUARD);
        }

        if (player.tickCount % 4 == 0) {
            StatusNetwork.sendPlayerSnapshot(player, buildWireEntries(player, now),
                    BinderState.getSuperEnergy(player), og);
        }
    }

    private static void hurtDoT(ServerLevel sl, @Nullable ServerPlayer source, LivingEntity victim, float dmg, boolean bypassArmor) {
        if (dmg <= 0.05f || !victim.isAlive()) return;
        victim.invulnerableTime = 0;
        if (bypassArmor) {
            victim.hurt(source != null ? sl.damageSources().indirectMagic(source, source) : sl.damageSources().magic(), dmg);
        } else {
            victim.hurt(source != null ? source.damageSources().playerAttack(source) : sl.damageSources().onFire(), dmg);
        }
    }

    private static void hurtBypassingShield(ServerLevel sl, @Nullable ServerPlayer source, LivingEntity victim, float dmg) {
        if (dmg <= 0.05f || !victim.isAlive()) return;
        float savedShield = victim.getPersistentData().getFloat("CorpusShield");
        victim.getPersistentData().putFloat("CorpusShield", 0f);
        try {
            hurtDoT(sl, source, victim, dmg, false);
        } finally {
            if (savedShield > 0f && victim.isAlive()) {
                victim.getPersistentData().putFloat("CorpusShield", savedShield);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide()) return;
        long now = victim.level().getGameTime();

        if (victim.getPersistentData().getLong(NBT_OVERGUARD_GATE) > now) {
            event.setCanceled(true);
            return;
        }

        Entity rawAttacker = event.getSource().getEntity();
        LivingEntity attacker = rawAttacker instanceof LivingEntity le ? le : null;

        // Mesmer Skin charge negation + sleep-stun (marks attacker for free Revenant Enthrall!)
        int mesmer = stacks(victim, StatusType.MESMER_SKIN, now);
        if (mesmer > 0) {
            EnumMap<StatusType, StatusInstance> map = mapOf(victim);
            StatusInstance inst = map.get(StatusType.MESMER_SKIN);
            if (inst != null) {
                if (mesmer <= 1) map.remove(StatusType.MESMER_SKIN);
                else inst.setStacks(mesmer - 1);
            }
            if (attacker != null && attacker != victim) {
                attacker.getPersistentData().putLong("aa_wf_mesmer_stun_until", now + 100L);
                attacker.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 4, false, false, false));
                apply(victim instanceof ServerPlayer sp ? sp : null, attacker, StatusType.BLIND, 1, 100);
            }
            event.setCanceled(true);
            return;
        }

        float mult = 1.0f;

        if (attacker != null) {
            if (has(attacker, StatusType.SEVER, now)) mult *= 0.65f;
            if (has(attacker, StatusType.SUPPRESS, now)) mult *= 0.75f;
            if (has(attacker, StatusType.PUNCTURE, now)) mult *= 0.75f;

            if (has(attacker, StatusType.RADIANT, now)) mult *= 1.25f;
            if (has(attacker, StatusType.WEAPONS_OF_LIGHT, now)) mult *= 1.25f;
            if (has(attacker, StatusType.ROAR_BUFF, now)) mult *= 1.30f;
            if (has(attacker, StatusType.ECLIPSE_SOLAR, now)) mult *= 1.35f;
            if (has(attacker, StatusType.WRATHFUL_CRIT, now)) mult *= 1.40f;
        }

        int weaken = stacks(victim, StatusType.WEAKEN, now);
        if (weaken > 0) mult *= (1.0f + 0.15f * weaken);

        int viral = stacks(victim, StatusType.VIRAL, now);
        if (viral > 0) mult *= (1.0f + 0.15f + 0.085f * viral);

        int corrosive = stacks(victim, StatusType.CORROSIVE, now);
        boolean heatStrip = has(victim, StatusType.HEAT, now);
        if (victim.getArmorValue() > 0 && (corrosive > 0 || heatStrip)) {
            float stripBonus = (corrosive > 0 ? 0.06f * corrosive : 0f) + (heatStrip ? 0.18f : 0f);
            mult *= (1.0f + Math.min(0.65f, stripBonus));
        }

        int magnetic = stacks(victim, StatusType.MAGNETIC, now);
        if (magnetic > 0 && (victim.getAbsorptionAmount() > 0f || victim.getPersistentData().getFloat("CorpusShield") > 0f)) {
            mult *= (1.0f + 0.25f + 0.09f * magnetic);
        }

        if (has(victim, StatusType.MOLECULAR_PRIMED, now)) mult *= 2.0f;
        if (has(victim, StatusType.STASIS_FREEZE, now) || has(victim, StatusType.WF_FREEZE, now)) mult *= 1.25f;

        if (has(victim, StatusType.WOVEN_MAIL, now)) mult *= 0.55f;
        if (has(victim, StatusType.VOID_OVERSHIELD, now) && victim.getAbsorptionAmount() > 0f) mult *= 0.65f;
        if (has(victim, StatusType.ECLIPSE_LUNAR, now)) mult *= 0.50f;
        if (has(victim, StatusType.SONG_OF_FLAME_BUFF, now)) mult *= 0.50f;

        int frostArmor = stacks(victim, StatusType.FROST_ARMOR, now);
        if (frostArmor > 0) mult *= (1.0f - 0.08f * frostArmor);

        int shell = stacks(victim, StatusType.PRESERVING_SHELL, now);
        if (shell > 0) mult *= (1.0f - 0.10f * shell);

        float adjusted = event.getAmount() * mult;

        float og = getOverguard(victim);
        if (og > 0.05f && adjusted > 0f) {
            if (og >= adjusted) {
                victim.getPersistentData().putFloat(NBT_OVERGUARD, og - adjusted);
                event.setCanceled(true);
                return;
            } else {
                victim.getPersistentData().putFloat(NBT_OVERGUARD, 0f);
                victim.getPersistentData().putLong(NBT_OVERGUARD_GATE, now + 10L);
                remove(victim, StatusType.OVERGUARD);
                remove(victim, StatusType.IRON_SKIN);
                event.setCanceled(true);
                return;
            }
        }

        event.setAmount(adjusted);
    }

    @SubscribeEvent
    public static void onDamagePost(LivingDamageEvent.Post event) {
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel sl) || event.getNewDamage() <= 0f) return;
        long now = sl.getGameTime();
        ServerPlayer sp = event.getSource().getEntity() instanceof ServerPlayer p ? p : null;

        if (sp != null && victim != sp) {
            if (has(sp, StatusType.TOXIC_LASH, now)) {
                apply(sp, victim, StatusType.TOXIN, 2, 120);
            }
            if (has(sp, StatusType.SONG_OF_FLAME_BUFF, now)) {
                apply(sp, victim, StatusType.SCORCH, 25, 100);
            }
        }

        if (has(victim, StatusType.JOLT, now)) {
            long cd = victim.getPersistentData().getLong("aa_jolt_proc_cd");
            if (now >= cd) {
                victim.getPersistentData().putLong("aa_jolt_proc_cd", now + 18L);
                Vec3 c = victim.getBoundingBox().getCenter();
                int chains = 0;
                for (LivingEntity near : sl.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(6.0),
                        e -> e != victim && e.isAlive() && (sp == null || CombatRules.canDamage(sp, e)))) {
                    VoxelEffects.emit(sl, VoxelCue.Kind.TRACE, EffectProfile.ARC, c, near.getBoundingBox().getCenter(), 0.95f);
                    hurtDoT(sl, sp, near, Math.max(3.5f, event.getNewDamage() * 0.35f), false);
                    if (++chains >= 3) break;
                }
            }
        }

        if (has(victim, StatusType.VOLATILE, now)) {
            float accum = victim.getPersistentData().getFloat("aa_volatile_accum") + event.getNewDamage();
            if (accum >= 12.0f) {
                victim.getPersistentData().putFloat("aa_volatile_accum", 0f);
                remove(victim, StatusType.VOLATILE);
                Vec3 c = victim.getBoundingBox().getCenter();
                VoxelEffects.abilityEffect(sl, null, GunFxArchetype.ABILITY_VOID_VORTEX, EffectProfile.VOID,
                        victim.position(), c, 3.0f, 0.85f, 0);
                for (LivingEntity near : sl.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(4.5),
                        e -> e.isAlive() && (sp == null || CombatRules.canDamage(sp, e)))) {
                    hurtDoT(sl, sp, near, 12.5f, false);
                }
            } else {
                victim.getPersistentData().putFloat("aa_volatile_accum", accum);
            }
        }

        if (has(victim, StatusType.UNRAVEL, now)) {
            long cd = victim.getPersistentData().getLong("aa_unravel_proc_cd");
            if (now >= cd) {
                victim.getPersistentData().putLong("aa_unravel_proc_cd", now + 20L);
                Vec3 c = victim.getBoundingBox().getCenter();
                for (LivingEntity near : sl.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(6.5),
                        e -> e != victim && e.isAlive() && (sp == null || CombatRules.canDamage(sp, e)))) {
                    VoxelEffects.emit(sl, VoxelCue.Kind.TRACE, EffectProfile.STRAND, c, near.getBoundingBox().getCenter(), 0.85f);
                    hurtDoT(sl, sp, near, 4.5f, false);
                    apply(sp, near, StatusType.UNRAVEL, 1, 120);
                    break;
                }
            }
        }

        if (has(victim, StatusType.STASIS_FREEZE, now) || has(victim, StatusType.WF_FREEZE, now)) {
            float fAccum = victim.getPersistentData().getFloat("aa_freeze_accum") + event.getNewDamage();
            if (fAccum >= 14.0f) {
                victim.getPersistentData().putFloat("aa_freeze_accum", 0f);
                triggerShatter(sp, victim);
            } else {
                victim.getPersistentData().putFloat("aa_freeze_accum", fAccum);
            }
        }

        // Kullervo Collective Curse 75% damage link with crimson chain FX!
        long curseUntil = victim.getPersistentData().getLong("aa_wf_curse_until");
        if (curseUntil > now && !victim.getPersistentData().getBoolean("aa_wf_curse_echoing")) {
            for (LivingEntity linked : sl.getEntitiesOfClass(LivingEntity.class, victim.getBoundingBox().inflate(18.0),
                    e -> e != victim && e.isAlive() && e.getPersistentData().getLong("aa_wf_curse_until") > now)) {
                linked.getPersistentData().putBoolean("aa_wf_curse_echoing", true);
                try {
                    WarframeParticleFx.emitCurseChainLink(sl, victim.position().add(0, 1.0, 0), linked.position().add(0, 1.0, 0));
                    hurtDoT(sl, sp, linked, event.getNewDamage() * 0.75f, true);
                } finally {
                    linked.getPersistentData().putBoolean("aa_wf_curse_echoing", false);
                }
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel sl)) return;
        long now = sl.getGameTime();
        ServerPlayer killer = event.getSource().getEntity() instanceof ServerPlayer p ? p : null;

        if (killer != null && killer != victim) {
            boolean boss = FactionEnemies.isBoss(victim);
            boolean elite = !boss && victim.getMaxHealth() >= 45f;
            BinderState.addSuperEnergy(killer, boss ? 160 : (elite ? 65 : 34));

            if (has(killer, StatusType.DEVOUR, now)) {
                killer.heal(8.0f);
                VoidBoundCombatEngine.siphonBinderCooldowns(killer, 55);
                apply(killer, killer, StatusType.DEVOUR, 1, 200);
            }
            if (has(killer, StatusType.PRESERVING_SHELL, now)) {
                apply(killer, killer, StatusType.PRESERVING_SHELL, 1, 280);
            }
        }

        if (has(victim, StatusType.MOLECULAR_PRIMED, now)) {
            Vec3 pos = victim.getBoundingBox().getCenter();
            VoxelEffects.explosion(sl, EffectProfile.VOID, pos, 4.4f);
            for (LivingEntity near : sl.getEntitiesOfClass(LivingEntity.class, new AABB(pos, pos).inflate(5.5),
                    e -> e != victim && e.isAlive() && (killer == null || CombatRules.canDamage(killer, e)))) {
                hurtDoT(sl, killer, near, 18.0f, false);
            }
        }
        if (has(victim, StatusType.BLAST, now)) {
            triggerBlastDetonation(killer, victim);
        }
        if (has(victim, StatusType.NECROTIC, now)) {
            Vec3 pos = victim.getBoundingBox().getCenter();
            VoxelEffects.emit(sl, VoxelCue.Kind.RING, EffectProfile.SOULFIRE, pos, pos, 4.2f);
            for (LivingEntity near : sl.getEntitiesOfClass(LivingEntity.class, new AABB(pos, pos).inflate(5.0),
                    e -> e != victim && e.isAlive() && (killer == null || CombatRules.canDamage(killer, e)))) {
                apply(killer, near, StatusType.NECROTIC, 2, 140);
            }
        }
        STORE.remove(victim);
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            STORE.remove(sp);
            sp.getPersistentData().putFloat(NBT_OVERGUARD, 0f);
        }
    }
}
