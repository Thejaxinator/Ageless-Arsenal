package com.jax.destiny2mc.armor;

import com.jax.destiny2mc.progression.ArsenalRarity;
import com.jax.destiny2mc.progression.GearProgressionEngine;
import com.jax.destiny2mc.progression.WeaponTierClassifier;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.Unbreakable;

/** Unbreakable Destiny ArmorItem + Rank 0-20 progression & "3+1" set tooltips. */
public final class ArsenalArmorItem extends ArmorItem {
    public final ArmorPiece piece;

    public ArsenalArmorItem(ArmorPiece piece) {
        super(piece.suit.holder, piece.type, new Properties()
                .stacksTo(1)
                .component(DataComponents.UNBREAKABLE, new Unbreakable(false))
                .rarity(piece.exotic ? Rarity.EPIC : Rarity.RARE));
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
