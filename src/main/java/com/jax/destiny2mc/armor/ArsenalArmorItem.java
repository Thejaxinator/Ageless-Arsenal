package com.jax.destiny2mc.armor;

import com.jax.destiny2mc.progression.ArsenalRarity;
import com.jax.destiny2mc.progression.GearProgressionEngine;
import com.jax.destiny2mc.progression.WeaponTierClassifier;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Ordinary ArmorItem behavior + Rank 0-20 progression & "3+1" set tooltips. */
public final class ArsenalArmorItem extends ArmorItem {
    public final ArmorPiece piece;

    public ArsenalArmorItem(ArmorPiece piece) {
        super(piece.suit.holder, piece.type, new Properties()
                .durability(piece.durability)
                .rarity(piece.exotic ? net.minecraft.world.item.Rarity.EPIC : net.minecraft.world.item.Rarity.RARE));
        this.piece = piece;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        ArsenalRarity rarity = WeaponTierClassifier.rarityOfArmor(stack);
        lines.add(Component.literal(piece.setName + " • " + piece.trait).withStyle(rarity.color));
        lines.add(Component.literal(piece.description).withStyle(ChatFormatting.GRAY));
        GearProgressionEngine.appendArmorProgressionTooltip(stack, lines);
    }
}
