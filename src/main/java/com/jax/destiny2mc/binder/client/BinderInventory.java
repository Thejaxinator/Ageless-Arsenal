package com.jax.destiny2mc.binder.client;

import com.jax.destiny2mc.binder.AbilityTierSystem;
import com.jax.destiny2mc.binder.BinderAbility;
import com.jax.destiny2mc.binder.BinderCatalog;
import com.jax.destiny2mc.binder.BinderClientState;
import com.jax.destiny2mc.binder.BinderContent;
import com.jax.destiny2mc.client.HudConfig;
import com.jax.destiny2mc.client.ui.WeaponExamineScreen;
import com.jax.destiny2mc.progression.GearProgressionEngine;
import com.jax.destiny2mc.progression.ProgressionComponents;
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
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;
import org.lwjgl.glfw.GLFW;

/**
 * Paracausal inventory side drawer styled with native Minecraft container & widget sprites,
 * housing active/passive abilities, preset tabs, Paracausal XP, and Weapon Inspection.
 */
@EventBusSubscriber(modid = "destiny2mc", value = Dist.CLIENT)
public final class BinderInventory {
    private static final int PAPER_HEIGHT = 166;
    private static final int PAPER_WIDTH = 153;
    private static final int MIN_WIDTH = 54;
    private static final int TAB_WIDTH = 12;
    private static final int TAB_HEIGHT = 22;
    private static final int INSPECT_Y = 143;
    private static final int INSPECT_H = 18;
    private static final int INK = 0xff404040;
    private static final int MUTED = 0xff484848;
    private static final ResourceLocation SLOT = ResourceLocation.withDefaultNamespace("container/slot");
    private static final ResourceLocation BUTTON = ResourceLocation.withDefaultNamespace("widget/button");
    private static final ResourceLocation BUTTON_HIGHLIGHTED = ResourceLocation.withDefaultNamespace("widget/button_highlighted");
    private static final ResourceLocation BUTTON_DISABLED = ResourceLocation.withDefaultNamespace("widget/button_disabled");
    private static final ResourceLocation XP_BASE = ResourceLocation.withDefaultNamespace("hud/experience_bar_background");
    private static final ResourceLocation XP_FILL = ResourceLocation.withDefaultNamespace("hud/experience_bar_progress");

