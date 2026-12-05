package com.jax.destiny2mc.cleanroom.component;

import com.jax.destiny2mc.cleanroom.ammo.HeavyAmmoComponent;
import com.jax.destiny2mc.cleanroom.ammo.HeavyAmmoItem;
import com.jax.destiny2mc.cleanroom.ballistics.CleanroomBulletEntity;
import com.jax.destiny2mc.cleanroom.optic.OpticMountData;
import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * NeoForge 1.21.1 DeferredRegisters for clean-room DataComponentTypes, Heavy Ammo attachments/items,
 * and transient ballistic entities.
 */
public final class CleanroomRegistries {
    public static final String MOD_ID = "destiny2mc";

    public static final DeferredRegister.DataComponents DATA_COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, MOD_ID);

    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.ENTITY_TYPE, MOD_ID);

    public static final DeferredRegister.Items ITEMS =
            DeferredRegister.createItems(MOD_ID);

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, MOD_ID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<GunStateComponent>> GUN_STATE =
            DATA_COMPONENTS.registerComponentType("cleanroom_gun_state", builder -> builder
                    .persistent(GunStateComponent.CODEC)
                    .networkSynchronized(GunStateComponent.STREAM_CODEC)
                    .cacheEncoding());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<HeavyAmmoComponent>> HEAVY_AMMO =
            DATA_COMPONENTS.registerComponentType("heavy_ammo_state", builder -> builder
                    .persistent(HeavyAmmoComponent.CODEC)
                    .networkSynchronized(HeavyAmmoComponent.STREAM_CODEC)
                    .cacheEncoding());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<OpticMountData>> OPTIC_MOUNT =
            DATA_COMPONENTS.registerComponentType("optic_mount", builder -> builder
                    .persistent(OpticMountData.CODEC)
                    .networkSynchronized(OpticMountData.STREAM_CODEC));

    public static final DeferredHolder<Item, HeavyAmmoItem> HEAVY_AMMO_ITEM =
            ITEMS.register("heavy_ammo", HeavyAmmoItem::new);

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Integer>> PLAYER_HEAVY_POOL =
            ATTACHMENTS.register("player_heavy_reserve", () -> AttachmentType.builder(() -> 0)
                    .serialize(Codec.INT)
                    .copyOnDeath()
                    .build());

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
        ITEMS.register(modEventBus);
        ATTACHMENTS.register(modEventBus);
        ENTITIES.register(modEventBus);
    }
}
