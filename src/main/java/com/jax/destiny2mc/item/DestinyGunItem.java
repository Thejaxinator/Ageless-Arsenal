package com.jax.destiny2mc.item;

import com.jax.destiny2mc.cleanroom.optic.OpticMountSlot;
import com.jax.destiny2mc.cleanroom.state.CleanroomServerEngine;
import com.jax.destiny2mc.marathon.MarathonWeapons;
import com.jax.destiny2mc.progression.GearProgressionEngine;
import com.jax.destiny2mc.weapon.GunDataHelper;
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
            if (MarathonWeapons.isMarathon(this.spec) && GunDataHelper.getInt(itemStack, "mr_pk_rolled", 0) == 0) {
                GunDataHelper.setInt(itemStack, "mr_pk_rolled", 1);
                for (int s = 0; s < 4; s++) {
                    int rolled = WeaponPerkRegistry.getPoolOption(this.spec.index, s, level.random.nextInt(4));
                    GunDataHelper.setInt(itemStack, WeaponPerkRegistry.getSlotKey(s), rolled);
                }
            }
            CleanroomServerEngine.tickInventoryStack(itemStack, level, entity, selected);
        }
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void appendHoverText(ItemStack itemStack, Item.TooltipContext tooltipContext, List list, TooltipFlag tooltipFlag) {
        list.add(Component.literal(this.spec.frameLabel).withStyle(MarathonWeapons.rarityColor(this.spec)));
        GearProgressionEngine.appendWeaponProgressionTooltip(itemStack, list);
        list.add(Component.literal(this.spec.perkTitle).withStyle(ChatFormatting.AQUA));
        list.add(Component.literal(this.spec.perkDesc).withStyle(ChatFormatting.GRAY));
        WeaponPerkRegistry.appendPerkTooltips(itemStack, this.spec, list);
        String controls = MarathonWeapons.HOLD_R_IDS.contains(this.spec.id)
                ? "[LMB] Fire  [RMB] ADS  [R] Reload  [Hold R] Alt-Mode  [O] HUD"
                : "[LMB] Fire  [RMB] ADS  [R] Reload / Rack Jam  [O] HUD Settings";
        list.add(Component.literal(controls).withStyle(ChatFormatting.DARK_GRAY));
    }
}
