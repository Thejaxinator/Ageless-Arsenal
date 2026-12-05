package com.jax.destiny2mc.weapon;

import com.jax.destiny2mc.cleanroom.ammo.AmmoTier;
import com.jax.destiny2mc.cleanroom.ammo.AmmoTierResolver;
import com.jax.destiny2mc.cleanroom.ammo.HeavyAmmoSystem;
import com.jax.destiny2mc.cleanroom.component.CleanroomRegistries;
import com.jax.destiny2mc.cleanroom.component.GunStateComponent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

public class GunDataHelper {
    public static CompoundTag readTag(ItemStack itemStack) {
        CustomData customData = itemStack.get(DataComponents.CUSTOM_DATA);
        if (customData == null) {
            return new CompoundTag();
        }
        return customData.copyTag();
    }

    public static void writeTag(ItemStack itemStack, CompoundTag compoundTag) {
        itemStack.set(DataComponents.CUSTOM_DATA, CustomData.of(compoundTag));
    }

    public static int getInt(ItemStack itemStack, String string, int n) {
        CompoundTag compoundTag = GunDataHelper.readTag(itemStack);
        if (compoundTag.contains(string)) {
            return compoundTag.getInt(string);
        }
        return n;
    }

    public static void setInt(ItemStack itemStack, String string, int n) {
        CompoundTag compoundTag = GunDataHelper.readTag(itemStack);
        compoundTag.putInt(string, n);
        GunDataHelper.writeTag(itemStack, compoundTag);
    }

    public static long getLong(ItemStack itemStack, String string) {
        CompoundTag compoundTag = GunDataHelper.readTag(itemStack);
        if (compoundTag.contains(string)) {
            return compoundTag.getLong(string);
        }
        return 0L;
    }

    public static void setLong(ItemStack itemStack, String string, long l) {
        CompoundTag compoundTag = GunDataHelper.readTag(itemStack);
        compoundTag.putLong(string, l);
        GunDataHelper.writeTag(itemStack, compoundTag);
    }

    public static int getMag(ItemStack itemStack, WeaponSpec weaponSpec) {
        GunStateComponent gs = itemStack.get(CleanroomRegistries.GUN_STATE.get());
        if (gs != null && gs.magazineAmmo() >= 0) {
            int chamberBonus = (gs.magazineAmmo() == 0 && gs.chambered()) ? 1 : 0;
            return Math.max(0, gs.magazineAmmo() + chamberBonus);
        }
        return GunDataHelper.getInt(itemStack, "d2_mag", WeaponPerkRegistry.getEffectiveMagSize(itemStack, weaponSpec));
    }

    public static int getReserve(ItemStack itemStack, WeaponSpec weaponSpec) {
        AmmoTier tier = AmmoTierResolver.of(weaponSpec);
        if (tier == AmmoTier.PRIMARY) {
            return 999;
        }
        if (weaponSpec.perkId == 17) {
            return 0;
        }
        if (tier == AmmoTier.HEAVY) {
            return HeavyAmmoSystem.getReserve(itemStack, weaponSpec);
        }
        GunStateComponent gs = itemStack.get(CleanroomRegistries.GUN_STATE.get());
        if (gs != null && gs.reserveAmmo() >= 0) {
            return gs.reserveAmmo();
        }
        if (weaponSpec.perkId == 35) {
            return GunDataHelper.getInt(itemStack, "d2_res", 144);
        }
        if (weaponSpec.perkId == 20) {
            return GunDataHelper.getInt(itemStack, "d2_res", 90);
        }
        if (weaponSpec.index >= 40) {
            return GunDataHelper.getInt(itemStack, "d2_res",
                    weaponSpec.archetype == 6 ? 300 : weaponSpec.archetype == 8 ? 16 : 24);
        }
        return GunDataHelper.getInt(itemStack, "d2_res", 21);
    }
}
