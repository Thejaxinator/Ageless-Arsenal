package com.jax.destiny2mc.frontier;

import com.jax.destiny2mc.binder.FactionEnemies;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.AbstractGolem;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Monster;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/**
 * Wires reciprocal Minecraft-mob targeting against Ageless Arsenals factions so vanilla
 * hostile mobs and golems actively engage nearby faction patrols in two-way firefights,
 * and ensures structure-spawned bosses retain persistence.
 */
@EventBusSubscriber(modid = "destiny2mc")
public final class FactionCombatEvents {
    private static final String GOAL_MARKER = "AgelessVanillaVsFactionGoal";

    private FactionCombatEvents() {}

    @SubscribeEvent
    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel)) {
            return;
        }
        if (!(event.getEntity() instanceof Mob mob)) {
            return;
        }

        // Ensure any boss placed by a worldgen structure never despawns and enables its boss bar.
        if (FactionEnemies.isBoss(mob)) {
            mob.setPersistenceRequired();
            if (!(mob instanceof FrontierMob)) {
                mob.getPersistentData().putBoolean("frontier_encounter", true);
            }
            return;
        }

        // Attach reciprocal targeting on non-Ageless hostile Monsters and Golems (excluding Creepers & Endermen).
        if (FactionEnemies.isEnemy(mob) || mob instanceof Creeper || mob instanceof EnderMan) {
            return;
        }
        if (mob instanceof Monster || mob instanceof AbstractGolem) {
            if (mob.getPersistentData().getBoolean(GOAL_MARKER)) {
                return;
            }
            mob.getPersistentData().putBoolean(GOAL_MARKER, true);
            mob.targetSelector.addGoal(
                4,
                new NearestAttackableTargetGoal<>(
                    mob,
                    Mob.class,
                    12,
                    true,
                    false,
                    FactionEnemies::isTargetableModCombatant
                )
            );
        }
    }
}
