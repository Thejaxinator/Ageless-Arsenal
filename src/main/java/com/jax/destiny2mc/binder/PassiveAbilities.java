package com.jax.destiny2mc.binder;

import com.jax.destiny2mc.ageless.fx.EffectProfile;
import com.jax.destiny2mc.ageless.fx.VoxelCue;
import com.jax.destiny2mc.ageless.fx.VoxelEffects;
import com.jax.destiny2mc.progression.ElementalPrimerEngine;
import com.jax.destiny2mc.progression.ProgressionItems;
import com.jax.destiny2mc.progression.VoidBoundCombatEngine;
import com.jax.destiny2mc.status.ActiveStatusEngine;
import com.jax.destiny2mc.status.StatusType;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerXpEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Passive Subclass Jumps, Fragments, Aspects & Minor Exotic Rig Passives (14 Entries)
 * routed directly through the Unified Status, Buff & Debuff Framework.
 */
@EventBusSubscriber(modid = "destiny2mc")
public final class PassiveAbilities {
    private PassiveAbilities() {}

    private static final List<BinderAbility> CATALOG = List.of(
            entry("triple_jump", "Triple Jump", "kinetic", "movement", "Tap Jump in midair for two extra jumps. Steer each with your movement keys.", 12, 3),
            entry("strafe_lift", "Strafe Lift", "kinetic", "movement", "Press and hold Jump in midair to thrust upward for up to 12 ticks. Steer with movement keys.", 12, 3),
            entry("burst_glide", "Burst Glide", "kinetic", "movement", "Press and hold Jump in midair for a forward burst and up to 24 ticks of slow descent.", 12, 3),
            entry("ember_of_solace", "Ember of Solace", "solar", "passive", "Defeating a Scorched/burning foe or scoring a Solar ability kill grants Cure and Restoration.", 16, 4),
            entry("spark_of_haste", "Spark of Haste", "arc", "passive", "Sprint for one second to trigger Amplified speed and handling while moving.", 14, 3),
            entry("echo_of_reprisal", "Echo of Reprisal", "void", "passive", "A crouched kill grants 4s of invisibility, Void Overshield, and breaks nearby enemies' target lock.", 18, 4),
            entry("whisper_of_chains", "Whisper of Chains", "stasis", "passive", "Build stacking Frost Armor (up to 40% DR) while near Slowed or Frozen hostiles.", 16, 4),
            entry("thread_of_warding", "Thread of Warding", "strand", "passive", "Picking up an XP orb or Orb of Power weaves Woven Mail (45% DR for 7s).", 16, 4),
            entry("feed_the_void", "Feed the Void", "void", "passive", "Void or Ability kills activate Devour, restoring Health and refunding cooldowns on every kill.", 16, 4),
            entry("knock_em_down", "Knock 'Em Down", "solar", "passive", "Powered Melee or Solar kills while Radiant refund Melee cooldown and +45 Super Energy.", 15, 4),
            entry("electrostatic_mind", "Electrostatic Mind", "arc", "passive", "Defeating Jolted or Blinded foes spawns a Void/Ionic Trace and grants Amplified.", 15, 4),
            entry("into_the_fray", "Into the Fray", "strand", "passive", "Casting a Class or Strand ability weaves Woven Mail (45% DR) for 7s.", 14, 3),
            entry("facet_of_ruin", "Facet of Ruin", "prismatic", "passive", "Frozen, Slowed, and Scorched foes suffer periodic Prismatic fracture damage within 10 blocks.", 18, 5),
            entry("rime_coat_aegis", "Rime-Coat Aegis", "stasis", "passive", "[Minor Rime-Coat] While Shielded, Radiant, or in a Rift, nearby hostiles accumulate Stasis Slow every 2s.", 16, 4)
    );

    private static BinderAbility entry(String id, String label, String element, String category, String hint, int motes, int levels) {
        return new BinderAbility(id, label, element, category, hint, motes, levels, 0);
    }

    public static List<BinderAbility> catalog() { return CATALOG; }
    public static boolean movement(String id) { return id.equals("triple_jump") || id.equals("strafe_lift") || id.equals("burst_glide"); }

