package com.jax.destiny2mc.frontier;

import com.jax.destiny2mc.binder.FactionEnemies;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class CombatRules {
    private CombatRules() {}

    public static boolean canDamage(Entity owner, Entity victim) {
        if (!(victim instanceof LivingEntity v) || !v.isAlive() || owner == victim || v.isSpectator() || owner == null) {
            return false;
        }
        if (owner.isAlliedTo(v)) {
            return false;
        }
        if (v instanceof Player p && (p.isCreative() || p.isSpectator())) {
            return false;
        }
        if (owner instanceof Player p) {
            return !(v instanceof Player other) || p.canHarmPlayer(other);
        }
        return FactionEnemies.canEnemyHarm(owner, v);
    }

    public static boolean visible(Entity from, Vec3 origin, LivingEntity to) {
        return from.level().clip(new ClipContext(
            origin,
            to.getBoundingBox().getCenter(),
            ClipContext.Block.COLLIDER,
            ClipContext.Fluid.NONE,
            from
        )).getType() == HitResult.Type.MISS;
    }
}
