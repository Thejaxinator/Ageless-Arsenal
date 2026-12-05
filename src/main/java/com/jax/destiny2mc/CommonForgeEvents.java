package com.jax.destiny2mc;

import com.jax.destiny2mc.binder.FactionEnemies;
import com.jax.destiny2mc.item.DestinyGunItem;
import com.jax.destiny2mc.progression.PlayerWallet;
import com.jax.destiny2mc.progression.ProgressionItems;
import com.jax.destiny2mc.weapon.GunDataHelper;
import com.jax.destiny2mc.weapon.WeaponSpec;
import java.util.Collection;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;

public class CommonForgeEvents {
    private static void addDrop(Collection<ItemEntity> drops, Level level, Entity entity, Item item, int count) {
        if (count > 0 && item != null) {
            drops.add(new ItemEntity(level, entity.getX(), entity.getY(), entity.getZ(), new ItemStack(item, count)));
        }
    }

    @SubscribeEvent
    public static void onPlayerMelee(AttackEntityEvent event) {
        Player player = event.getEntity();
        Level level = player.level();
        if (!level.isClientSide) {
            Inventory inv = player.getInventory();
            for (int i = 0; i < 9; i++) {
                ItemStack stack = inv.getItem(i);
                if (stack.getItem() instanceof DestinyGunItem gun) {
                    WeaponSpec spec = gun.spec;
                    int perkId = spec.perkId;
                    if (perkId == 8 || perkId == 34) {
                        GunDataHelper.setInt(stack, "d2_pstack", 3);
                        GunDataHelper.setLong(stack, "d2_pexp", level.getGameTime() + 100L);
                    } else if (perkId == 10) {
                        GunDataHelper.setInt(stack, "d2_pstack", 5);
                        GunDataHelper.setLong(stack, "d2_pexp", level.getGameTime() + 140L);
                        GunDataHelper.setInt(stack, "d2_mag", spec.magSize);
                    } else if (perkId == 21) {
                        int nextMag = Math.min(spec.magSize, GunDataHelper.getMag(stack, spec) + 10);
                        GunDataHelper.setInt(stack, "d2_mag", nextMag);
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim instanceof Monster && !victim.level().isClientSide()) {
            Level level = victim.level();
            Collection<ItemEntity> drops = event.getDrops();
            double roll = victim.getRandom().nextDouble();
            if (roll <= 0.35) {
                addDrop(drops, level, victim, (Item) ModRegistries.SPECIAL_AMMO.get(), 1);
            }

            // HARD GUARDRAIL: Zero raw Exotic drop rate from standard trash mobs!
            // Standard patrols & monsters award Glimmer and Uncommon/Rare Floor Engrams instead.
            if (event.isRecentlyHit() && !FactionEnemies.isBoss(victim)) {
                if (victim.getKillCredit() instanceof ServerPlayer sp) {
                    PlayerWallet.addGlimmer(sp, FactionEnemies.isEnemy(victim) ? 18 : 8);
                }
                if (roll <= 0.025) {
                    addDrop(drops, level, victim, ProgressionItems.item(ProgressionItems.RARE_ENGRAM), 1);
                } else if (roll <= 0.075) {
                    addDrop(drops, level, victim, ProgressionItems.item(ProgressionItems.UNCOMMON_ENGRAM), 1);
                }
            }
        }
    }
}