    static void ring(ServerPlayer p, EffectProfile profile, double y, float radius) {
        var point = p.position().add(0, y, 0);
        VoxelEffects.emit(p.serverLevel(), VoxelCue.Kind.RING, profile, point, point, radius);
    }

    private static boolean ready(ServerPlayer p, String id, int ticks) {
        var n = p.getPersistentData();
        String key = "aa_binder_proc_" + id;
        long now = p.serverLevel().getGameTime();
        if (n.getLong(key) > now) return false;
        n.putLong(key, now + ticks);
        return true;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void defeat(LivingDeathEvent event) {
        var target = event.getEntity();
        if (!(event.getSource().getEntity() instanceof ServerPlayer player) || player == target || player.isSpectator() || player.isAlliedTo(target)) return;
        boolean hostile = target instanceof Enemy
                || (target instanceof net.minecraft.world.entity.Mob mob && mob.getTarget() == player)
                || (target instanceof net.minecraft.world.entity.player.Player rival && player.canHarmPlayer(rival));
        if (!hostile) return;

        long now = player.serverLevel().getGameTime();
        var n = target.getPersistentData();
        long age = now - n.getLong("aa_binder_last_tick");
        boolean fromAbility = n.hasUUID("aa_binder_last_owner") && player.getUUID().equals(n.getUUID("aa_binder_last_owner")) && age <= 20;
        String lastEl = n.getString("aa_binder_last_element");
        boolean solar = (fromAbility && "solar".equals(lastEl)) || ActiveStatusEngine.has(target, StatusType.SCORCH, now);
        boolean voidKill = (fromAbility && "void".equals(lastEl))
                || ElementalPrimerEngine.hasStatus(target, ElementalPrimerEngine.StatusVerb.VOLATILE, now)
                || ElementalPrimerEngine.hasStatus(target, ElementalPrimerEngine.StatusVerb.WEAKEN, now);

        if ((target.isOnFire() || solar) && BinderState.hasPassive(player, "ember_of_solace") && ready(player, "solace", 80)) {
            ActiveStatusEngine.apply(player, player, StatusType.CURE, 1, 45);
            ActiveStatusEngine.apply(player, player, StatusType.RESTORATION, 1, 100);
            ring(player, EffectProfile.SOLAR, .75f, .75f);
        }
        if (player.isShiftKeyDown() && BinderState.hasPassive(player, "echo_of_reprisal") && ready(player, "reprisal", 160)) {
            player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 80, 0, false, false, true));
            ActiveStatusEngine.apply(player, player, StatusType.VOID_OVERSHIELD, 1, 100);
            for (var mob : player.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, player.getBoundingBox().inflate(8), mob -> mob.getTarget() == player))
                mob.setTarget(null);
            VoxelEffects.burst(player.serverLevel(), player.position().add(0, .8, 0), "void");
        }
        if ((voidKill || fromAbility) && BinderState.hasPassive(player, "feed_the_void") && ready(player, "devour", 40)) {
            ActiveStatusEngine.apply(player, player, StatusType.DEVOUR, 1, 200);
            player.heal(6.0f);
            VoidBoundCombatEngine.siphonBinderCooldowns(player, 50);
            ring(player, EffectProfile.VOID, 0.8f, 1.1f);
        }
        boolean radiant = ActiveStatusEngine.has(player, StatusType.RADIANT, now) || player.getPersistentData().getLong("aa_radiant_until") > now;
        if ((solar || target.isOnFire()) && radiant && BinderState.hasPassive(player, "knock_em_down") && ready(player, "ked", 50)) {
            BinderState.refreshMelee(player);
            BinderState.addSuperEnergy(player, 45);
            ring(player, EffectProfile.SOLAR, 0.9f, 1.0f);
        }
        boolean joltedOrBlinded = ActiveStatusEngine.has(target, StatusType.JOLT, now)
                || ActiveStatusEngine.has(target, StatusType.BLIND, now)
                || target.hasEffect(MobEffects.BLINDNESS);
        if (joltedOrBlinded && BinderState.hasPassive(player, "electrostatic_mind") && ready(player, "emind", 80)) {
            ActiveStatusEngine.apply(player, player, StatusType.AMPLIFIED, 1, 160);
            player.serverLevel().addFreshEntity(new ItemEntity(player.serverLevel(), target.getX(), target.getY() + 0.3, target.getZ(),
                    new ItemStack(ProgressionItems.item(ProgressionItems.VOID_TRACE), 1)));
            ring(player, EffectProfile.ARC, 0.6f, 1.1f);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void pickup(PlayerXpEvent.PickupXp event) {
        if (event.getEntity() instanceof ServerPlayer p && !p.isSpectator() && BinderState.hasPassive(p, "thread_of_warding") && ready(p, "warding", 200)) {
            ActiveStatusEngine.apply(p, p, StatusType.WOVEN_MAIL, 1, 140);
            ring(p, EffectProfile.STRAND, .8f, .9f);
        }
    }

    @SubscribeEvent
    public static void dimension(net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent e) {
        GuardianMovement.dimension(e);
    }

    @SubscribeEvent
    public static void update(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        GuardianMovement.tick(p);
        if (p.isSpectator() || !p.isAlive()) return;
        var n = p.getPersistentData();
        long now = p.serverLevel().getGameTime();

        if (BinderState.hasPassive(p, "spark_of_haste") && p.isSprinting()) {
            int previous = n.getInt("aa_binder_sprint");
            int ticks = Math.min(21, previous + 1);
            if (previous != ticks) n.putInt("aa_binder_sprint", ticks);
            if (ticks == 20) ring(p, EffectProfile.ARC, .1f, .7f);
            if (ticks == 20 || (ticks == 21 && p.tickCount % 15 == 0)) {
                ActiveStatusEngine.apply(p, p, StatusType.AMPLIFIED, 1, 60);
            }
        } else if (n.contains("aa_binder_sprint")) {
            n.remove("aa_binder_sprint");
        }

        if (p.tickCount % 20 == 0 && BinderState.hasPassive(p, "whisper_of_chains")
                && !p.serverLevel().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(6.5),
                e -> e != p && e.isAlive() && (e instanceof Enemy || (e instanceof net.minecraft.world.entity.Mob mob && mob.getTarget() == p))
                        && !e.isAlliedTo(p) && (e.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) || e.getTicksFrozen() > 0
                        || ActiveStatusEngine.has(e, StatusType.STASIS_SLOW, now) || ActiveStatusEngine.has(e, StatusType.STASIS_FREEZE, now))).isEmpty()) {
            ActiveStatusEngine.apply(p, p, StatusType.FROST_ARMOR, 1, 100);
        }

        if (p.tickCount % 30 == 0 && BinderState.hasPassive(p, "facet_of_ruin")) {
            for (LivingEntity foe : p.serverLevel().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(10.0),
                    e -> e != p && e.isAlive() && e instanceof Enemy && (e.isOnFire() || e.getTicksFrozen() > 0
                            || ActiveStatusEngine.has(e, StatusType.SCORCH, now) || ActiveStatusEngine.has(e, StatusType.STASIS_SLOW, now)))) {
                foe.hurt(p.damageSources().indirectMagic(p, p), 3.5f);
            }
        }

        if (p.tickCount % 40 == 0 && BinderState.hasPassive(p, "rime_coat_aegis")
                && (p.getAbsorptionAmount() > 0.0f || ActiveStatusEngine.has(p, StatusType.RADIANT, now) || n.getLong("aa_radiant_until") > now)) {
            List<LivingEntity> foes = p.serverLevel().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(5.8),
                    e -> e != p && e.isAlive() && e instanceof Enemy);
            if (!foes.isEmpty()) {
                ring(p, EffectProfile.STASIS, 0.35, 2.2f);
                for (LivingEntity foe : foes) {
                    ActiveStatusEngine.apply(p, foe, StatusType.STASIS_SLOW, 35, 100);
                }
            }
        }
    }
}
