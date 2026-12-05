package com.jax.destiny2mc.entity;

import com.jax.destiny2mc.ModRegistries;
import com.jax.destiny2mc.binder.FactionEnemies;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;

public class ShrapnelPelletEntity extends ThrowableItemProjectile {
   public ShrapnelPelletEntity(EntityType var1, Level var2) {
      super(var1, var2);
   }

   public ShrapnelPelletEntity(Level var1, LivingEntity var2) {
      super((EntityType)ModRegistries.SHRAPNEL_PELLET_ENTITY.get(), var2, var1);
   }

   protected Item getDefaultItem() {
      return (Item)ModRegistries.SHRAPNEL_PELLET_ITEM.get();
   }

   protected double getDefaultGravity() {
      return 0.012;
   }

   public void tick() {
      super.tick();
      if (super.tickCount > 55) {
         this.discard();
      } else if (this.level() instanceof ServerLevel sl) {
         sl.sendParticles(ParticleTypes.FLAME, this.getX(), this.getY(), this.getZ(), 1, 0.03, 0.03, 0.03, 0.01);
      }
   }

   protected void onHitEntity(EntityHitResult var1) {
      super.onHitEntity(var1);
      Level var2 = this.level();
      if (!var2.isClientSide) {
         Entity var3 = var1.getEntity();
         Entity owner = this.getOwner();
         if (FactionEnemies.areSameFaction(owner != null ? owner : this, var3)) {
            return;
         }
         if (FactionEnemies.canEnemyHarm(owner != null ? owner : this, var3)) {
            var3.igniteForSeconds(2.0F);
            var3.hurt(this.damageSources().thrown(this, owner), 3.8F);
            if (var2 instanceof ServerLevel sl) {
               sl.sendParticles(ParticleTypes.LAVA, this.getX(), this.getY(), this.getZ(), 10, 0.18, 0.18, 0.18, 0.08);
            }
         }
         this.discard();
      }
   }

   protected void onHitBlock(BlockHitResult var1) {
      super.onHitBlock(var1);
      Level var2 = this.level();
      if (!var2.isClientSide) {
         if (var2 instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.LAVA, this.getX(), this.getY(), this.getZ(), 6, 0.12, 0.12, 0.12, 0.04);
         }
         this.discard();
      }
   }
}
