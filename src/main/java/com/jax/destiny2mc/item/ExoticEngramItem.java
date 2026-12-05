package com.jax.destiny2mc.item;

import com.jax.destiny2mc.progression.ExoticRitualAndLoadoutEngine;
import com.jax.destiny2mc.progression.ProgressionComponents;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Volatile / Stabilized Exotic Engram.
 * Must be stabilized via Thermal Core (90s Blaze/Magma), Kinetic Lightning Rod, or Deep Resonance (Y<0 Sculk)
 * and decoded at the Cryptarch Decoder or Energy Binder using 100% Knockout protection.
 */
public class ExoticEngramItem extends Item {
    public ExoticEngramItem() {
        super(new Item.Properties().stacksTo(16).rarity(Rarity.EPIC)
                .component(ProgressionComponents.ENGRAM_RITUAL.get(), ProgressionComponents.EngramRitualData.VOLATILE));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return ExoticRitualAndLoadoutEngine.isEngramStabilized(stack);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && player instanceof ServerPlayer sp) {
            if (!ExoticRitualAndLoadoutEngine.isEngramStabilized(stack) && !sp.isCreative()) {
                sp.displayClientMessage(Component.literal(
                        "Volatile Exotic Engram! Stabilize via: [1] 90s near Blaze Spawner/Magma, [2] Thunderstorm Copper Lightning Rod, or [3] 60s Deep Dark Sculk Shrieker (<Y=0, no Warden).")
                        .withStyle(ChatFormatting.GOLD), true);
            } else {
                sp.displayClientMessage(Component.literal(
                        "Stabilized Exotic Engram ready — decode at a Cryptarch Decoder or Energy Binder!")
                        .withStyle(ChatFormatting.AQUA), true);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        var data = stack.getOrDefault(ProgressionComponents.ENGRAM_RITUAL.get(),
                ProgressionComponents.EngramRitualData.VOLATILE);
        if (data.stabilized()) {
            lines.add(Component.literal("STABILIZED — Decode at Cryptarch Decoder / Energy Binder (100% Knockout)")
                    .withStyle(ChatFormatting.GOLD));
        } else {
            lines.add(Component.literal("VOLATILE — Requires Survival Stabilization Ritual before decoding:")
                    .withStyle(ChatFormatting.RED));
            lines.add(Component.literal(" • Thermal Core: 90s within 8m of Nether Blaze Spawner / Magma")
                    .withStyle(ChatFormatting.GRAY));
            lines.add(Component.literal(" • Kinetic Charge: Anchor to sky-exposed Copper Lightning Rod in Storm")
                    .withStyle(ChatFormatting.GRAY));
            lines.add(Component.literal(" • Deep Resonance: 60s below Y=0 near Sculk Shriekers (no Warden)")
                    .withStyle(ChatFormatting.GRAY));
            if (data.progressTicks() > 0) {
                lines.add(Component.literal("Active Ritual [" + data.activeRitual() + "]: " + (data.progressTicks() / 20) + "s")
                        .withStyle(ChatFormatting.AQUA));
            }
        }
    }
}
