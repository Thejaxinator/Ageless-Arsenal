package com.jax.destiny2mc.world.client;

import com.jax.destiny2mc.world.RadiolariaFluids;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import org.joml.Vector3f;

/**
 * Physical client-only fluid rendering extensions for Vex Radiolaria.
 */
@EventBusSubscriber(modid = "destiny2mc", bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class RadiolariaClient {
    private static final ResourceLocation STILL_TEX =
        ResourceLocation.fromNamespaceAndPath("destiny2mc", "block/radiolaria_still");
    private static final ResourceLocation FLOW_TEX =
        ResourceLocation.fromNamespaceAndPath("destiny2mc", "block/radiolaria_flow");

    private RadiolariaClient() {}

    @SubscribeEvent
    public static void onRegisterClientExtensions(RegisterClientExtensionsEvent event) {
        if (RadiolariaFluids.RADIOLARIA_TYPE == null) {
            return;
        }
        event.registerFluidType(new IClientFluidTypeExtensions() {
            @Override
            public ResourceLocation getStillTexture() {
                return STILL_TEX;
            }

            @Override
            public ResourceLocation getFlowingTexture() {
                return FLOW_TEX;
            }

            @Override
            public int getTintColor() {
                return 0xFFFFFFFF;
            }

            @Override
            public Vector3f modifyFogColor(
                Camera camera,
                float partialTick,
                ClientLevel level,
                int renderDistance,
                float darkenWorldAmount,
                Vector3f fluidFogColor
            ) {
                return new Vector3f(0.86F, 0.96F, 0.99F);
            }
        }, RadiolariaFluids.RADIOLARIA_TYPE);
    }
}
