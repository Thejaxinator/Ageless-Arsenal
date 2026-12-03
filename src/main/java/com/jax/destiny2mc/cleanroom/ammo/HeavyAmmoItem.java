package com.jax.destiny2mc.cleanroom.ammo;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Dedicated Heavy Ammo Brick item (destiny2mc:heavy_ammo).
 * Refills ONLY AmmoTier.HEAVY weapons and never interacts with Primary or Special reserves.
 */
public final class HeavyAmmoItem extends Item {
    public HeavyAmmoItem() {
        super(new Item.Properties().stacksTo(64).rarity(Rarity.EPIC));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack brick = player.getItemInHand(hand);
        if (!level.isClientSide()) {
            HeavyAmmoSystem.useBrick(player, brick);
        }
        return InteractionResultHolder.sidedSuccess(brick, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Restores Heavy Weapon reserves (Rockets, Heavy LFRs, Heavy Snipers & LMGs)")
                .withStyle(ChatFormatting.LIGHT_PURPLE));
    }
}
