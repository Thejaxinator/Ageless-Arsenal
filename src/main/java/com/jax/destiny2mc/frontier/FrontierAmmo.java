package com.jax.destiny2mc.frontier;

import com.jax.destiny2mc.ageless.WeaponProgram;
import com.jax.destiny2mc.ageless.WeaponPrograms;
import com.jax.destiny2mc.cleanroom.component.GunStateAccess;
import com.jax.destiny2mc.item.DestinyGunItem;
import com.jax.destiny2mc.item.SpecialAmmoItem;
import com.jax.destiny2mc.weapon.GunDataHelper;
import com.jax.destiny2mc.weapon.ServerBallisticsEngine;
import com.jax.destiny2mc.weapon.WeaponSpec;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class FrontierAmmo {
    public static int amount(WeaponSpec w) {
        return w.index < 40
                ? (w.perkId == 20 ? 30 : 8)
                : (w.archetype == 6 ? 100 : w.archetype == 7 ? 2 : w.archetype == 8 ? 4 : 8);
    }

    public static int capacity(WeaponSpec w) {
        return w.index < 40
                ? (w.perkId == 20 ? 120 : w.perkId == 35 ? 144 : 28)
                : (w.archetype == 6 ? 400 : w.archetype == 7 ? 8 : w.archetype == 8 ? 16 : 32);
    }

    public static int consume(Player p, WeaponSpec w) {
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (s.getItem() instanceof SpecialAmmoItem) {
                if (!p.isCreative()) s.shrink(1);
                return amount(w);
            }
        }
        return 0;
    }

    private static boolean acceptsBrick(WeaponSpec spec) {
        var program = WeaponPrograms.server(spec);
        return program == null || program.feed() != WeaponProgram.Feed.CAPACITOR;
    }

    public static void use(Player p, ItemStack brick) {
        boolean changed = false;
        for (int i = 0; i < 36; i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (!(s.getItem() instanceof DestinyGunItem g) || com.jax.destiny2mc.cleanroom.ammo.AmmoTierResolver.of(g.spec) != com.jax.destiny2mc.cleanroom.ammo.AmmoTier.SPECIAL || g.spec.perkId == 17 || !acceptsBrick(g.spec)) {
                continue;
            }
            int cap = capacity(g.spec);
            int cur = GunDataHelper.getReserve(s, g.spec);
            if (cur >= cap) continue;
            int nextRes = Math.min(cap, cur + amount(g.spec));
            ItemStack updated = GunStateAccess.copyUpdated(s, p, prev -> prev.withReserve(nextRes));
            p.getInventory().setItem(i, updated);
            changed = true;
        }
        if (changed) {
            if (!p.isCreative()) brick.shrink(1);
            p.getInventory().setChanged();
            p.containerMenu.broadcastChanges();
            ServerBallisticsEngine.playSound(p.level(), p.getX(), p.getY(), p.getZ(), "entity.experience_orb.pickup", 0.8f, 1.5f);
        }
    }
}
