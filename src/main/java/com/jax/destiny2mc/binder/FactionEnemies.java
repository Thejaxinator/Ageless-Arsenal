package com.jax.destiny2mc.binder;

import com.jax.destiny2mc.atlas.DungeonNode;
import com.jax.destiny2mc.entity.FallenMobEntity;
import com.jax.destiny2mc.entity.HiveGhostEntity;
import com.jax.destiny2mc.entity.VexOracleEntity;
import com.jax.destiny2mc.frontier.BossSigilItem;
import com.jax.destiny2mc.frontier.FrontierMob;
import java.util.Objects;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.AbstractGolem;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;

/**
 * Shared classification, faction allegiance, cross-faction rivalry, and Minecraft-mob
 * hostility rules across all Ageless Arsenals entity hierarchies.
 */
public final class FactionEnemies {
    private static final Set<String> FIELD_BOSSES = Set.of(
        "devil_walker", "vanok_arclite", "archon_priest", "persys_boss",
        "sepiks_prime", "protheon_boss", "oryx_boss", "atheon_boss"
    );

    private FactionEnemies() {}

    public static boolean isEnemy(LivingEntity entity) {
        if (!(entity instanceof Mob) || entity instanceof DungeonNode) {
            return false;
        }
        var key = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
        return key != null && "destiny2mc".equals(key.getNamespace());
    }

    public static boolean isBoss(LivingEntity entity) {
        if (!isEnemy(entity)) {
            return false;
        }
        if (entity instanceof FrontierMob mob && mob.unit.boss()) {
            return true;
        }
        if (BossSigilItem.isEncounter(entity)) {
            return true;
        }
        var key = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
        return key != null && FIELD_BOSSES.contains(key.getPath());
    }

    /**
     * Resolves the canonical faction ID ("fallen", "hive", "vex", "cabal", "taken",
     * "scorn", "dread", "corpus") for an entity or projectile owner, or null if none.
     */
    public static String factionOf(Entity entity) {
        if (entity instanceof Projectile projectile && projectile.getOwner() != null) {
            entity = projectile.getOwner();
        }
        if (entity instanceof DungeonNode) {
            return null;
        }
        if (entity instanceof FrontierMob fm && fm.unit != null) {
            return fm.unit.faction();
        }
        if (entity instanceof FallenMobEntity fallen) {
            if (fallen.unitKind >= 32) {
                return "vex";
            }
            if (fallen.unitKind >= 21) {
                return "hive";
            }
            return "fallen";
        }
        return null;
    }

    /** True when two entities belong to the exact same Ageless Arsenals faction. */
    public static boolean areSameFaction(Entity a, Entity b) {
        if (a == null || b == null) {
            return false;
        }
        if (a == b) {
            return true;
        }
        String fa = factionOf(a);
        String fb = factionOf(b);
        return fa != null && Objects.equals(fa, fb);
    }

    /** True if the entity is an active Ageless Arsenals combatant eligible to be targeted by rivals/mobs. */
    public static boolean isTargetableModCombatant(LivingEntity candidate) {
        return candidate != null
            && candidate.isAlive()
            && !candidate.isSpectator()
            && isEnemy(candidate)
            && !(candidate instanceof VexOracleEntity)
            && !(candidate instanceof HiveGhostEntity);
    }

    /** True when candidate belongs to a different Ageless Arsenals faction than self. */
    public static boolean isRivalFaction(LivingEntity self, LivingEntity candidate) {
        if (self == null || candidate == null || self == candidate || !isTargetableModCombatant(candidate)) {
            return false;
        }
        String selfFaction = factionOf(self);
        String otherFaction = factionOf(candidate);
        return selfFaction != null && otherFaction != null && !selfFaction.equals(otherFaction);
    }

    /**
     * True when candidate is a hostile/combat Minecraft (or non-Ageless) mob that factions
     * should proactively engage (Zombies, Skeletons, Spiders, Illagers, Piglins, Blazes,
     * Witches, Wardens, Withers, Iron/Snow Golems, etc.). Excludes Creepers from unprovoked
     * aggro to avoid offscreen terrain craters, and excludes passive farm animals/pets.
     */
    public static boolean isValidMinecraftMobTarget(LivingEntity candidate) {
        if (!(candidate instanceof Mob) || !candidate.isAlive() || candidate.isSpectator()) {
            return false;
        }
        if (isEnemy(candidate) || candidate instanceof DungeonNode) {
            return false;
        }
        if (candidate instanceof Creeper) {
            return false;
        }
        if (candidate instanceof TamableAnimal tamable && tamable.isTame()) {
            return false;
        }
        return candidate instanceof Enemy || candidate instanceof AbstractGolem;
    }

    /**
     * Unified damage permission check for enemy projectiles, blasts, clouds, and hazards.
     * Prevents same-faction friendly fire while allowing full damage to players, rival
     * Ageless factions, and Minecraft mobs.
     */
    public static boolean canEnemyHarm(Entity attackerOrProjectile, Entity victimEntity) {
        if (!(victimEntity instanceof LivingEntity victim) || !victim.isAlive() || victim.isSpectator()) {
            return false;
        }
        if (victim instanceof DungeonNode || victim instanceof VexOracleEntity || victim instanceof HiveGhostEntity) {
            return false;
        }
        if (victim instanceof Player player && (player.isCreative() || player.isSpectator())) {
            return false;
        }
        Entity owner = attackerOrProjectile;
        if (owner instanceof Projectile proj && proj.getOwner() != null) {
            owner = proj.getOwner();
        }
        if (owner == victim) {
            return false;
        }
        if (owner != null) {
            if (areSameFaction(owner, victim) || owner.isAlliedTo(victim)) {
                return false;
            }
        }
        return true;
    }
}
