package com.jax.destiny2mc.ageless.materials;

import com.jax.destiny2mc.ModRegistries;
import com.jax.destiny2mc.gunsmith.GunsmithRecipes;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

/**
 * Single canonical material per enemy race across all 8 factions in Ageless Arsenals.
 */
@EventBusSubscriber(modid = "destiny2mc", bus = EventBusSubscriber.Bus.MOD)
public final class FactionComponents {
    public record Salvage(String faction, String id, TagKey<EntityType<?>> source) {
        Salvage(String faction, String id) {
            this(faction, id, TagKey.create(Registries.ENTITY_TYPE, key("salvage/" + faction)));
        }
        public Item item() {
            return BuiltInRegistries.ITEM.get(key(id));
        }
    }

    public static final List<Salvage> ALL = List.of(
        new Salvage("fallen", "ether_induction_coil"),
        new Salvage("vex", "conduit_lens"),
        new Salvage("hive", "runed_marrow"),
        new Salvage("cabal", "breech_seal"),
        new Salvage("taken", "inversion_knot"),
        new Salvage("scorn", "dark_ether_bellows"),
        new Salvage("dread", "resonant_tine"),
        new Salvage("corpus", "fieldron_cell")
    );

    public static ResourceLocation key(String path) {
        return ResourceLocation.fromNamespaceAndPath("destiny2mc", path);
    }

    public static String idForFaction(String faction) {
        if (faction == null) return "ether_induction_coil";
        return switch (faction) {
            case "fallen" -> "ether_induction_coil";
            case "vex" -> "conduit_lens";
            case "hive" -> "runed_marrow";
            case "cabal" -> "breech_seal";
            case "taken" -> "inversion_knot";
            case "scorn" -> "dark_ether_bellows";
            case "dread" -> "resonant_tine";
            case "corpus" -> "fieldron_cell";
            default -> "ether_induction_coil";
        };
    }

    public static Item itemForFaction(String faction) {
        Item item = BuiltInRegistries.ITEM.get(key(idForFaction(faction)));
        return item != Items.AIR ? item : (Item) ModRegistries.PLUNDERED_ETHER_ALLOY.get();
    }

    /** Returns the first canonical race material present in the player's inventory, or null. */
    public static Item findAnySalvageInInventory(Player player) {
        if (player == null) return null;
        for (Salvage part : ALL) {
            Item item = part.item();
            if (item != Items.AIR && GunsmithRecipes.countInInventory(player, item) >= 1) {
                return item;
            }
        }
        return null;
    }

    private static final class Part extends Item {
        private final String faction;
        Part(String faction) {
            super(new Properties().rarity(Rarity.UNCOMMON));
            this.faction = faction;
        }
        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
            lines.add(Component.translatable("salvage.destiny2mc." + faction).withStyle(ChatFormatting.GRAY));
        }
    }

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.ITEM, h -> ALL.forEach(part -> h.register(key(part.id()), new Part(part.faction()))));
        event.register(Registries.RECIPE_TYPE, h -> h.register(key("gunsmith"), GunsmithBlueprint.TYPE));
        event.register(Registries.RECIPE_SERIALIZER, h -> h.register(key("gunsmith"), GunsmithBlueprint.SERIALIZER));
    }

    @SubscribeEvent
    public static void addToTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(ModRegistries.ARSENAL_TAB.getKey())) {
            ALL.forEach(part -> event.accept(part.item()));
        }
    }
}
