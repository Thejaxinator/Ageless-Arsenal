package com.jax.destiny2mc.marathon;

import com.jax.destiny2mc.ModRegistries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

/**
 * Dedicated Creative Mode Tab for the 16 Marathon (Tau Ceti IV Runner) firearms,
 * ordered by Rarity (4 Rare -> 11 Legendary -> 1 Exotic) and isolated from ARSENAL_TAB.
 */
@EventBusSubscriber(modid = "destiny2mc", bus = EventBusSubscriber.Bus.MOD)
public final class MarathonCreativeTab {
    public static final ResourceKey<CreativeModeTab> KEY =
            ResourceKey.create(Registries.CREATIVE_MODE_TAB, ResourceLocation.fromNamespaceAndPath("destiny2mc", "marathon"));

    private MarathonCreativeTab() {}

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.CREATIVE_MODE_TAB, helper -> helper.register(KEY.location(),
                CreativeModeTab.builder()
                        .title(Component.translatable("itemGroup.destiny2mc.marathon"))
                        .icon(() -> stack("wstr_combat_shotgun"))
                        .withTabsAfter(ModRegistries.ARSENAL_TAB.getId())
                        .displayItems((parameters, output) -> {
                            for (String id : MarathonWeapons.ORDERED_IDS) {
                                ItemStack st = stack(id);
                                if (!st.isEmpty()) {
                                    output.accept(st);
                                }
                            }
                        })
                        .build()));
    }

    private static ItemStack stack(String path) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("destiny2mc", path)).getDefaultInstance();
    }
}
