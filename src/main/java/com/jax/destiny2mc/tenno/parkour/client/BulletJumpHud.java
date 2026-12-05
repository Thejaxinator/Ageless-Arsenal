package com.jax.destiny2mc.tenno.parkour.client;

import com.jax.destiny2mc.tenno.parkour.BulletJumpStamina;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

@EventBusSubscriber(modid = "destiny2mc", value = Dist.CLIENT)
public final class BulletJumpHud {
    private static final int WIDTH = 16;
    private static final int HEIGHT = 2;
    private static final int FRAME = 0xA0000000;
    private static final int FILL = 0xFF7FD9FF;
    private static final int LOW = 0xFFFF9F40;
    private static final int DIVIDER = 0xC0000000;
    private static final int FULL = 0xFFFFFF;

    private BulletJumpHud() {
    }

    @SubscribeEvent
    public static void register(RegisterGuiLayersEvent event) {
        event.registerAbove(
                VanillaGuiLayers.CROSSHAIR,
                ResourceLocation.fromNamespaceAndPath("destiny2mc", "bullet_jump_stamina"),
                BulletJumpHud::render
        );
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.options.hideGui) {
            return;
        }
        float partialTick = delta.getGameTimeDeltaPartialTick(false);
        int x = g.guiWidth() / 2 - WIDTH / 2;
        int y = g.guiHeight() / 2 + 15;
        float stamina = ClientParkour.bulletJumpStamina(player, partialTick);
        if (stamina >= 0.0f && stamina < 1.0f) {
            g.fill(x - 1, y - 1, x + WIDTH + 1, y + HEIGHT + 1, FRAME);
            int color = BulletJumpStamina.canSpend(stamina) ? FILL : LOW;
            g.fill(x, y, x + Math.round(stamina * (float) WIDTH), y + HEIGHT, color);
            dividers(g, x, y);
            return;
        }
        float flash = ClientParkour.bulletJumpFullFlash(player, partialTick);
        if (flash > 0.0f) {
            g.fill(x - 1, y - 1, x + WIDTH + 1, y + HEIGHT + 1,
                    FastColor.ARGB32.color(Math.round(flash * 0.6f * 255.0f), 0));
            g.fill(x, y, x + WIDTH, y + HEIGHT,
                    FastColor.ARGB32.color(Math.round(flash * 255.0f), FULL));
        }
    }

    private static void dividers(GuiGraphics g, int x, int y) {
        float cost = BulletJumpStamina.cost();
        if (cost <= 0.0f) {
            return;
        }
        for (float mark = cost; mark < 0.999f; mark += cost) {
            int at = x + Math.round(mark * (float) WIDTH);
            g.fill(at, y, at + 1, y + HEIGHT, DIVIDER);
        }
    }
}
