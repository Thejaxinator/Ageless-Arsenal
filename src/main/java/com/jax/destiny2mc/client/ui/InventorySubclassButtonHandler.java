package com.jax.destiny2mc.client.ui;

import com.jax.destiny2mc.attachment.PlayerSubclassData;
import com.jax.destiny2mc.progression.GearProgressionEngine;
import com.jax.destiny2mc.subclass.SubclassClientState;
import com.jax.destiny2mc.subclass.SubclassDefinition;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;
import org.lwjgl.glfw.GLFW;

/**
 * Injects the Subclass 3.0 45-degree Diamond button and Weapon Examine D1 Reticle button
 * into vanilla InventoryScreen & CreativeModeInventoryScreen, plus [I] hover weapon examine.
 */
@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(modid = "destiny2mc", value = Dist.CLIENT)
public final class InventorySubclassButtonHandler {
    private static final int SUPER_GOLD = 0xFFF5DC56;

    private InventorySubclassButtonHandler() {}

    @SubscribeEvent
    public static void onScreenInit(ScreenEvent.Init.Post event) {
        Screen screen = event.getScreen();
        if (screen instanceof InventoryScreen inv) {
            event.addListener(new SubclassDiamondButton(inv, false));
            event.addListener(new WeaponInspectReticleButton(inv));
        } else if (screen instanceof CreativeModeInventoryScreen creative) {
            event.addListener(new SubclassDiamondButton(creative, true));
        }
    }

    @SubscribeEvent
    public static void onKeyPressed(ScreenEvent.KeyPressed.Pre event) {
        if (event.getKeyCode() != GLFW.GLFW_KEY_I) return;
        if (!(event.getScreen() instanceof AbstractContainerScreen<?> container)) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        Slot hovered = container.getSlotUnderMouse();
        if (hovered != null && hovered.hasItem() && hovered.container == mc.player.getInventory()) {
            ItemStack st = hovered.getItem();
            if (GearProgressionEngine.isProgressableWeapon(st)) {
                int invIndex = hovered.getContainerSlot();
                mc.setScreen(new WeaponExamineScreen(container, invIndex));
                event.setCanceled(true);
            }
        }
    }

    private static final class SubclassDiamondButton extends AbstractButton {
        private final AbstractContainerScreen<?> parent;
        private final boolean creativeMode;

        SubclassDiamondButton(AbstractContainerScreen<?> parent, boolean creativeMode) {
            super(computeX(parent, creativeMode), computeY(parent, creativeMode), 18, 18,
                    Component.literal("Configure Subclass"));
            this.parent = parent;
            this.creativeMode = creativeMode;
        }

        private static int computeX(AbstractContainerScreen<?> parent, boolean creative) {
            return parent.getGuiLeft() + (creative ? 108 : 77);
        }

        private static int computeY(AbstractContainerScreen<?> parent, boolean creative) {
            return parent.getGuiTop() + (creative ? 6 : 8);
        }

        private boolean shouldDisplay() {
            return !creativeMode
                    || (parent instanceof CreativeModeInventoryScreen cr && cr.isInventoryOpen());
        }

        @Override
        public void onPress() {
            if (!shouldDisplay()) return;
            Minecraft.getInstance().setScreen(new SubclassSelectorScreen(parent));
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            this.visible = shouldDisplay();
            this.active = this.visible;
            if (!this.visible) return;

            // Keep anchored if recipe book toggles guiLeft dynamically
            setX(computeX(parent, creativeMode));
            setY(computeY(parent, creativeMode));

            PlayerSubclassData data = SubclassClientState.get();
            SubclassDefinition def = data.activeDefinition();
            boolean superReady = data.superEnergy() >= 1000;
            boolean pulse = superReady && ((System.currentTimeMillis() / 260L) % 2L == 0L);

            int cx = getX() + 9;
            int cy = getY() + 9;
            int accent = def.accentArgb();
            int fill = superReady
                    ? (pulse ? 0xFFFFE770 : 0xFFD9AB2B)
                    : (isHoveredOrFocused() ? ((0xEE << 24) | (accent & 0x00FFFFFF)) : ((0xBB << 24) | (accent & 0x00FFFFFF)));
            int border = superReady ? SUPER_GOLD : (isHoveredOrFocused() ? 0xFFFFFFFF : 0xCCFFFFFF);

            DestinyUiTextures.drawFilledDiamond(g, cx, cy, 8, 0xDD0F171F, border);
            DestinyUiTextures.drawFilledDiamond(g, cx, cy, 6, fill, 0);
            DestinyUiTextures.drawTinted(g, DestinyUiTextures.subclassEmblem(def.elementKey()),
                    cx - 5, cy - 5, 10, 10, superReady ? 0xFF1A1405 : 0xFFFFFFFF);

            if (isHovered()) {
                String status = superReady ? "Super Charged (100%)" : ("Super " + (data.superEnergy() / 10) + "%");
                g.renderComponentTooltip(Minecraft.getInstance().font, List.of(
                        Component.literal(def.displayName() + " Subclass"),
                        Component.literal(status + " • Click to Configure")
                ), mouseX, mouseY);
            }
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }

    private static final class WeaponInspectReticleButton extends AbstractButton {
        private final InventoryScreen parent;

        WeaponInspectReticleButton(InventoryScreen parent) {
            super(parent.getGuiLeft() + 78, parent.getGuiTop() + 30, 16, 16,
                    Component.literal("Examine Weapon"));
            this.parent = parent;
        }

        @Override
        public void onPress() {
            WeaponExamineScreen.openForPlayer(parent, -1);
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            setX(parent.getGuiLeft() + 78);
            setY(parent.getGuiTop() + 30);

            int x = getX();
            int y = getY();
            boolean over = isHoveredOrFocused();
            int bg = over ? 0xDD1E3246 : 0xBB101820;
            int rim = over ? 0xFFFFFFFF : 0x9984C2F5;

            g.fill(x, y, x + 16, y + 16, bg);
            DestinyUiTextures.drawSharpOutline(g, x, y, 16, 16, rim);

            // Crisp D1 Examination Crosshair Reticle
            int cx = x + 8;
            int cy = y + 8;
            int ink = over ? 0xFFF5DC56 : 0xFFDCE8F2;
            DestinyUiTextures.drawCircleRing(g, cx, cy, 4, ink, 20);
            g.fill(cx - 6, cy, cx - 3, cy + 1, ink);
            g.fill(cx + 4, cy, cx + 7, cy + 1, ink);
            g.fill(cx, cy - 6, cx + 1, cy - 3, ink);
            g.fill(cx, cy + 4, cx + 1, cy + 7, ink);
            g.fill(cx, cy, cx + 1, cy + 1, ink);

            if (isHovered()) {
                g.renderComponentTooltip(Minecraft.getInstance().font, List.of(
                        Component.literal("Weapon Examination"),
                        Component.literal("Inspect carried firearm perks & stats (or hover + [I])")
                ), mouseX, mouseY);
            }
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }
}
