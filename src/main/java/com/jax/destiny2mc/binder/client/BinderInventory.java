package com.jax.destiny2mc.binder.client;

import com.jax.destiny2mc.binder.AbilityTierSystem;
import com.jax.destiny2mc.binder.BinderAbility;
import com.jax.destiny2mc.binder.BinderCatalog;
import com.jax.destiny2mc.binder.BinderClientState;
import com.jax.destiny2mc.binder.BinderContent;
import com.jax.destiny2mc.client.HudConfig;
import com.jax.destiny2mc.client.ui.WeaponExamineScreen;
import com.jax.destiny2mc.progression.GearProgressionEngine;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;

/**
 * Inventory integration:
 * 1. D1-styled [EXAMINE] button on InventoryScreen & CreativeModeInventoryScreen (+ [I] on any hovered weapon slot).
 * 2. Slide-out Ability Drawer with On-The-Fly [A][B][C][D] Loadout Set quick-swap pills, Tier/Rank badges, & Paracausal XP.
 */
@EventBusSubscriber(modid = "destiny2mc", value = Dist.CLIENT)
public final class BinderInventory {
    private static final int PAPER_HEIGHT = 166;
    private static final int PAPER_WIDTH = 153;
    private static final int MIN_WIDTH = 54;
    private static final int TAB_WIDTH = 12;
    private static final int TAB_HEIGHT = 22;
    private static final int INK = 0xff404040;
    private static final int MUTED = 0xff515151;
    private static final ResourceLocation SLOT = ResourceLocation.withDefaultNamespace("container/slot");
    private static final ResourceLocation XP_BASE = ResourceLocation.withDefaultNamespace("hud/experience_bar_background");
    private static final ResourceLocation XP_FILL = ResourceLocation.withDefaultNamespace("hud/experience_bar_progress");

