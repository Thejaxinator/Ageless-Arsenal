package com.jax.destiny2mc.cleanroom.component;

import com.jax.destiny2mc.cleanroom.ballistics.CleanroomBulletEntity;
import com.jax.destiny2mc.cleanroom.optic.OpticMountData;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * NeoForge 1.21.1 DeferredRegisters for clean-room DataComponentTypes and transient ballistic entities.
 */
public final class CleanroomRegistries {
    public static final String MOD_ID = "destiny2mc";

    public static final DeferredRegister.DataComponents DATA_COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, MOD_ID);

    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.ENTITY_TYPE, MOD_ID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<GunStateComponent>> GUN_STATE =
            DATA_COMPONENTS.registerComponentType("cleanroom_gun_state", builder -> builder
                    .persistent(GunStateComponent.CODEC)
                    .networkSynchronized(GunStateComponent.STREAM_CODEC)
                    .cacheEncoding());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<OpticMountData>> OPTIC_MOUNT =
            DATA_COMPONENTS.registerComponentType("optic_mount", builder -> builder
                    .persistent(OpticMountData.CODEC)
                    .networkSynchronized(OpticMountData.STREAM_CODEC));

    public static final DeferredHolder<EntityType<?>, EntityType<CleanroomBulletEntity>> KINETIC_BULLET =
            ENTITIES.register("cleanroom_bullet", () -> EntityType.Builder
                    .<CleanroomBulletEntity>of(CleanroomBulletEntity::new, MobCategory.MISC)
                    .noSummon()
                    .noSave()
                    .fireImmune()
                    .sized(0.0625f, 0.0625f)
                    .clientTrackingRange(6)
                    .updateInterval(5)
                    .setShouldReceiveVelocityUpdates(false)
                    .build("cleanroom_bullet"));

    private CleanroomRegistries() {}

    public static void register(IEventBus modEventBus) {
        DATA_COMPONENTS.register(modEventBus);
        ENTITIES.register(modEventBus);
    }
}
