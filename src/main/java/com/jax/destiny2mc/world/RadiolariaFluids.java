package com.jax.destiny2mc.world;

import com.jax.destiny2mc.ModRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.RegisterEvent;

/**
 * Registers real Vex Radiolaria fluid: FluidType, source/flowing fluids,
 * damaging LiquidBlock, and Radiolaria Bucket item.
 */
@EventBusSubscriber(modid = "destiny2mc", bus = EventBusSubscriber.Bus.MOD)
public final class RadiolariaFluids {
    public static FluidType RADIOLARIA_TYPE;
    public static BaseFlowingFluid.Source RADIOLARIA_SOURCE;
    public static BaseFlowingFluid.Flowing RADIOLARIA_FLOWING;
    public static LiquidBlock RADIOLARIA_BLOCK;
    public static Item RADIOLARIA_BUCKET;

    private static BaseFlowingFluid.Properties FLUID_PROPERTIES;

    private RadiolariaFluids() {}

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("destiny2mc", path);
    }

    private static BaseFlowingFluid.Properties fluidProperties() {
        if (FLUID_PROPERTIES == null) {
            FLUID_PROPERTIES = new BaseFlowingFluid.Properties(
                () -> RADIOLARIA_TYPE,
                () -> RADIOLARIA_SOURCE,
                () -> RADIOLARIA_FLOWING
            )
                .slopeFindDistance(4)
                .levelDecreasePerBlock(1)
                .tickRate(6)
                .block(() -> RADIOLARIA_BLOCK)
                .bucket(() -> RADIOLARIA_BUCKET);
        }
        return FLUID_PROPERTIES;
    }

    private static void ensureFluids() {
        if (RADIOLARIA_SOURCE == null) {
            RADIOLARIA_SOURCE = new BaseFlowingFluid.Source(fluidProperties());
        }
        if (RADIOLARIA_FLOWING == null) {
            RADIOLARIA_FLOWING = new BaseFlowingFluid.Flowing(fluidProperties());
        }
    }

    @SubscribeEvent
    public static void onRegister(RegisterEvent event) {
        event.register(NeoForgeRegistries.Keys.FLUID_TYPES, helper -> {
            RADIOLARIA_TYPE = new FluidType(FluidType.Properties.create()
                .descriptionId("block.destiny2mc.radiolaria")
                .lightLevel(14)
                .density(1150)
                .viscosity(1200)
                .canSwim(true)
                .canDrown(true)
                .canPushEntity(true)
                .supportsBoating(true)
                .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)
                .sound(SoundActions.FLUID_VAPORIZE, SoundEvents.FIRE_EXTINGUISH)
            );
            helper.register(id("radiolaria"), RADIOLARIA_TYPE);
        });

        event.register(Registries.FLUID, helper -> {
            ensureFluids();
            helper.register(id("radiolaria"), RADIOLARIA_SOURCE);
            helper.register(id("flowing_radiolaria"), RADIOLARIA_FLOWING);
        });

        event.register(Registries.BLOCK, helper -> {
            ensureFluids();
            RADIOLARIA_BLOCK = new RadiolariaLiquidBlock(
                RADIOLARIA_SOURCE,
                BlockBehaviour.Properties.of()
                    .mapColor(MapColor.QUARTZ)
                    .replaceable()
                    .noCollission()
                    .strength(100.0F)
                    .pushReaction(PushReaction.DESTROY)
                    .noLootTable()
                    .liquid()
                    .sound(SoundType.EMPTY)
                    .lightLevel(state -> 14)
            );
            helper.register(id("radiolaria"), RADIOLARIA_BLOCK);
        });

        event.register(Registries.ITEM, helper -> {
            ensureFluids();
            RADIOLARIA_BUCKET = new BucketItem(
                RADIOLARIA_SOURCE,
                new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)
            );
            helper.register(id("radiolaria_bucket"), RADIOLARIA_BUCKET);
        });
    }

    @SubscribeEvent
    public static void onBuildTab(BuildCreativeModeTabContentsEvent event) {
        if (RADIOLARIA_BUCKET != null && event.getTabKey().equals(ModRegistries.ARSENAL_TAB.getKey())) {
            event.accept(RADIOLARIA_BUCKET);
        }
    }
}
