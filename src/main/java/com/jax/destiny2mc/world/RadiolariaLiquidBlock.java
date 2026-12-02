package com.jax.destiny2mc.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;

/**
 * Luminous white Vex Radiolaria fluid block.
 * Behaves as a real flowing Minecraft fluid while dealing periodic Vex-immune arc contact damage
 * and emitting electric spark / end-rod particles at the surface.
 */
public class RadiolariaLiquidBlock extends LiquidBlock {
    public static final ResourceKey<DamageType> RADIOLARIA_DAMAGE = ResourceKey.create(
        Registries.DAMAGE_TYPE,
        ResourceLocation.fromNamespaceAndPath("destiny2mc", "radiolaria")
    );

    private static final float CONTACT_DAMAGE = 1.0F;
    private static final int DAMAGE_INTERVAL_TICKS = 12;

    public RadiolariaLiquidBlock(FlowingFluid fluid, BlockBehaviour.Properties properties) {
        super(fluid, properties);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        super.entityInside(state, level, pos, entity);
        if (level.isClientSide) {
            return;
        }
        if (!(entity instanceof LivingEntity living)) {
            return;
        }
        if (entity instanceof Player player && (player.isCreative() || player.isSpectator())) {
            return;
        }
        if (isVexEntity(entity)) {
            return;
        }
        if (entity.tickCount % DAMAGE_INTERVAL_TICKS == 0) {
            DamageSource source = createDamageSource(level);
            living.hurt(source, CONTACT_DAMAGE);
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        super.animateTick(state, level, pos, random);
        if (random.nextInt(6) == 0 && level.getBlockState(pos.above()).isAir()) {
            double x = pos.getX() + random.nextDouble();
            double y = pos.getY() + 0.92D;
            double z = pos.getZ() + random.nextDouble();
            if (random.nextInt(3) == 0) {
                level.addParticle(ParticleTypes.ELECTRIC_SPARK, x, y, z, 0.0D, 0.04D, 0.0D);
            } else {
                level.addParticle(ParticleTypes.END_ROD, x, y, z, 0.0D, 0.02D, 0.0D);
            }
        }
    }

    private static DamageSource createDamageSource(Level level) {
        var holder = level.registryAccess()
            .registryOrThrow(Registries.DAMAGE_TYPE)
            .getHolder(RADIOLARIA_DAMAGE);
        if (holder.isPresent()) {
            return new DamageSource(holder.get());
        }
        return level.damageSources().magic();
    }

    private static boolean isVexEntity(Entity entity) {
        ResourceLocation key = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
        if (!"destiny2mc".equals(key.getNamespace())) {
            return false;
        }
        String path = key.getPath();
        return path.startsWith("vex_")
            || path.equals("atheon_boss")
            || path.equals("protheon_boss")
            || path.equals("persys_boss")
            || path.equals("templar")
            || path.equals("akelous");
    }
}
