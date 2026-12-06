package com.jax.destiny2mc.world;

import com.jax.destiny2mc.ModRegistries;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

/**
 * Registers the 12 themed Destiny faction architecture & biome blocks (Fallen, Hive, Vex, Cabal)
 * applied across macro-region biome surfaces, worldgen features, and stronghold/decor structures.
 */
@EventBusSubscriber(modid = "destiny2mc", bus = EventBusSubscriber.Bus.MOD)
public final class FactionWorldContent {
    public record FactionBlockSpec(
            String id,
            String factionLabel,
            ChatFormatting color,
            float destroyTime,
            float explosionResistance,
            SoundType sound,
            int lightLevel,
            boolean emissiveCore
    ) {}

    public static final List<FactionBlockSpec> SPECS = List.of(
            // Fallen (House Dusk / Cosmodrome Ketch)
            new FactionBlockSpec("fallen_ketch_plating", "Fallen Architecture", ChatFormatting.AQUA, 3.5f, 9.0f, SoundType.COPPER, 0, false),
            new FactionBlockSpec("fallen_splice_grate", "Fallen Architecture", ChatFormatting.AQUA, 3.0f, 8.0f, SoundType.COPPER_GRATE, 0, false),
            new FactionBlockSpec("fallen_ether_conduit", "Fallen Ether Tech", ChatFormatting.AQUA, 3.2f, 9.0f, SoundType.AMETHYST, 12, true),

            // Hive (Calcified Chitin / Dreadnaught / Soulfire)
            new FactionBlockSpec("hive_chitin_stone", "Hive Architecture", ChatFormatting.GREEN, 3.5f, 9.0f, SoundType.BONE_BLOCK, 0, false),
            new FactionBlockSpec("hive_runed_basalt", "Hive Architecture", ChatFormatting.GREEN, 4.0f, 10.0f, SoundType.BASALT, 0, false),
            new FactionBlockSpec("hive_soulfire_brazier", "Hive Ritual Node", ChatFormatting.GREEN, 3.5f, 10.0f, SoundType.DEEPSLATE_BRICKS, 13, true),

            // Vex (Nessus / Vault Machined Monoliths & Brass)
            new FactionBlockSpec("vex_machined_stone", "Vex Architecture", ChatFormatting.GOLD, 4.0f, 11.0f, SoundType.DEEPSLATE_TILES, 0, false),
            new FactionBlockSpec("vex_brass_casing", "Vex Architecture", ChatFormatting.GOLD, 4.0f, 11.0f, SoundType.NETHERITE_BLOCK, 0, false),
            new FactionBlockSpec("vex_optic_core", "Vex Network Node", ChatFormatting.AQUA, 3.8f, 11.0f, SoundType.AMETHYST_CLUSTER, 14, true),

            // Cabal (Red Legion / Imperial Munitions Bunkers)
            new FactionBlockSpec("cabal_imperial_plating", "Cabal Architecture", ChatFormatting.RED, 4.5f, 14.0f, SoundType.ANVIL, 0, false),
            new FactionBlockSpec("cabal_bastion_trim", "Cabal Architecture", ChatFormatting.RED, 4.2f, 12.0f, SoundType.METAL, 0, false),
            new FactionBlockSpec("cabal_thermal_vent", "Cabal Thermal Node", ChatFormatting.GOLD, 4.0f, 12.0f, SoundType.LANTERN, 12, true)
    );

    public static final Map<String, Block> BLOCKS = new LinkedHashMap<>();

    private FactionWorldContent() {}

    public static ResourceLocation key(String path) {
        return ResourceLocation.fromNamespaceAndPath("destiny2mc", path);
    }

    public static Block blockOrFallback(String id, Block fallback) {
        Block b = BLOCKS.get(id);
        if (b != null) return b;
        Block reg = BuiltInRegistries.BLOCK.get(key(id));
        return reg != Blocks.AIR ? reg : fallback;
    }

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.BLOCK, helper -> {
            for (FactionBlockSpec spec : SPECS) {
                BlockBehaviour.Properties props = BlockBehaviour.Properties.of()
                        .strength(spec.destroyTime(), spec.explosionResistance())
                        .sound(spec.sound())
                        .requiresCorrectToolForDrops();
                if (spec.lightLevel() > 0) {
                    int light = spec.lightLevel();
                    props = props.lightLevel(s -> light);
                }
                Block block = new Block(props);
                BLOCKS.put(spec.id(), block);
                helper.register(key(spec.id()), block);
            }
        });

        event.register(Registries.ITEM, helper -> {
            for (FactionBlockSpec spec : SPECS) {
                Block block = BLOCKS.get(spec.id());
                Rarity rarity = spec.emissiveCore() ? Rarity.UNCOMMON : Rarity.COMMON;
                helper.register(key(spec.id()), new BlockItem(block, new Item.Properties().rarity(rarity)) {
                    @Override
                    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
                        lines.add(Component.literal(spec.factionLabel()
                                + (spec.emissiveCore() ? " • Salvage Core (Silk Touch keeps block)" : " • Structural Block"))
                                .withStyle(spec.color()));
                    }
                });
            }
        });
    }

    @SubscribeEvent
    public static void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (!event.getTabKey().equals(ModRegistries.ARSENAL_TAB.getKey())) return;
        for (FactionBlockSpec spec : SPECS) {
            Item item = BuiltInRegistries.ITEM.get(key(spec.id()));
            if (item != net.minecraft.world.item.Items.AIR) {
                event.accept(item);
            }
        }
    }
}
