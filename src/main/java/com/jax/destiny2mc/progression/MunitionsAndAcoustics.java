package com.jax.destiny2mc.progression;

import com.jax.destiny2mc.armor.ArmorEffects;
import com.jax.destiny2mc.armor.ArmorPiece;
import com.jax.destiny2mc.binder.FactionEnemies;
import com.jax.destiny2mc.cleanroom.ammo.AmmoTier;
import com.jax.destiny2mc.cleanroom.ammo.AmmoTierResolver;
import com.jax.destiny2mc.cleanroom.ammo.HeavyAmmoItem;
import com.jax.destiny2mc.cleanroom.component.GunStateAccess;
import com.jax.destiny2mc.cleanroom.spec.CleanroomGunProfile;
import com.jax.destiny2mc.cleanroom.spec.CleanroomProfileResolver;
import com.jax.destiny2mc.item.SpecialAmmoItem;
import com.jax.destiny2mc.weapon.ServerBallisticsEngine;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;

/**
 * Primary/Special/Heavy Ammo Brick resupply triggers and firearm acoustic aggro broadcasting.
 */
@EventBusSubscriber(modid = "destiny2mc")
public final class MunitionsAndAcoustics {
    private MunitionsAndAcoustics() {}

    public static boolean usePrimaryAmmoBrick(ServerPlayer player) {
        boolean refilled = false;
        for (int i = 0; i < 9; i++) {
            ItemStack slot = player.getInventory().getItem(i);
            if (!GearProgressionEngine.isProgressableWeapon(slot)) continue;
            if (AmmoTierResolver.of(slot) != AmmoTier.PRIMARY) continue;
            CleanroomGunProfile prof = CleanroomProfileResolver.resolve(slot, player);
            if (prof != null) {
                ItemStack updated = GunStateAccess.copyUpdated(slot, player, prev -> prev.withMagazine(prof.magazineCapacity(), true));
                player.getInventory().setItem(i, updated);
                refilled = true;
            }
        }
        if (refilled) {
            ServerBallisticsEngine.playSound(player.level(), player.getX(), player.getY(), player.getZ(),
                    "item.armor.equip_iron", 0.85f, 1.35f);
        }
        return refilled;
    }

    @SubscribeEvent
    public static void onAmmoBrickPickup(ItemEntityPickupEvent.Post event) {
        if (!(event.getPlayer() instanceof ServerPlayer sp)) return;
        ItemStack picked = event.getOriginalStack();
        boolean isBrick = picked.getItem() instanceof SpecialAmmoItem
                || picked.getItem() instanceof HeavyAmmoItem
                || picked.getItem() instanceof ProgressionItems.PrimaryAmmoItem;
        boolean isMoteOrTrace = picked.is(ProgressionItems.item(ProgressionItems.VOID_TRACE))
                || picked.is(ProgressionItems.item(ProgressionItems.ENERGY_ORB))
                || picked.is(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("destiny2mc", "mote_of_light")));

        if (isBrick) {
            for (int i = 0; i < 9; i++) {
                ItemStack hotbar = sp.getInventory().getItem(i);
                if ("sweet_business".equals(WeaponTierClassifier.itemId(hotbar))
                        && GearProgressionEngine.isRank20Awakened(sp, hotbar)) {
                    CleanroomGunProfile prof = CleanroomProfileResolver.resolve(hotbar, sp);
                    if (prof != null) {
                        sp.getInventory().setItem(i, GunStateAccess.copyUpdated(hotbar, sp, p -> p.withMagazine(prof.magazineCapacity(), true)));
                    }
                }
                if (picked.getItem() instanceof HeavyAmmoItem && "hollow_denial".equals(WeaponTierClassifier.itemId(hotbar))) {
                    sp.getInventory().setItem(i, GunStateAccess.copyUpdated(hotbar, sp, p -> p.withReserve(Math.min(400, p.reserveAmmo() + 75))));
                }
            }
        }
        if ((isBrick || isMoteOrTrace) && ArmorEffects.hasSetPieces(sp, ArmorPiece.Suit.RULL, 3)) {
            sp.getPersistentData().putLong("aa_rull_munitions_until", sp.level().getGameTime() + 200L);
        }
        if (isMoteOrTrace && !picked.is(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("destiny2mc", "mote_of_light")))) {
            DestinyCombatEngine.consumeVoidTraceOrOrb(sp, picked.is(ProgressionItems.item(ProgressionItems.VOID_TRACE)));
        }
    }

    public static void broadcastAcoustics(ServerPlayer shooter, ItemStack weapon) {
        if (shooter == null || !(shooter.level() instanceof ServerLevel sl)) return;
        int baseRadius = WeaponTierClassifier.baseAcousticRadius(weapon);
        if (baseRadius <= 0) {
            return;
        }
        float mult = ArmorEffects.hasSetPieces(shooter, ArmorPiece.Suit.SCAVENGER, 2) ? 0.75f : 1.0f;
        int radius = Math.max(4, Math.round(baseRadius * mult));

        sl.gameEvent(shooter, GameEvent.PROJECTILE_SHOOT, shooter.position());

        long now = sl.getGameTime();
        if (now - shooter.getPersistentData().getLong("aa_acoustic_scan_t") < 6L) return;
        shooter.getPersistentData().putLong("aa_acoustic_scan_t", now);

        double rSq = (double) radius * (double) radius;
        AABB box = shooter.getBoundingBox().inflate(radius);
        for (Mob mob : sl.getEntitiesOfClass(Mob.class, box,
                m -> m.isAlive() && !m.isAlliedTo(shooter) && m.distanceToSqr(shooter) <= rSq)) {
            if (mob instanceof Warden warden) {
                warden.increaseAngerAt(shooter, 35, true);
            } else if ((mob instanceof Zombie || FactionEnemies.isEnemy(mob)) && mob.getTarget() == null) {
                mob.setTarget(shooter);
            }
        }
    }
}
