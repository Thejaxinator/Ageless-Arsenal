package com.jax.destiny2mc.item;

import com.jax.destiny2mc.cleanroom.optic.OpticMountSlot;
import com.jax.destiny2mc.cleanroom.state.CleanroomServerEngine;
import com.jax.destiny2mc.progression.GearProgressionEngine;
import com.jax.destiny2mc.weapon.WeaponPerkRegistry;
import com.jax.destiny2mc.weapon.WeaponSpec;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public class DestinyGunItem extends Item implements OpticMountSlot {
    public final WeaponSpec spec;

    public DestinyGunItem(WeaponSpec weaponSpec) {
        super(new Item.Properties().stacksTo(1).rarity(weaponSpec.isExotic ? Rarity.EPIC : Rarity.RARE));
        this.spec = weaponSpec;
    }

    @Override
    public boolean canAttackBlock(BlockState blockState, Level level, BlockPos blockPos, Player player) {
        return false;
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !ItemStack.isSameItem(oldStack, newStack);
    }

    @Override
    public boolean isBarVisible(ItemStack itemStack) {
        return false;
    }

    @Override
    public void inventoryTick(ItemStack itemStack, Level level, Entity entity, int slot, boolean selected) {
        if (!level.isClientSide) {
            WeaponPerkRegistry.ensureDualRollInitialized(itemStack, this.spec, level.getRandom());
            WeaponPerkRegistry.onWeaponInventoryTick(itemStack, this.spec, level, entity, selected);
            CleanroomServerEngine.tickInventoryStack(itemStack, level, entity, selected);
        }
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void appendHoverText(ItemStack itemStack, Item.TooltipContext tooltipContext, List list, TooltipFlag tooltipFlag) {
        list.add(Component.literal(this.spec.frameLabel).withStyle(this.spec.isExotic ? ChatFormatting.GOLD : ChatFormatting.LIGHT_PURPLE));
        GearProgressionEngine.appendWeaponProgressionTooltip(itemStack, list);
        list.add(Component.literal(this.spec.perkTitle).withStyle(ChatFormatting.AQUA));
        list.add(Component.literal(this.spec.perkDesc).withStyle(ChatFormatting.GRAY));
        WeaponPerkRegistry.appendPerkTooltips(itemStack, this.spec, list);
        list.add(Component.literal("[I] Examine & Swap Perks  [LMB] Fire  [RMB] ADS  [R] Reload").withStyle(ChatFormatting.DARK_GRAY));
    }
}