    @SubscribeEvent
    public static void initialize(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof InventoryScreen || event.getScreen() instanceof CreativeModeInventoryScreen)) return;
        HudConfig.ensureLoaded();
        AbstractContainerScreen<?> container = (AbstractContainerScreen<?>) event.getScreen();
        event.addListener(new DrawerToggle(container));
        if (HudConfig.inventoryDrawerOpen) BinderClientState.refresh();
    }

    private static DrawerToggle drawer(Screen screen) {
        if (!(screen instanceof InventoryScreen || screen instanceof CreativeModeInventoryScreen)) return null;
        for (var child : screen.children()) if (child instanceof DrawerToggle drawer) return drawer;
        return null;
    }

    @SubscribeEvent
    public static void beforeRender(ScreenEvent.Render.Pre event) {
        var drawer = drawer(event.getScreen());
        if (drawer != null) drawer.layout();
    }

    @SubscribeEvent
    public static void afterRender(ScreenEvent.Render.Post event) {
        var drawer = drawer(event.getScreen());
        if (drawer == null) return;
        if (drawer.bookOnly()) drawer.render(event.getGuiGraphics(), event.getMouseX(), event.getMouseY(), event.getPartialTick());
        drawer.tooltip(event.getGuiGraphics(), event.getMouseX(), event.getMouseY());
    }

    @SubscribeEvent
    public static void press(ScreenEvent.MouseButtonPressed.Pre event) {
        var drawer = drawer(event.getScreen());
        if (drawer == null) return;
        drawer.layout();
        double x = event.getMouseX(), y = event.getMouseY();
        if (!drawer.isMouseOver(x, y) && !drawer.onPaper(x, y)) return;
        if (event.getButton() == 0) {
            if (drawer.isMouseOver(x, y)) {
                drawer.keyFocusItem = 0;
                drawer.mouseClicked(x, y, 0);
                event.getScreen().setFocused(drawer);
            } else if (drawer.onPaper(x, y)) {
                drawer.clickPaper(x, y);
                event.getScreen().setFocused(drawer);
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

    public static final class DrawerToggle extends Button {
        private final AbstractContainerScreen<?> inventory;
        private final ItemStack mote = new ItemStack(BuiltInRegistries.ITEM.get(BinderContent.MOTE));
        private int anchor, paperWidth, paperLeft, paperTop, shown, pressButton = -1;
        private int keyFocusItem = 0;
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
            if (!expanded) keyFocusItem = 0;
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

        private int inspectWeaponSlot() {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) return -1;
            return WeaponExamineScreen.resolveValidWeaponSlot(mc.player, mc.player.getInventory().selected);
        }

        private ItemStack inspectWeaponStack(int slot) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || slot < 0 || slot >= mc.player.getInventory().getContainerSize()) return ItemStack.EMPTY;
            return mc.player.getInventory().getItem(slot);
        }

        private void playClickSound() {
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        }

        private void clickPaper(double mx, double my) {
            int x = (int) (mx - paperLeft);
            int y = (int) (my - paperTop);
            if (!compact() && y >= 5 && y < 16) {
                int startX = 52;
                for (int p = 0; p < AbilityTierSystem.PRESET_COUNT; p++) {
                    int px = startX + p * 14;
                    if (x >= px && x < px + 12) {
                        keyFocusItem = p + 1;
                        playClickSound();
                        BinderClientState.loadPreset(p);
                        return;
                    }
                }
            }
            if (y >= INSPECT_Y && y < INSPECT_Y + INSPECT_H && x >= 7 && x < paperWidth - 7) {
                keyFocusItem = 5;
                int slot = inspectWeaponSlot();
                if (slot >= 0) {
                    playClickSound();
                    WeaponExamineScreen.openForPlayer(inventory, slot);
                }
            }
        }

        @Override
        public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
            boolean expanded = HudConfig.inventoryDrawerOpen && !tucked && shown > 0;
            if (expanded) {
                if (keyCode == GLFW.GLFW_KEY_DOWN || keyCode == GLFW.GLFW_KEY_RIGHT) {
                    keyFocusItem = compact()
                            ? (keyFocusItem == 0 ? 5 : 0)
                            : ((keyFocusItem + 1) % 6);
                    return true;
                }
                if (keyCode == GLFW.GLFW_KEY_UP || keyCode == GLFW.GLFW_KEY_LEFT) {
                    keyFocusItem = compact()
                            ? (keyFocusItem == 0 ? 5 : 0)
                            : Math.floorMod(keyFocusItem - 1, 6);
                    return true;
                }
                if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER || keyCode == GLFW.GLFW_KEY_SPACE) {
                    if (keyFocusItem >= 1 && keyFocusItem <= 4 && !compact()) {
                        playClickSound();
                        BinderClientState.loadPreset(keyFocusItem - 1);
                        return true;
                    }
                    if (keyFocusItem == 5) {
                        int slot = inspectWeaponSlot();
                        if (slot >= 0) {
                            playClickSound();
                            WeaponExamineScreen.openForPlayer(inventory, slot);
                        }
                        return true;
                    }
                }
            }
            return super.keyPressed(keyCode, scanCode, modifiers);
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mx, int my, float tick) {
            boolean kbFocus = isFocused() && Minecraft.getInstance().getLastInputType().isKeyboard();
            if (shown > 0) {
                int localMx = onPaper(mx, my) ? (mx - paperLeft) : -1000;
                int localMy = onPaper(mx, my) ? (my - paperTop) : -1000;
                g.enableScissor(paperLeft, paperTop, anchor, paperTop + PAPER_HEIGHT);
                g.pose().pushPose();
                g.pose().translate(paperLeft, paperTop, 0);
                drawPaper(g, localMx, localMy, kbFocus);
                g.pose().popPose();
                g.disableScissor();
            }
            drawNotch(g, isMouseOver(mx, my) || (kbFocus && keyFocusItem == 0));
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

        private static int rowY(int i) { return 17 + 16 * i + (i >= 4 ? 3 : 0); }
        private int compactX(int i) { return 7 + (i % 2) * ((paperWidth - 13) / 2); }
        private static int compactY(int i) { return 27 + (i / 2) * 23 + (i >= 4 ? 11 : 0); }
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

        private void drawPaper(GuiGraphics g, int localMx, int localMy, boolean kbFocus) {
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
            text(g, "Abilities", 7, 6, INK);
            var snapshot = BinderClientState.snapshot();
            if (!compact()) {
                int startX = 52;
                for (int p = 0; p < AbilityTierSystem.PRESET_COUNT; p++) {
                    int px = startX + p * 14;
                    boolean sel = snapshot.activePreset() == p;
                    boolean overPreset = (localMx >= px && localMx < px + 12 && localMy >= 5 && localMy < 16)
                            || (kbFocus && keyFocusItem == p + 1);
                    g.blitSprite(sel || overPreset ? BUTTON_HIGHLIGHTED : BUTTON, px, 5, 12, 11);
                    String ch = Character.toString((char) ('A' + p));
                    int pyText = (pressButton == 0 && overPreset) ? 8 : 7;
                    g.drawString(font(), ch, px + 3, pyText, sel ? 0xFFFFFFA0 : 0xFFFFFFFF, true);
                }
                String balance = Integer.toString(snapshot.motes());
                int x = w - 7 - font().width(balance);
                g.pose().pushPose();
                g.pose().translate(x - 12, 4, 0);
                g.pose().scale(.68f, .68f, 1);
                g.renderItem(mote, 0, 0);
                g.pose().popPose();
                text(g, balance, x, 6, MUTED);
            } else {
                text(g, "Active", 7, 17, INK);
                text(g, "Passive", 7, 75, INK);
            }

            for (int i = 0; i < 6; i++) {
                boolean small = compact();
                int x = small ? compactX(i) : 7, y = small ? compactY(i) : rowY(i);
                var ability = ability(i);
                int size = small ? 17 : 16;
                g.blitSprite(SLOT, x, y, size, size);
                int tint = ability == null ? 0xff484848 : BinderGraphics.color(ability.element());
                if (ability != null) AbilityGlyph.draw(g, ability.id(), x + 2, y + 1, size - 3, 0xff474747);
                AbilityGlyph.draw(g, ability == null ? "" : ability.id(), x + 1, y + 1, size - 3, tint);
                if (small) {
                    fit(g, key(i), x, y + 17, Math.max(18, (w - 14) / 2), MUTED);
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
                g.fill(7, 81, w - 7, 82, 0xff999999);
                g.fill(7, 82, w - 7, 83, 0xffe6e6e6);
            }
            int line = 117;
            g.fill(7, line, w - 7, line + 1, 0xff979797);
            g.fill(7, line + 1, w - 7, line + 2, 0xffeeeeee);
            var stats = BinderProgressView.read();
            if (stats != null) {
                String level = "Paracausal Lvl " + stats.level();
                text(g, level, 7, 120, INK);
                String xp = stats.needed() == 0 ? "MAX" : stats.xp() + "/" + stats.needed();
                if (!compact()) text(g, xp, w - 7 - font().width(xp), 120, MUTED);
                int bar = w - 14, fill = stats.needed() <= 0 ? bar : (int) Math.clamp((long) bar * stats.xp() / stats.needed(), 0, bar);
                g.blitSprite(XP_BASE, 7, 129, bar, 5);
                if (fill > 0) g.blitSprite(XP_FILL, bar, 5, 0, 0, 7, 129, fill, 5);
                if (!compact()) {
                    fit(g, "+" + number(stats.healthBonus() / 2) + " hearts   +" + number(stats.armorBonus()) + " armor", 7, 135, w - 14, MUTED);
                }
            } else {
                fit(g, snapshot.motes() + " motes  •  " + snapshot.levels() + " XP lvls", 7, 125, w - 14, INK);
            }

            drawWeaponInspectSection(g, w, localMx, localMy, kbFocus && keyFocusItem == 5);
        }

        private void drawWeaponInspectSection(GuiGraphics g, int w, int localMx, int localMy, boolean kbFocused) {
            int targetSlot = inspectWeaponSlot();
            ItemStack targetWeapon = inspectWeaponStack(targetSlot);
            boolean hasWeapon = !targetWeapon.isEmpty();
            boolean overRow = (localMx >= 7 && localMx < w - 7 && localMy >= INSPECT_Y && localMy < INSPECT_Y + INSPECT_H) || kbFocused;
            int pressOffset = (pressButton == 0 && overRow && hasWeapon) ? 1 : 0;

            if (!compact()) {
                g.blitSprite(SLOT, 7, INSPECT_Y, 18, INSPECT_H);
                if (hasWeapon) {
                    g.renderItem(targetWeapon, 8, INSPECT_Y + 1);
                    if (localMx >= 7 && localMx < 25 && localMy >= INSPECT_Y && localMy < INSPECT_Y + INSPECT_H) {
                        g.fill(8, INSPECT_Y + 1, 24, INSPECT_Y + 17, 0x55ffffff);
                    }
                } else {
                    int cx = 16, cy = INSPECT_Y + 9;
                    g.fill(cx - 3, cy, cx + 4, cy + 1, 0xff707070);
                    g.fill(cx, cy - 3, cx + 1, cy + 4, 0xff707070);
                    g.fill(cx - 1, cy - 1, cx + 2, cy + 2, 0xff8b8b8b);
                }

                int btnX = 27;
                int btnW = w - 34;
                ResourceLocation sprite = !hasWeapon ? BUTTON_DISABLED : (overRow ? BUTTON_HIGHLIGHTED : BUTTON);
                g.blitSprite(sprite, btnX, INSPECT_Y, btnW, INSPECT_H);
                String lbl = "Inspect Weapon";
                float scale = Math.min(1f, (btnW - 8) / (float) Math.max(1, font().width(lbl)));
                g.pose().pushPose();
                g.pose().translate(btnX + (btnW - font().width(lbl) * scale) / 2f, INSPECT_Y + 5 + pressOffset + (1 - scale) * 3, 0);
                g.pose().scale(scale, scale, 1);
                g.drawString(font(), lbl, 0, 0, hasWeapon ? (overRow ? 0xFFFFFFA0 : 0xFFFFFFFF) : 0xFFA0A0A0, hasWeapon);
                g.pose().popPose();
            } else {
                int btnX = 7;
                int btnW = w - 14;
                ResourceLocation sprite = !hasWeapon ? BUTTON_DISABLED : (overRow ? BUTTON_HIGHLIGHTED : BUTTON);
                g.blitSprite(sprite, btnX, INSPECT_Y, btnW, INSPECT_H);
                String lbl = "Inspect";
                float scale = Math.min(1f, (btnW - 6) / (float) Math.max(1, font().width(lbl)));
                g.pose().pushPose();
                g.pose().translate(btnX + (btnW - font().width(lbl) * scale) / 2f, INSPECT_Y + 5 + pressOffset + (1 - scale) * 3, 0);
                g.pose().scale(scale, scale, 1);
                g.drawString(font(), lbl, 0, 0, hasWeapon ? (overRow ? 0xFFFFFFA0 : 0xFFFFFFFF) : 0xFFA0A0A0, hasWeapon);
                g.pose().popPose();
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
            if (!compact() && y >= 5 && y < 16 && x >= 52 && x < 108) {
                int p = (x - 52) / 14;
                lines.add(Component.literal("Swap to " + AbilityTierSystem.presetName(p)).withStyle(ChatFormatting.AQUA));
                lines.add(Component.literal("Swaps 4 Active + 2 Passive abilities ([G] in combat).").withStyle(ChatFormatting.GRAY));
                g.renderComponentTooltip(font(), lines, mx, my);
                return;
            }
            if (y >= INSPECT_Y && y < INSPECT_Y + INSPECT_H && x >= 7 && x < paperWidth - 7) {
                int slot = inspectWeaponSlot();
                ItemStack weapon = inspectWeaponStack(slot);
                if (!compact() && x < 25 && !weapon.isEmpty()) {
                    GearHoverCard.drawItem(g, weapon, mx, my);
                    return;
                }
                if (!weapon.isEmpty()) {
                    int maxSteps = GearProgressionEngine.maxRankOrNodes(weapon);
                    int curSteps = Math.min(ProgressionComponents.getWeaponRank(weapon), maxSteps);
                    String stepLabel = GearProgressionEngine.isDestinyNodeWeapon(weapon)
                            ? ("Nodes " + curSteps + "/" + maxSteps)
                            : ("Rank " + curSteps + "/" + maxSteps);
                    lines.add(Component.literal("Inspect Weapon").withStyle(ChatFormatting.WHITE));
                    lines.add(Component.literal(weapon.getHoverName().getString() + "  •  " + stepLabel).withStyle(ChatFormatting.AQUA));
                    lines.add(Component.literal("View unlocked perk nodes, weapon stats, and 3D model.").withStyle(ChatFormatting.GRAY));
                } else {
                    lines.add(Component.literal("Inspect Weapon").withStyle(ChatFormatting.GRAY));
                    lines.add(Component.literal("Carry an Arsenal weapon in your inventory to inspect.").withStyle(ChatFormatting.DARK_GRAY));
                }
                g.renderComponentTooltip(font(), lines, mx, my);
                return;
            }
            for (int i = 0; i < 6; i++) {
                int lx = compact() ? compactX(i) : 7, ly = compact() ? compactY(i) : rowY(i);
                int width = compact() ? Math.max(17, (paperWidth - 13) / 2) : paperWidth - 14;
                if (x < lx || x >= lx + width || y < ly || y >= ly + (compact() ? 23 : 16)) continue;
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
            if (lines.isEmpty() && y >= 119 && y < INSPECT_Y) {
                var stats = BinderProgressView.read();
                if (stats != null) {
                    lines.add(Component.literal("Paracausal Level " + stats.level() + " (Unlocks Ability Tiers I-V)"));
                    lines.add(Component.literal(stats.xp() + " / " + stats.needed() + " Paracausal XP").withStyle(ChatFormatting.GRAY));
                    lines.add(Component.literal("Tiers: T1=Lvl 1, T2=Lvl 8, T3=Lvl 16, T4=Lvl 26, T5=Lvl 36").withStyle(ChatFormatting.AQUA));
                }
            }
            if ((lines.isEmpty() && y < 16) || (y >= 119 && y < INSPECT_Y)) {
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
                slots.add("Arrow keys focus Set A through D or Inspect Weapon, Enter activates");
                out.add(NarratedElementType.HINT, Component.literal(String.join(". ", slots)));
            }
        }
    }
}
