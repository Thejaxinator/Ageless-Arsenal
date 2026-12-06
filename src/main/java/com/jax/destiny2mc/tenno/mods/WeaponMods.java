package com.jax.destiny2mc.tenno.mods;

import com.jax.destiny2mc.progression.GearProgressionEngine;
import com.jax.destiny2mc.tenno.TennoGunItem;
import com.jax.destiny2mc.tenno.melee.TennoMeleeItem;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/**
 * The physical weapon owns its ordered socket IDs. The wielder owns the cards and their ranks.
 * Enforces 8.0 Warframe Mod Capacity (WeaponRank vs GunsmithFloor, Catalyst 2x, and Forma Slot Polarity halving).
 */
public final class WeaponMods {
    private static final String KEY = "ageless_weapon_mods";
    private WeaponMods() {}

    private static boolean isWeapon(ItemStack stack) {
        return stack != null && !stack.isEmpty()
            && (stack.getItem() instanceof TennoGunItem || stack.getItem() instanceof TennoMeleeItem);
    }

    public static List<WeaponMod> installed(ItemStack stack) {
        if (!isWeapon(stack)) return List.of();
        var data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        if (!data.contains(KEY)) return List.of();
        var result = new LinkedHashSet<WeaponMod>();
        for (Tag entry : data.copyTag().getList(KEY, Tag.TAG_STRING)) {
            var mod = WeaponMod.byId(entry.getAsString());
            if (mod != null && mod.fits(stack)) result.add(mod);
        }
        return List.copyOf(result);
    }

    /** Validate mutations on the server thread, enforcing Rank/Gunsmith/Forma Mod Capacity! */
    public static boolean install(Player player, ItemStack stack, WeaponMod mod) {
        if (!(player instanceof ServerPlayer sp) || mod == null || !mod.fits(stack)
                || ModCollection.rank(player, mod.id()) < 0 || installed(stack).contains(mod)) return false;
        if (!sp.isCreative() && !GearProgressionEngine.canFitWarframeMod(player, stack, mod)) {
            int cap = GearProgressionEngine.effectiveWarframeModCapacity(player, stack);
            int cur = GearProgressionEngine.currentTotalModDrain(player, stack);
            sp.displayClientMessage(Component.literal(
                    "Insufficient Mod Capacity (" + cur + "/" + cap + ") — level weapon, install Catalyst, or apply Forma Polarity!")
                    .withStyle(ChatFormatting.RED), true);
            return false;
        }
        ItemStack copy = stack.copy();
        CustomData.update(DataComponents.CUSTOM_DATA, copy, root -> {
            ListTag ids = root.getList(KEY, Tag.TAG_STRING);
            ids.add(StringTag.valueOf(mod.id()));
            root.put(KEY, ids);
        });
        stack.applyComponents(copy.getComponentsPatch());
        return true;
    }

    /** Players may remove a dormant socket inherited from a different wielder. */
    public static boolean remove(ItemStack stack, WeaponMod mod) {
        if (mod == null || !installed(stack).contains(mod)) return false;
        ItemStack copy = stack.copy();
        CustomData.update(DataComponents.CUSTOM_DATA, copy, root -> {
            var ids = root.getList(KEY, Tag.TAG_STRING);
            ids.removeIf(id -> mod.id().equals(id.getAsString()));
            if (ids.isEmpty()) root.remove(KEY);
        });
        stack.applyComponents(copy.getComponentsPatch());
        return true;
    }

    public static Map<ModStat, Double> bonuses(Player wielder, ItemStack stack) {
        if (wielder == null) return Map.of();
        var cards = installed(stack);
        if (cards.isEmpty()) return Map.of();
        var active = new EnumMap<ModStat, Double>(ModStat.class);
        var elementOrder = new ArrayList<ModStat>();
        var rawElements = new EnumMap<ModStat, Double>(ModStat.class);
        int cap = GearProgressionEngine.effectiveWarframeModCapacity(wielder, stack);
        int runningDrain = 0;
        for (int idx = 0; idx < cards.size() && idx < 8; idx++) {
            var card = cards.get(idx);
            int rank = ModCollection.rank(wielder, card.id());
            if (rank < 0) continue;
            int drain = GearProgressionEngine.computeModDrainForSlot(wielder, stack, card, idx);
            if (!wielder.isCreative() && runningDrain + drain > cap) {
                continue; // Dormant when exceeding active capacity
            }
            runningDrain += drain;
            for (var step : card.steps()) {
                double val = card.value(step, rank);
                if (step.stat().isBaseElement()) {
                    if (!rawElements.containsKey(step.stat())) elementOrder.add(step.stat());
                    rawElements.merge(step.stat(), val, Double::sum);
                } else {
                    active.merge(step.stat(), val, Double::sum);
                }
            }
        }
        for (int i = 0; i < elementOrder.size(); i += 2) {
            ModStat first = elementOrder.get(i);
            if (i + 1 < elementOrder.size()) {
                ModStat second = elementOrder.get(i + 1);
                ModStat combined = ModStat.combine(first, second);
                active.merge(combined, rawElements.get(first) + rawElements.get(second), Double::sum);
            } else {
                active.merge(first, rawElements.get(first), Double::sum);
            }
        }
        return Map.copyOf(active);
    }

    public static double bonus(Player wielder, ItemStack stack, ModStat stat) {
        return bonuses(wielder, stack).getOrDefault(stat, 0d);
    }

    public static String elementalSummary(Player wielder, ItemStack stack) {
        var active = bonuses(wielder, stack);
        if (active.isEmpty()) return "";
        return active.entrySet().stream()
            .filter(e -> e.getKey().isElemental() && e.getValue() > 0)
            .map(e -> e.getKey().label() + " +" + Math.round(e.getValue() * 100) + "%")
            .collect(Collectors.joining("  ·  "));
    }
}
