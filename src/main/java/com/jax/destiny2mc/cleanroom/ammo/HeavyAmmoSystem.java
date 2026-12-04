package com.jax.destiny2mc.cleanroom.ammo;

import com.jax.destiny2mc.ModRegistries;
import com.jax.destiny2mc.binder.FactionEnemies;
import com.jax.destiny2mc.cleanroom.component.CleanroomRegistries;
import com.jax.destiny2mc.item.DestinyGunItem;
import com.jax.destiny2mc.weapon.ServerBallisticsEngine;
import com.jax.destiny2mc.weapon.WeaponSpec;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

/**
 * Isolated Heavy Ammo storage, stack.copy() component mutators, inventory brick consumption,
 * creative tab wiring, and monster/boss Heavy Ammo Brick drop table.
 */
@EventBusSubscriber(modid = "destiny2mc")
public final class HeavyAmmoSystem {
    private HeavyAmmoSystem() {}

    public static HeavyAmmoComponent getOrInit(ItemStack stack, WeaponSpec spec) {
        HeavyAmmoComponent existing = stack.get(CleanroomRegistries.HEAVY_AMMO.get());
        if (existing != null) {
            return existing;
        }
        return new HeavyAmmoComponent(
                AmmoTierResolver.defaultHeavyReserve(spec),
                AmmoTierResolver.maxHeavyCapacity(spec)
        );
    }

    public static int getReserve(ItemStack stack, WeaponSpec spec) {
        if (AmmoTierResolver.of(spec) != AmmoTier.HEAVY) {
            return 0;
        }
        return getOrInit(stack, spec).reserveRounds();
    }

    public static ItemStack copyWithHeavyReserve(ItemStack stack, WeaponSpec spec, int nextReserve) {
        ItemStack copy = stack.copy();
        HeavyAmmoComponent base = getOrInit(copy, spec);
        copy.set(CleanroomRegistries.HEAVY_AMMO.get(), base.withReserve(nextReserve));
        return copy;
    }

    public static HeavyAmmoComponent updateHeldHeavy(Player player, ItemStack liveStack, WeaponSpec spec, int nextReserve) {
        HeavyAmmoComponent updated = getOrInit(liveStack, spec).withReserve(nextReserve);
        ItemStack copy = liveStack.copy();
        copy.set(CleanroomRegistries.HEAVY_AMMO.get(), updated);
        liveStack.applyComponents(copy.getComponentsPatch());
        if (player != null) {
            player.setData(CleanroomRegistries.PLAYER_HEAVY_POOL.get(), updated.reserveRounds());
        }
        return updated;
    }

    public static int consumeBrickFromInventory(Player player, WeaponSpec spec) {
        if (AmmoTierResolver.of(spec) != AmmoTier.HEAVY) {
            return 0;
        }
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack slotStack = player.getInventory().getItem(i);
            if (slotStack.getItem() instanceof HeavyAmmoItem) {
                if (!player.isCreative()) {
                    slotStack.shrink(1);
                }
                return AmmoTierResolver.heavyBrickGrant(spec);
            }
        }
        return 0;
    }

    public static void useBrick(Player player, ItemStack brickStack) {
        boolean refilledAny = false;
        for (int i = 0; i < 36; i++) {
            ItemStack slot = player.getInventory().getItem(i);
            if (!(slot.getItem() instanceof DestinyGunItem gun) || AmmoTierResolver.of(gun.spec) != AmmoTier.HEAVY) {
                continue;
            }
            int cap = AmmoTierResolver.maxHeavyCapacity(gun.spec);
            int cur = getReserve(slot, gun.spec);
            if (cur >= cap) {
                continue;
            }
            int next = Math.min(cap, cur + AmmoTierResolver.heavyBrickGrant(gun.spec));
            ItemStack updated = copyWithHeavyReserve(slot, gun.spec, next);
            player.getInventory().setItem(i, updated);
            player.setData(CleanroomRegistries.PLAYER_HEAVY_POOL.get(), next);
            refilledAny = true;
        }
        if (refilledAny) {
            if (!player.isCreative()) {
                brickStack.shrink(1);
            }
            player.getInventory().setChanged();
            player.containerMenu.broadcastChanges();
            ServerBallisticsEngine.playSound(player.level(), player.getX(), player.getY(), player.getZ(),
                    "block.amethyst_block.chime", 0.95f, 1.35f);
            ServerBallisticsEngine.playSound(player.level(), player.getX(), player.getY(), player.getZ(),
                    "entity.experience_orb.pickup", 0.80f, 0.85f);
        }
    }

    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(victim instanceof Monster) || victim.level().isClientSide()) {
            return;
        }
        boolean boss = FactionEnemies.isBoss(victim);
        double roll = victim.getRandom().nextDouble();
        if (boss || roll <= 0.18) {
            int count = boss ? 2 : 1;
            ItemStack drop = new ItemStack(CleanroomRegistries.HEAVY_AMMO_ITEM.get(), count);
            event.getDrops().add(new ItemEntity(victim.level(), victim.getX(), victim.getY() + 0.2, victim.getZ(), drop));
        }
    }

    @SubscribeEvent
    public static void onBuildCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(ModRegistries.ARSENAL_TAB.getKey())) {
            event.accept(CleanroomRegistries.HEAVY_AMMO_ITEM.get());
        }
    }
}
