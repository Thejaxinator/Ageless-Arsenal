package com.jax.destiny2mc.tenno.parkour;

import com.jax.destiny2mc.tenno.abilities.WarframeAbilityState;
import com.jax.destiny2mc.tenno.abilities.WarframeActiveAbilities;
import com.jax.destiny2mc.tenno.abilities.WarframePassiveAbilities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = "destiny2mc")
public final class WarframeParkourEvents {
    private WarframeParkourEvents() {
    }

    @SubscribeEvent
    public static void onRegister(RegisterEvent event) {
        ServerParkour.registerAttachments(event);
    }

    @SubscribeEvent
    public static void onPlayerTickPost(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            WarframePassiveAbilities.tick(serverPlayer);
            ServerParkour.tickPlayer(serverPlayer);
        }
    }

    @SubscribeEvent
    public static void onLivingFall(LivingFallEvent event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            if (WarframePassiveAbilities.onPlayerLanded(serverPlayer, event.getDistance())) {
                event.setCanceled(true);
                return;
            }
            ServerParkour.handleFall(serverPlayer, event);
        }
    }

    @SubscribeEvent
    public static void onLivingIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer defender) {
            LivingEntity attacker = event.getSource().getEntity() instanceof LivingEntity living ? living : null;
            float modifiedIncoming = WarframePassiveAbilities.modifyIncomingDamage(defender, attacker, event.getAmount());
            if (modifiedIncoming < 0.0f) {
                event.setCanceled(true);
                return;
            }
            event.setAmount(modifiedIncoming);
            ServerParkour.applyRollDamageReduction(defender, event);
        }
        if (event.getSource().getEntity() instanceof ServerPlayer attacker && event.getEntity() instanceof LivingEntity target && attacker != target) {
            float modified = WarframePassiveAbilities.modifyOutgoingDamage(attacker, target, event.getSource(), event.getAmount());
            event.setAmount(modified);
        }
        // Revenant Alpha Thrall infection on hit + Nyx Mind Control damage boost
        if (event.getSource().getEntity() instanceof LivingEntity mobAttacker
                && !(mobAttacker instanceof ServerPlayer)
                && event.getEntity() instanceof LivingEntity mobVictim
                && mobAttacker.level() instanceof ServerLevel sl) {
            long now = sl.getGameTime();
            if (mobAttacker.getPersistentData().getLong("aa_wf_thrall_until") > now
                    && mobAttacker.getPersistentData().hasUUID("aa_wf_thrall_owner")) {
                ServerPlayer owner = sl.getServer().getPlayerList().getPlayer(mobAttacker.getPersistentData().getUUID("aa_wf_thrall_owner"));
                if (owner != null && mobVictim != owner) {
                    WarframeActiveAbilities.infectSecondaryThrall(owner, sl, mobVictim);
                }
            }
            if (mobAttacker.getPersistentData().getLong("aa_wf_mc_until") > now) {
                float mult = Math.max(1.5f, mobAttacker.getPersistentData().getFloat("aa_wf_mc_mult"));
                event.setAmount(event.getAmount() * mult);
            }
        }
    }

    @SubscribeEvent
    public static void onLivingKnockBack(LivingKnockBackEvent event) {
        ServerParkour.onKnockBack(event);
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof LivingEntity victim && victim.level() instanceof ServerLevel sl) {
            long now = sl.getGameTime();
            if (victim.getPersistentData().getLong("aa_wf_thrall_until") > now
                    && victim.getPersistentData().hasUUID("aa_wf_thrall_owner")) {
                WarframeAbilityState st = WarframeAbilityState.get(victim.getPersistentData().getUUID("aa_wf_thrall_owner"));
                st.addThrallPillar(victim.position(), 120);
            }
            if (event.getSource().getEntity() instanceof ServerPlayer killer) {
                WarframePassiveAbilities.onEnemyKilled(killer, victim, event.getSource());
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        WarframeAbilityState.remove(event.getEntity().getUUID());
    }
}
