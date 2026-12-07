package com.jax.destiny2mc.marathon;

import com.jax.destiny2mc.cleanroom.ammo.AmmoTier;
import com.jax.destiny2mc.cleanroom.ammo.AmmoTierResolver;
import com.jax.destiny2mc.cleanroom.component.CleanroomRegistries;
import com.jax.destiny2mc.cleanroom.component.GunStateAccess;
import com.jax.destiny2mc.cleanroom.component.GunStateComponent;
import com.jax.destiny2mc.cleanroom.spec.CleanroomGunProfile;
import com.jax.destiny2mc.cleanroom.spec.CleanroomProfileResolver;
import com.jax.destiny2mc.cleanroom.state.CleanroomServerEngine;
import com.jax.destiny2mc.frontier.CombatRules;
import com.jax.destiny2mc.frontier.FrontierProjectile;
import com.jax.destiny2mc.item.DestinyGunItem;
import com.jax.destiny2mc.subclass.SubclassCombatEngine;
import com.jax.destiny2mc.weapon.GunDataHelper;
import com.jax.destiny2mc.weapon.ServerBallisticsEngine;
import com.jax.destiny2mc.weapon.WeaponPerkRegistry;
import com.jax.destiny2mc.weapon.WeaponSpec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Common/Server event bus subscribers for Marathon Runner Chip Perks, Recon Intrinsics,
 * and Prismatic Transcendence Kinetic/Elemental energy bridging.
 * Pure NeoForge 1.21.1 server combat hooks for Marathon weapons and Prismatic Transcendence.
 */
@EventBusSubscriber(modid = "destiny2mc")
public final class MarathonCombatEvents {
    private MarathonCombatEvents() {}

    @SubscribeEvent(priority = EventPriority.NORMAL)
    public static void onLivingDamagePre(LivingDamageEvent.Pre event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide()) return;
        float dmg = event.getNewDamage();
        if (dmg <= 0.0f) return;
        long now = target.level().getGameTime();

        // Common Enemy (911): +18% incoming damage from all sources for 4s
        if (target.getPersistentData().getLong("aa_marathon_vuln_until") > now) {
            dmg *= 1.18f;
            event.setNewDamage(dmg);
        }

        Entity direct = event.getSource().getDirectEntity();
        Entity attacker = event.getSource().getEntity();

        // Swarm Directive (901): homing flechette seeker heals Runner on hit
        if (direct instanceof FrontierProjectile fp
                && fp.getPersistentData().getBoolean("aa_flechette_heal")
                && attacker instanceof ServerPlayer runner) {
            runner.heal(2.0f);
            return;
        }

        // Direct melee strike by ServerPlayer (direct == attacker)
        if (attacker instanceof ServerPlayer player && direct == player) {
            ItemStack held = player.getMainHandItem();
            boolean holdingFirearm = held.getItem() instanceof DestinyGunItem;

            // Sucker Punch (907): +50% next melee damage within 5s of weapon hit
            if (player.getPersistentData().getLong("aa_sucker_punch_until") > now && !holdingFirearm) {
                player.getPersistentData().putLong("aa_sucker_punch_until", 0L);
                event.setNewDamage(dmg * 1.50f);
            }

            // Five Finger Discount (809): melee hit/kill refills 50% magazine on hotbar Marathon weapons carrying 809
            for (int slot = 0; slot < 9; slot++) {
                ItemStack inv = player.getInventory().getItem(slot);
                if (!(inv.getItem() instanceof DestinyGunItem dg) || !MarathonWeapons.isMarathon(dg.spec)) continue;
                if (WeaponPerkRegistry.getActivePerk(inv, dg.spec, 2) != 809) continue;
                CleanroomGunProfile prof = CleanroomProfileResolver.resolve(inv, player);
                if (prof == null) continue;
                int cap = prof.magazineCapacity();
                int grant = Math.max(1, cap / 2);
                GunStateComponent gs = GunStateAccess.getOrInit(inv, player);
                if (gs.magazineAmmo() >= cap) continue;
                int add = (player.isCreative() || AmmoTierResolver.of(dg.spec) == AmmoTier.PRIMARY || prof.infiniteReserve())
                        ? Math.min(grant, cap - gs.magazineAmmo())
                        : Math.min(Math.min(grant, cap - gs.magazineAmmo()), gs.reserveAmmo());
                if (add > 0) {
                    boolean takeRes = !(player.isCreative() || AmmoTierResolver.of(dg.spec) == AmmoTier.PRIMARY || prof.infiniteReserve());
                    final int finalAdd = add;
                    ItemStack updated = GunStateAccess.copyUpdated(inv, player, prev -> prev.withAmmoAndReload(
                            prev.magazineAmmo() + finalAdd,
                            takeRes ? Math.max(0, prev.reserveAmmo() - finalAdd) : prev.reserveAmmo(),
                            true, 0L, 0));
                    player.getInventory().setItem(slot, updated);
                }
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.NORMAL)
    public static void onLivingDamagePost(LivingDamageEvent.Post event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide()) return;
        float damage = event.getNewDamage();
        if (damage <= 0.0f) return;

        Entity attackerEntity = event.getSource().getEntity();
        Entity direct = event.getSource().getDirectEntity();
        if (!(attackerEntity instanceof ServerPlayer attacker) || direct == attacker) return;

        if (direct instanceof FrontierProjectile fp && fp.getPersistentData().getBoolean("aa_flechette_heal")) {
            return;
        }

        ItemStack held = attacker.getMainHandItem();
        if (!(held.getItem() instanceof DestinyGunItem dg) || !MarathonWeapons.isMarathon(dg.spec)) return;

        boolean killed = !target.isAlive() || target.isDeadOrDying();
        String elementKey = MarathonWeapons.transcendenceElement(dg.spec);
        SubclassCombatEngine.addTranscendenceEnergy(attacker, elementKey, damage, killed);
    }

