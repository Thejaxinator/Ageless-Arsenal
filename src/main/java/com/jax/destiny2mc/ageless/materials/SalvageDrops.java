package com.jax.destiny2mc.ageless.materials;

import com.jax.destiny2mc.frontier.BossSigilItem;
import com.jax.destiny2mc.frontier.FrontierMob;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

@EventBusSubscriber(modid = "destiny2mc")
public final class SalvageDrops {
    /**
     * Unified 1-material-per-race drop handler across all 8 enemy factions.
     * Player-credited kills drop 1-2 materials (6 on bosses). Rival-faction skirmish
     * kills without player involvement have a light 35% chance to drop 1 material.
     */
    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        var mob = event.getEntity();
        if (!(mob.level() instanceof ServerLevel level)
                || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)) {
            return;
        }
        boolean playerCredited = event.isRecentlyHit();
        if (!playerCredited && mob.getRandom().nextFloat() >= 0.35F) {
            return;
        }
        boolean isBoss = (mob instanceof FrontierMob f && f.unit.boss()) || BossSigilItem.isEncounter(mob);
        for (var part : FactionComponents.ALL) {
            if (mob.getType().is(part.source())) {
                int count = !playerCredited ? 1 : (isBoss ? 6 : 1 + mob.getRandom().nextInt(2));
                var drop = new ItemEntity(level, mob.getX(), mob.getY(), mob.getZ(), new ItemStack(part.item(), count));
                drop.setDefaultPickUpDelay();
                event.getDrops().add(drop);
                return;
            }
        }
    }
}
