package com.jax.destiny2mc.progression.client;

import com.jax.destiny2mc.progression.ArsenalRarity;
import com.jax.destiny2mc.progression.GearProgressionEngine;
import com.jax.destiny2mc.progression.PlayerWallet;
import com.jax.destiny2mc.progression.ProgressionComponents;
import com.jax.destiny2mc.progression.WeaponTierClassifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/**
 * Ageless Arsenal 8.0 HUD Overlay:
 * Displays the 4-Currency Unified Wallet, Field Telemetry 2x XP active timer,
 * Held Weapon Rank 0-30 XP bar, Polarization stars, and Bore Cleanliness / Jammed warning.
 */
@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(modid = "destiny2mc", value = Dist.CLIENT)
public final class ProgressionHudOverlay {
    private ProgressionHudOverlay() {}

    @SubscribeEvent
    public static void onRenderHud(RenderGuiLayerEvent.Post event) {
        if (!event.getName().equals(VanillaGuiLayers.HOTBAR)) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.options.hideGui || player.isSpectator()) return;

        ItemStack held = player.getMainHandItem();
        boolean holdingArsenal = GearProgressionEngine.isProgressableWeapon(held);
        int telTicks = PlayerWallet.clientTelemetryTicks();
        if (!holdingArsenal && telTicks <= 0 && mc.screen == null) return;

        GuiGraphics g = event.getGuiGraphics();
        Font font = mc.font;

        // Top-right compact 4-Currency Wallet strip when holding an Arsenal weapon or Telemetry active
        int sw = g.guiWidth();
        int wx = sw - 186;
        int wy = 6;
        g.fill(wx - 4, wy - 2, sw - 6, wy + 22, 0x980C1016);
        g.fill(wx - 4, wy - 2, sw - 6, wy - 1, 0x448FD0FF);

        String row1 = String.format("G:%d  MC:%d  LS:%d  EC:%d",
                PlayerWallet.glimmer(player),
                PlayerWallet.modComponents(player),
                PlayerWallet.legendaryShards(player),
                PlayerWallet.enhancementCores(player));
        g.drawString(font, row1, wx, wy + 1, 0xFFE6EEF8, false);

        String row2 = telTicks > 0
                ? String.format("2x XP TELEMETRY %d:%02d  |  GS R%d", (telTicks / 20) / 60, (telTicks / 20) % 60, PlayerWallet.clientGunsmithRank())
                : String.format("Gunsmith Rank %d (Floor %d)  |  Exotics %d",
                PlayerWallet.clientGunsmithRank(),
                PlayerWallet.gunsmithCapacityFloor(PlayerWallet.clientGunsmithRank()),
                PlayerWallet.clientUnlockedExotics());
        g.drawString(font, row2, wx, wy + 11, telTicks > 0 ? 0xFF56E3FF : 0xFF9AA7B6, false);

        if (!holdingArsenal) return;

        // Above-right weapon telemetry bar: Rank, XP progress, Cleanliness / JAMMED
        ArsenalRarity rarity = WeaponTierClassifier.rarityOfWeapon(held);
        int rank = ProgressionComponents.getWeaponRank(held);
        int maxRank = rarity.maxWeaponRank;
        long curXp = ProgressionComponents.getWeaponXp(held);
        long prevFloor = GearProgressionEngine.weaponXpForRank(rank);
        long nextCeil = rank < maxRank ? GearProgressionEngine.weaponXpForRank(rank + 1) : prevFloor + 1;
        float frac = rank >= maxRank ? 1.0f : Math.clamp((float) (curXp - prevFloor) / Math.max(1L, nextCeil - prevFloor), 0.0f, 1.0f);

        float clean = ProgressionComponents.getDurabilityState(held);
        boolean jammed = ProgressionComponents.isJammed(held);
        int pols = ProgressionComponents.getPolarizationCount(held);

        int bx = sw - 186;
        int by = wy + 26;
        g.fill(bx - 4, by - 2, sw - 6, by + 22, 0x980C1016);

        String stars = pols > 0 ? " ★x" + pols : "";
        String rankLabel = rarity.label.toUpperCase() + " R" + rank + "/" + maxRank + stars;
        int cleanPct = Math.round(clean * 100f);
        String boreLabel = jammed ? " [JAM! 2x R]" : (" Bore " + cleanPct + "%");
        int boreRgb = jammed ? 0xFFFF3B30 : (clean >= 0.75f ? 0xFF5CE07A : (clean >= 0.25f ? 0xFFFFCC33 : 0xFFFF5544));

        g.drawString(font, rankLabel, bx, by + 1, 0xFFF2F4F7, false);
        int boreX = sw - 8 - font.width(boreLabel);
        g.drawString(font, boreLabel, boreX, by + 1, boreRgb, false);

        // XP Progress Bar
        int barW = (sw - 10) - bx;
        g.fill(bx, by + 13, bx + barW, by + 17, 0x44FFFFFF);
        g.fill(bx, by + 13, bx + Math.round(barW * frac), by + 17, rank >= maxRank ? 0xFFFFC845 : 0xFF4FB8FF);
    }
}