    @SubscribeEvent
    public static void initialize(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof InventoryScreen || event.getScreen() instanceof CreativeModeInventoryScreen)) return;
        HudConfig.ensureLoaded();
        AbstractContainerScreen<?> container = (AbstractContainerScreen<?>) event.getScreen();
        event.addListener(new DrawerToggle(container));
        event.addListener(new ExamineWeaponButton(container));
        if (HudConfig.inventoryDrawerOpen) BinderClientState.refresh();
    }

    private static DrawerToggle drawer(Screen screen) {
        if (!(screen instanceof InventoryScreen || screen instanceof CreativeModeInventoryScreen)) return null;
        for (var child : screen.children()) if (child instanceof DrawerToggle drawer) return drawer;
        return null;
    }

    private static ExamineWeaponButton examineBtn(Screen screen) {
        if (!(screen instanceof InventoryScreen || screen instanceof CreativeModeInventoryScreen)) return null;
        for (var child : screen.children()) if (child instanceof ExamineWeaponButton btn) return btn;
        return null;
    }

    @SubscribeEvent
    public static void beforeRender(ScreenEvent.Render.Pre event) {
        var drawer = drawer(event.getScreen());
        if (drawer != null) drawer.layout();
        var ex = examineBtn(event.getScreen());
        if (ex != null) ex.layout();
    }

    @SubscribeEvent
    public static void afterRender(ScreenEvent.Render.Post event) {
        var ex = examineBtn(event.getScreen());
        if (ex != null) ex.renderOverlay(event.getGuiGraphics(), event.getMouseX(), event.getMouseY());
        var drawer = drawer(event.getScreen());
        if (drawer == null) return;
        if (drawer.bookOnly()) drawer.render(event.getGuiGraphics(), event.getMouseX(), event.getMouseY(), event.getPartialTick());
        drawer.tooltip(event.getGuiGraphics(), event.getMouseX(), event.getMouseY());
    }

    @SubscribeEvent
    public static void keyPressedInInventory(ScreenEvent.KeyPressed.Pre event) {
        if (!(event.getScreen() instanceof InventoryScreen || event.getScreen() instanceof CreativeModeInventoryScreen)) return;
        if (event.getScreen() instanceof CreativeModeInventoryScreen creative && creative.isPauseScreen()) return;
        if (event.getKeyCode() != BinderKeys.examineKeyCode()) return;
        AbstractContainerScreen<?> container = (AbstractContainerScreen<?>) event.getScreen();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        Slot hovered = container.getSlotUnderMouse();
        if (hovered != null && hovered.container == mc.player.getInventory()
                && GearProgressionEngine.isProgressableWeapon(hovered.getItem())) {
            WeaponExamineScreen.openForPlayer(container, hovered.getSlotIndex());
            event.setCanceled(true);
            return;
        }
        int fallback = WeaponExamineScreen.resolveValidWeaponSlot(mc.player, mc.player.getInventory().selected);
        if (fallback >= 0) {
            WeaponExamineScreen.openForPlayer(container, fallback);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void press(ScreenEvent.MouseButtonPressed.Pre event) {
        var ex = examineBtn(event.getScreen());
        if (ex != null) {
            ex.layout();
            if (event.getButton() == 0 && ex.isMouseOver(event.getMouseX(), event.getMouseY())) {
                ex.onPress();
                event.setCanceled(true);
                return;
            }
        }
        var drawer = drawer(event.getScreen());
        if (drawer == null) return;
        drawer.layout();
        double x = event.getMouseX(), y = event.getMouseY();
        if (!drawer.isMouseOver(x, y) && !drawer.onPaper(x, y)) return;
        if (event.getButton() == 0) {
            if (drawer.isMouseOver(x, y)) {
                drawer.mouseClicked(x, y, 0);
                event.getScreen().setFocused(drawer);
            } else if (drawer.onPaper(x, y)) {
                drawer.clickPaper(x, y);
            }
        }
        drawer.pressButton = event.getButton();
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void release(ScreenEvent.MouseButtonReleased.Pre event) {
        var drawer = drawer(event.getScreen());
        if (drawer != null && drawer.pressButton == event.getButton()) {
            drawer.pressButton = -1;
            event.setCanceled(true);
        }
    }

    /** D1-styled [EXAMINE] button anchored cleanly on InventoryScreen & CreativeModeInventoryScreen. */
    public static final class ExamineWeaponButton extends Button {
        private static final int BTN_W = 64, BTN_H = 15;
        private final AbstractContainerScreen<?> inventory;

        ExamineWeaponButton(AbstractContainerScreen<?> inventory) {
            super(0, 0, BTN_W, BTN_H, Component.literal("EXAMINE"), b -> ((ExamineWeaponButton) b).openExamine(), DEFAULT_NARRATION);
            this.inventory = inventory;
            layout();
        }

        void layout() {
            int gx = inventory.getGuiLeft();
            int gy = inventory.getGuiTop();
            int gw = inventory.getXSize();
            boolean creative = inventory instanceof CreativeModeInventoryScreen;
            int tx = Math.clamp(gx + gw - BTN_W - (creative ? 22 : 2), 2, Math.max(2, inventory.width - BTN_W - 2));
            int ty = gy >= BTN_H + 3 ? (gy - BTN_H - 2) : (gy + 4);
            if (creative && gy >= BTN_H + 30) {
                ty = gy - BTN_H - 29; // Clear Creative top tabs cleanly
            }
            setPosition(tx, Math.max(2, ty));
        }

        private void openExamine() {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) return;
            WeaponExamineScreen.openForPlayer(inventory, mc.player.getInventory().selected);
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mx, int my, float tick) {}

        void renderOverlay(GuiGraphics g, int mx, int my) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) return;
            boolean hasWeapon = WeaponExamineScreen.resolveValidWeaponSlot(mc.player, mc.player.getInventory().selected) >= 0;
            boolean over = isMouseOver(mx, my);
            int x = getX(), y = getY();

            g.pose().pushPose();
            g.pose().translate(0, 0, 260);
            int bg = hasWeapon ? (over ? 0xF04684B8 : 0xDC1B2936) : 0xB814181E;
            int border = hasWeapon ? (over ? 0xFFFFFFFF : 0xFF68A6DA) : 0x6688929C;
            g.fill(x, y, x + BTN_W, y + BTN_H, bg);
            g.fill(x, y, x + 2, y + BTN_H, hasWeapon ? 0xFF4684B8 : 0xFF555E68);
            g.fill(x, y, x + BTN_W, y + 1, border);
            g.fill(x, y + BTN_H - 1, x + BTN_W, y + BTN_H, border);
            g.fill(x + BTN_W - 1, y, x + BTN_W, y + BTN_H, border);

            Font f = mc.font;
            String lbl = "EXAMINE [I]";
            g.pose().pushPose();
            g.pose().translate(x + (BTN_W - f.width(lbl) * 0.8f) / 2f + 1f, y + 4.2f, 0);
            g.pose().scale(0.8f, 0.8f, 1f);
            g.drawString(f, lbl, 0, 0, hasWeapon ? 0xFFF5F5F5 : 0xFF8C96A0, false);
            g.pose().popPose();
            g.pose().popPose();

            if (over && inventory.getMenu().getCarried().isEmpty()) {
                List<Component> tip = List.of(
                        Component.literal("Weapon Examination [D1 UI]").withStyle(ChatFormatting.AQUA),
                        Component.literal(hasWeapon
                                ? "Inspect Weapon Rank 0-30, 3D model, & swap UP/DOWN randomized perks."
                                : "Carry an Arsenal weapon (or hover any weapon & press [I]) to inspect.")
                                .withStyle(ChatFormatting.GRAY)
                );
                g.renderComponentTooltip(f, tip, mx, my);
            }
        }
    }

    public static final class DrawerToggle extends Button {
        private final AbstractContainerScreen<?> inventory;
        private final ItemStack mote = new ItemStack(BuiltInRegistries.ITEM.get(BinderContent.MOTE));
        private int anchor, paperWidth, paperLeft, paperTop, shown, pressButton = -1;
        private boolean tucked;
        private float progress;
        private long lastFrame = Util.getMillis();

        DrawerToggle(AbstractContainerScreen<?> inventory) {
            super(0, 0, TAB_WIDTH, TAB_HEIGHT, Component.literal("Show abilities"), b -> ((DrawerToggle) b).toggle(), DEFAULT_NARRATION);
            this.inventory = inventory;
            layout();
        }

        private boolean bookOpen() {
            return inventory instanceof InventoryScreen survival && survival.getRecipeBookComponent().isVisible();
        }

        private boolean bookOnly() { return inventory.width < 379 && bookOpen(); }

        private void layout() {
            boolean book = bookOpen();
            int bookLeft = (inventory.width - 147) / 2 - (inventory.width < 379 ? 0 : 86) - 33;
            anchor = Math.min(inventory.getGuiLeft(), book ? bookLeft : inventory.getGuiLeft());
            paperWidth = Math.min(PAPER_WIDTH, Math.max(0, anchor - TAB_WIDTH - 1));
            tucked = book && paperWidth < MIN_WIDTH;
            paperTop = Math.clamp(inventory.getGuiTop(), 0, Math.max(0, inventory.height - PAPER_HEIGHT));
            boolean expanded = HudConfig.inventoryDrawerOpen && !tucked;
            long now = Util.getMillis();
            float delta = Math.max(0, now - lastFrame) / 210f;
            lastFrame = now;
            progress = Math.clamp(progress + (expanded ? delta : -delta), 0f, 1f);
            float eased = progress * progress * (3 - 2 * progress);
            shown = tucked ? 0 : Math.round(paperWidth * eased);
            paperLeft = anchor - shown;
            int notchEdge = paperLeft;
            int notchY = paperTop + 30;
            if (tucked && notchEdge < TAB_WIDTH) {
                notchEdge = (inventory.width - 147) / 2 - (bookOnly() ? 0 : 86);
                notchY = paperTop + PAPER_HEIGHT - TAB_HEIGHT - 4;
            }
            setPosition(Math.clamp(notchEdge - TAB_WIDTH, 0, Math.max(0, inventory.width - TAB_WIDTH)),
                    Math.clamp(notchY, 0, Math.max(0, inventory.height - TAB_HEIGHT)));
            String label = expanded ? "Hide abilities" : "Show abilities";
            if (!getMessage().getString().equals(label)) setMessage(Component.literal(label));
        }

        private void toggle() {
            layout();
            if (tucked) {
                if (inventory instanceof InventoryScreen survival) {
                    int x = survival.getGuiLeft() + 104, y = survival.height / 2 - 22;
                    for (var child : survival.children()) if (child instanceof ImageButton recipe && recipe.getX() == x && recipe.getY() == y) {
                        recipe.onPress();
                        break;
                    }
                }
                HudConfig.inventoryDrawerOpen = true;
            } else HudConfig.inventoryDrawerOpen = !HudConfig.inventoryDrawerOpen;
            HudConfig.save();
            if (HudConfig.inventoryDrawerOpen) BinderClientState.refresh();
            layout();
        }

        private boolean onPaper(double x, double y) {
            return shown > 0 && x >= paperLeft && x < anchor && y >= paperTop && y < paperTop + PAPER_HEIGHT;
        }

        /** Handles 1-click On-The-Fly Loadout Set [A][B][C][D] pills inside the inventory drawer! */
        private void clickPaper(double mx, double my) {
            if (compact()) return;
            int x = (int) (mx - paperLeft);
            int y = (int) (my - paperTop);
            if (y >= 5 && y < 17) {
                int startX = 52;
                for (int p = 0; p < AbilityTierSystem.PRESET_COUNT; p++) {
                    int px = startX + p * 14;
                    if (x >= px && x < px + 12) {
                        BinderClientState.loadPreset(p);
                        return;
                    }
                }
            }
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mx, int my, float tick) {
            if (shown > 0) {
                g.enableScissor(paperLeft, paperTop, anchor, paperTop + PAPER_HEIGHT);
                g.pose().pushPose();
                g.pose().translate(paperLeft, paperTop, 0);
                drawPaper(g);
                g.pose().popPose();
                g.disableScissor();
            }
            drawNotch(g, isMouseOver(mx, my) || (isFocused() && Minecraft.getInstance().getLastInputType().isKeyboard()));
        }

        private void drawNotch(GuiGraphics g, boolean highlighted) {
            int x = getX(), y = getY();
            var sheet = AbstractContainerScreen.INVENTORY_LOCATION;
            g.blit(sheet, x, y, 0, 0, TAB_WIDTH, 4);
            g.blit(sheet, x, y + 4, 0, 52, 4, TAB_HEIGHT - 8);
            g.blit(sheet, x + 4, y + 4, 100, 54, TAB_WIDTH - 4, TAB_HEIGHT - 8);
            g.blit(sheet, x, y + TAB_HEIGHT - 4, 0, PAPER_HEIGHT - 4, TAB_WIDTH, 4);

            if (highlighted) {
                g.fill(x + 2, y + 2, x + TAB_WIDTH, y + TAB_HEIGHT - 2, 0x44ffffff);
                g.fill(x + 2, y + 5, x + 3, y + TAB_HEIGHT - 5, 0xff80652f);
            }
            boolean open = HudConfig.inventoryDrawerOpen && !tucked;
            int ink = highlighted ? 0xff735327 : 0xff444a49;
            int cy = y + TAB_HEIGHT / 2;
            for (int i = -3; i <= 3; i++) {
                int px = x + (open ? 9 - Math.abs(i) : 5 + Math.abs(i));
                g.fill(px, cy + i, px + 2, cy + i + 1, ink);
            }
        }

        private boolean compact() { return paperWidth < 114; }
        private Font font() { return Minecraft.getInstance().font; }

        private static int rowY(int i) { return 19 + 16 * i + (i >= 4 ? 4 : 0); }
        private int compactX(int i) { return 7 + (i % 2) * ((paperWidth - 13) / 2); }
        private static int compactY(int i) { return 29 + (i / 2) * 25 + (i >= 4 ? 12 : 0); }
        private static String key(int i) { return i < 4 ? BinderKeys.keyName(i) : "P" + (i - 3); }
        private static BinderAbility ability(int i) {
            var state = BinderClientState.snapshot();
            return BinderCatalog.get(i < 4 ? state.active().get(i) : state.passive().get(i - 4));
        }

        private void text(GuiGraphics g, String value, int x, int y, int color) {
            g.drawString(font(), value, x, y, color, false);
        }

        private void fit(GuiGraphics g, String value, int x, int y, int width, int color) {
            float scale = Math.min(1f, width / (float) Math.max(1, font().width(value)));
            g.pose().pushPose();
            g.pose().translate(x, y + (1 - scale) * 4, 0);
            g.pose().scale(scale, scale, 1);
            text(g, value, 0, 0, color);
            g.pose().popPose();
        }

        private void drawPaper(GuiGraphics g) {
            int w = paperWidth, h = PAPER_HEIGHT;
            var sheet = AbstractContainerScreen.INVENTORY_LOCATION;
            g.blit(sheet, 0, 0, 0, 0, 4, h);
            g.blit(sheet, w - 4, 0, 172, 0, 4, h);
            g.blit(sheet, 4, 0, 4, 0, w - 8, 4);
            g.blit(sheet, 4, h - 4, 4, 162, w - 8, 4);
            for (int y = 4; y < h - 4; y += 24) {
                for (int x = 4; x < w - 4; x += 72) {
                    g.blit(sheet, x, y, 96, 54, Math.min(72, w - 4 - x), Math.min(24, h - 4 - y));
                }
            }
            text(g, "Abilities", 7, 7, INK);
            var snapshot = BinderClientState.snapshot();
            if (!compact()) {
                // Quick-swap Loadout Set [A][B][C][D] pills!
                int startX = 52;
                for (int p = 0; p < AbilityTierSystem.PRESET_COUNT; p++) {
                    int px = startX + p * 14;
                    boolean sel = snapshot.activePreset() == p;
                    g.fill(px, 5, px + 12, 16, sel ? 0xff4684b8 : 0xffb8b8b8);
                    g.fill(px, 5, px + 12, 6, sel ? 0xff224666 : 0xff888888);
                    String ch = Character.toString((char) ('A' + p));
                    text(g, ch, px + 3, 7, sel ? 0xffffffff : INK);
                }
                String balance = Integer.toString(snapshot.motes());
                int x = w - 7 - font().width(balance);
                g.pose().pushPose();
                g.pose().translate(x - 12, 5, 0);
                g.pose().scale(.68f, .68f, 1);
                g.renderItem(mote, 0, 0);
                g.pose().popPose();
                text(g, balance, x, 7, MUTED);
            } else {
                text(g, "Active", 7, 19, INK);
                text(g, "Passive", 7, 80, INK);
            }

            for (int i = 0; i < 6; i++) {
                boolean small = compact();
                int x = small ? compactX(i) : 7, y = small ? compactY(i) : rowY(i);
                var ability = ability(i);
                int size = small ? 18 : 16;
                g.blitSprite(SLOT, x, y, size, size);
                int tint = ability == null ? 0xff515151 : BinderGraphics.color(ability.element());
                if (ability != null) AbilityGlyph.draw(g, ability.id(), x + 2, y + 1, size - 3, 0xff474747);
                AbilityGlyph.draw(g, ability == null ? "" : ability.id(), x + 1, y + 1, size - 3, tint);
                if (small) {
                    fit(g, key(i), x, y + 18, Math.max(18, (w - 14) / 2), MUTED);
                } else {
                    String k = key(i);
                    int keySpace = Math.min(24, font().width(k));
                    fit(g, k, w - 7 - keySpace, y + 4, keySpace, MUTED);
                    String nm = ability == null ? "Empty"
                            : (ability.name() + " [" + AbilityTierSystem.rankRoman(snapshot.rankOf(ability.id())) + "]");
                    fit(g, nm, 27, y + 4, w - 37 - keySpace, ability == null ? MUTED : INK);
                }
            }
            if (!compact()) {
                g.fill(7, 84, w - 7, 85, 0xff999999);
                g.fill(7, 85, w - 7, 86, 0xffe6e6e6);
            }
            int line = 120;
            g.fill(7, line, w - 7, line + 1, 0xff979797);
            g.fill(7, line + 1, w - 7, line + 2, 0xffeeeeee);
            var stats = BinderProgressView.read();
            if (stats != null) {
                String level = "Paracausal Lvl " + stats.level();
                text(g, level, 7, 125, INK);
                String xp = stats.needed() == 0 ? "MAX" : stats.xp() + "/" + stats.needed();
                if (!compact()) text(g, xp, w - 7 - font().width(xp), 125, MUTED);
                int bar = w - 14, fill = stats.needed() <= 0 ? bar : (int) Math.clamp((long) bar * stats.xp() / stats.needed(), 0, bar);
                g.blitSprite(XP_BASE, 7, 136, bar, 5);
                if (fill > 0) g.blitSprite(XP_FILL, bar, 5, 0, 0, 7, 136, fill, 5);
                if (!compact()) {
                    text(g, "+" + number(stats.healthBonus() / 2) + " hearts   +" + number(stats.armorBonus()) + " armor", 7, 145, MUTED);
                    text(g, "[G] Swap Loadout (" + AbilityTierSystem.presetName(snapshot.activePreset()) + ")", 7, 155, MUTED);
                } else fit(g, xp + " XP", 7, 147, w - 14, MUTED);
            } else {
                fit(g, snapshot.motes() + " motes", 7, 128, w - 14, INK);
                fit(g, snapshot.levels() + " XP levels", 7, 144, w - 14, MUTED);
            }
        }

        private static String number(float v) {
            return v == (int) v ? Integer.toString((int) v) : String.format(Locale.ROOT, "%.1f", v);
        }

        private void tooltip(GuiGraphics g, int mx, int my) {
            if (!inventory.getMenu().getCarried().isEmpty()) return;
            if (isMouseOver(mx, my)) {
                GearHoverCard.drawDrawerHint(g, HudConfig.inventoryDrawerOpen && !tucked, mx, my);
                return;
            }
            if (!onPaper(mx, my)) return;
            int x = mx - paperLeft, y = my - paperTop;
            List<Component> lines = new ArrayList<>();
            if (!compact() && y >= 5 && y < 17 && x >= 52 && x < 108) {
                int p = (x - 52) / 14;
                lines.add(Component.literal("Click to swap to " + AbilityTierSystem.presetName(p)).withStyle(ChatFormatting.AQUA));
                lines.add(Component.literal("Swaps 4 Active + 2 Passive abilities on the fly ([G] in combat).").withStyle(ChatFormatting.GRAY));
                g.renderComponentTooltip(font(), lines, mx, my);
                return;
            }
            for (int i = 0; i < 6; i++) {
                int lx = compact() ? compactX(i) : 7, ly = compact() ? compactY(i) : rowY(i);
                int width = compact() ? Math.max(17, (paperWidth - 13) / 2) : paperWidth - 14;
                if (x < lx || x >= lx + width || y < ly || y >= ly + (compact() ? 25 : 16)) continue;
                var a = ability(i);
                if (a != null) {
                    GearHoverCard.drawAbility(g, a, mx, my);
                    return;
                }
                lines.add(Component.literal("Empty slot"));
                lines.add(Component.literal(i < 4 ? "Active " + (i + 1) + "  ·  " + key(i) : "Passive " + (i - 3)).withStyle(ChatFormatting.GRAY));
                break;
            }
            var s = BinderClientState.snapshot();
            if (lines.isEmpty() && y >= 122) {
                var stats = BinderProgressView.read();
                if (stats != null) {
                    lines.add(Component.literal("Paracausal Level " + stats.level() + " (Unlocks Ability Tiers I–V)"));
                    lines.add(Component.literal(stats.xp() + " / " + stats.needed() + " Paracausal XP").withStyle(ChatFormatting.GRAY));
                    lines.add(Component.literal("Tiers: T1=Lvl 1, T2=Lvl 8, T3=Lvl 16, T4=Lvl 26, T5=Lvl 36").withStyle(ChatFormatting.AQUA));
                }
            }
            if ((lines.isEmpty() && y < 16) || y >= 122) {
                lines.add(Component.literal(s.motes() + " Motes of Light").withStyle(ChatFormatting.YELLOW));
                lines.add(Component.literal(s.levels() + " Minecraft XP levels").withStyle(ChatFormatting.GREEN));
            }
            if (!lines.isEmpty()) g.renderComponentTooltip(font(), lines, mx, my);
        }

        @Override
        public void updateWidgetNarration(NarrationElementOutput out) {
            super.updateWidgetNarration(out);
            if (HudConfig.inventoryDrawerOpen && !tucked) {
                List<String> slots = new ArrayList<>();
                for (int i = 0; i < 6; i++) {
                    var a = ability(i);
                    slots.add((i < 4 ? "Active " + (i + 1) + ", " + key(i) : "Passive " + (i - 3)) + ", " + (a == null ? "Empty" : a.name()));
                }
                out.add(NarratedElementType.HINT, Component.literal(String.join(". ", slots)));
            }
        }
    }
}
