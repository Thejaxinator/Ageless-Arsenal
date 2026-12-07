package com.jax.destiny2mc.binder;

import com.jax.destiny2mc.ModRegistries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.GameRules;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

/**
 * Registers Mote of Light (used for Field XP Telemetry and Exotic Awakening rituals) and its Faction drops.
 */
@EventBusSubscriber(modid = "destiny2mc", bus = EventBusSubscriber.Bus.MOD)
public final class BinderContent {
    public static final ResourceLocation MOTE = id("mote_of_light");

    private BinderContent() {}

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("destiny2mc", path);
    }

    @SubscribeEvent
    public static void register(RegisterEvent e) {
        e.register(Registries.ITEM, h -> h.register(MOTE, new Item(new Item.Properties().rarity(Rarity.UNCOMMON))));
    }

    @SubscribeEvent
    public static void tab(BuildCreativeModeTabContentsEvent e) {
        if (e.getTabKey().equals(ModRegistries.ARSENAL_TAB.getKey())) {
            e.accept(BuiltInRegistries.ITEM.get(MOTE));
        }
    }

    @EventBusSubscriber(modid = "destiny2mc")
    public static final class Loot {
        @SubscribeEvent
        public static void death(LivingDropsEvent e) {
            var victim = e.getEntity();
            if (!(victim.level() instanceof ServerLevel level) || !FactionEnemies.isEnemy(victim) ||
                    !level.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)) return;
            if (!e.isRecentlyHit()) return;
            boolean boss = FactionEnemies.isBoss(victim);
            boolean elite = !boss && victim.getMaxHealth() >= 45.0f;
            if (!boss && !elite && victim.getRandom().nextFloat() >= 0.38f) return;
            int count = boss ? 5 : (elite ? (1 + victim.getRandom().nextInt(2)) : 1);
            var item = new ItemStack(BuiltInRegistries.ITEM.get(MOTE), count);
            e.getDrops().add(new ItemEntity(level, victim.getX(), victim.getY() + 0.25, victim.getZ(), item));
        }
    }
}