    @SubscribeEvent
    public static void onPlayerTickPost(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.isAlive() || player.isSpectator()) return;
        long now = player.level().getGameTime();
        int selectedSlot = player.getInventory().selected;
        boolean sliding = player.isSprinting() && player.isCrouching();
        double horizSpeedSq = player.getDeltaMovement().horizontalDistanceSqr();
        boolean moving = horizSpeedSq > 0.0035 || player.zza != 0.0f || player.xxa != 0.0f;

        // Tick hotbar weapons (0..8) for stowed Background Process & held Marathon Chip states
        for (int i = 0; i < 9; i++) {
            ItemStack st = player.getInventory().getItem(i);
            if (!(st.getItem() instanceof DestinyGunItem dg) || !MarathonWeapons.isMarathon(dg.spec)) continue;
            WeaponSpec spec = dg.spec;
            int chip1 = WeaponPerkRegistry.getActivePerk(st, spec, 2);

            if (i != selectedSlot) {
                // Background Process (803): stowed weapon auto-reloads after 50 ticks (2.5s)
                if (chip1 == 803) {
                    long stowStart = GunDataHelper.getLong(st, "mr_stow_since");
                    if (stowStart <= 0L || stowStart > now) {
                        GunDataHelper.setLong(st, "mr_stow_since", now);
                    } else if (now - stowStart >= 50L) {
                        GunDataHelper.setLong(st, "mr_stow_since", now);
                        autoReloadStowedSlot(player, i, st, spec);
                    }
                }
                continue;
            }

            if (GunDataHelper.getLong(st, "mr_stow_since") != 0L) {
                GunDataHelper.setLong(st, "mr_stow_since", 0L);
            }

            // Afterburner (802): sliding reloads 25% of mag (1.8s internal cooldown) + 4s stability
            if (chip1 == 802) {
                if (sliding && now >= GunDataHelper.getLong(st, "mr_ab_cd")) {
                    GunDataHelper.setLong(st, "mr_ab_cd", now + 36L);
                    GunDataHelper.setLong(st, "mr_afterburner_until", now + 80L);
                    CleanroomGunProfile prof = CleanroomProfileResolver.resolve(st, player);
                    if (prof != null) {
                        int cap = prof.magazineCapacity();
                        int grant = Math.max(1, Math.round(cap * 0.25f));
                        GunStateComponent gs = GunStateAccess.getOrInit(st, player);
                        if (gs.magazineAmmo() < cap) {
                            boolean inf = player.isCreative() || AmmoTierResolver.of(spec) == AmmoTier.PRIMARY || prof.infiniteReserve();
                            int add = inf ? Math.min(grant, cap - gs.magazineAmmo())
                                    : Math.min(Math.min(grant, cap - gs.magazineAmmo()), gs.reserveAmmo());
                            if (add > 0) {
                                final int fAdd = add;
                                GunStateAccess.updateHeld(player, st, prev -> prev.withAmmoAndReload(
                                        prev.magazineAmmo() + fAdd,
                                        inf ? prev.reserveAmmo() : Math.max(0, prev.reserveAmmo() - fAdd),
                                        true, prev.reloadEndGameTick(), prev.reloadDurationTicks()));
                                ServerBallisticsEngine.playSound(player.level(), player.getX(), player.getY(), player.getZ(),
                                        "item.armor.equip_iron", 0.55f, 1.45f);
                            }
                        }
                    }
                }
                int abActive = GunDataHelper.getLong(st, "mr_afterburner_until") > now ? 1 : 0;
                if (GunDataHelper.getInt(st, "mr_ab_flag", 0) != abActive) {
                    GunDataHelper.setInt(st, "mr_ab_flag", abActive);
                }
            }

            // Slip Protocol (807): moving grants stability & accuracy (lingers 20 ticks = 1.0s)
            if (chip1 == 807) {
                if (moving) {
                    GunDataHelper.setLong(st, "mr_slip_until", now + 20L);
                }
                int slipActive = GunDataHelper.getLong(st, "mr_slip_until") > now ? 1 : 0;
                if (GunDataHelper.getInt(st, "mr_slip_flag", 0) != slipActive) {
                    GunDataHelper.setInt(st, "mr_slip_flag", slipActive);
                }
            }

            // Ghillie Suit (808): crouching for >= 15 ticks (0.75s) activates precision bonus
            if (chip1 == 808) {
                if (player.isCrouching() && !sliding) {
                    int cTicks = GunDataHelper.getInt(st, "mr_crouch_t", 0) + 1;
                    GunDataHelper.setInt(st, "mr_crouch_t", Math.min(40, cTicks));
                    if (cTicks >= 15) {
                        GunDataHelper.setLong(st, "mr_ghillie_until", now + 10L);
                    }
                } else if (GunDataHelper.getInt(st, "mr_crouch_t", 0) != 0) {
                    GunDataHelper.setInt(st, "mr_crouch_t", 0);
                }
                int ghActive = GunDataHelper.getLong(st, "mr_ghillie_until") > now ? 1 : 0;
                if (GunDataHelper.getInt(st, "mr_ghillie_flag", 0) != ghActive) {
                    GunDataHelper.setInt(st, "mr_ghillie_flag", ghActive);
                }
            }

            // Stryder M1T [Vital Intel]: ADS proximity recon pulse every 20 ticks outlines hostiles within 24 blocks
            if ("stryder_m1t".equals(spec.id) && now % 20L == 0L) {
                float aim = CleanroomServerEngine.stateOf(player).aimProgress;
                if (aim >= 0.65f) {
                    for (LivingEntity near : player.serverLevel().getEntitiesOfClass(LivingEntity.class,
                            player.getBoundingBox().inflate(24.0),
                            e -> e != player && e.isAlive() && CombatRules.canDamage(player, e))) {
                        near.addEffect(new MobEffectInstance(MobEffects.GLOWING, 50, 0, false, false, false));
                    }
                }
            }
        }
    }

    private static void autoReloadStowedSlot(ServerPlayer player, int slot, ItemStack stack, WeaponSpec spec) {
        if (stack.get(CleanroomRegistries.GUN_STATE.get()) == null) return;
        CleanroomGunProfile prof = CleanroomProfileResolver.resolve(stack, player);
        if (prof == null) return;
        GunStateComponent gs = GunStateAccess.getOrInit(stack, player);
        int cap = prof.magazineCapacity();
        if (gs.magazineAmmo() >= cap) return;

        boolean inf = player.isCreative() || AmmoTierResolver.of(spec) == AmmoTier.PRIMARY || prof.infiniteReserve();
        int needed = cap - gs.magazineAmmo();
        int add = inf ? needed : Math.min(needed, gs.reserveAmmo());
        if (add <= 0) return;

        final int fAdd = add;
        ItemStack updated = GunStateAccess.copyUpdated(stack, player, prev -> prev.withAmmoAndReload(
                prev.magazineAmmo() + fAdd,
                inf ? prev.reserveAmmo() : Math.max(0, prev.reserveAmmo() - fAdd),
                true, 0L, 0));
        player.getInventory().setItem(slot, updated);
        ServerBallisticsEngine.playSound(player.level(), player.getX(), player.getY(), player.getZ(),
                "block.iron_trapdoor.close", 0.45f, 1.65f);
    }
}
