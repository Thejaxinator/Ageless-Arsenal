package com.jax.destiny2mc.tenno;

import com.jax.destiny2mc.cleanroom.component.CleanroomRegistries;
import com.jax.destiny2mc.cleanroom.component.GunStateComponent;
import com.jax.destiny2mc.cleanroom.optic.OpticMountSlot;
import com.jax.destiny2mc.cleanroom.state.CleanroomServerEngine;
import com.jax.destiny2mc.progression.GearProgressionEngine;
import com.jax.destiny2mc.weapon.GunDataHelper;
import java.util.List;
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

/** An independent Tenno weapon item integrated with 8.0 Rank 0-30, Forma Polarities, and Fouling. */
public final class TennoGunItem extends Item implements OpticMountSlot {
    private final TennoGunSpec spec;

    public TennoGunItem(TennoGunSpec spec) {
        super(new Properties().stacksTo(1).rarity(spec.variant().equals("Standard") ? Rarity.COMMON : Rarity.RARE));
        this.spec = spec;
    }

    public TennoGunSpec profile() {
        return spec;
    }

    public static int magazine(ItemStack stack) {
        if (!(stack.getItem() instanceof TennoGunItem gun)) return 0;
        GunStateComponent gs = stack.get(CleanroomRegistries.GUN_STATE.get());
        if (gs != null && gs.magazineAmmo() >= 0) {
            int chamberBonus = (gs.magazineAmmo() == 0 && gs.chambered()) ? 1 : 0;
            return Math.max(0, gs.magazineAmmo() + chamberBonus);
        }
        return Math.max(0, GunDataHelper.getInt(stack, "wf_mag", gun.spec.magazine()));
    }

    public static int magazine(Player holder, ItemStack stack) {
        if (!(stack.getItem() instanceof TennoGunItem)) return 0;
        return loaded(stack, TennoGunStats.of(holder, stack));
    }

    public static int loaded(ItemStack stack, TennoGunStats stats) {
        return Math.min(magazine(stack), stats.magazine());
    }

    public static long reloadUntil(ItemStack stack) {
        GunStateComponent gs = stack.get(CleanroomRegistries.GUN_STATE.get());
        if (gs != null) {
            return gs.reloadEndGameTick();
        }
        return GunDataHelper.getLong(stack, "wf_reload");
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !ItemStack.isSameItem(oldStack, newStack);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity holder, int slot, boolean selected) {
        if (!level.isClientSide) {
            CleanroomServerEngine.tickInventoryStack(stack, level, holder, selected);
        }
    }

    @Override
    public boolean canAttackBlock(BlockState state, Level level, BlockPos pos, Player player) {
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        GearProgressionEngine.appendWeaponProgressionTooltip(stack, lines);
    }
}
