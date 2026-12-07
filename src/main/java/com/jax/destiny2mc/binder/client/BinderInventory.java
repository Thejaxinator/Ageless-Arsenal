package com.jax.destiny2mc.binder.client;

import com.jax.destiny2mc.binder.AbilityTierSystem;
import com.jax.destiny2mc.binder.BinderAbility;
import com.jax.destiny2mc.binder.BinderCatalog;
import com.jax.destiny2mc.binder.BinderClientState;
import com.jax.destiny2mc.binder.BinderContent;
import com.jax.destiny2mc.binder.BinderSnapshot;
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
 * Optional quick-access Paracausal & Void-Bound Inventory Drawer.
 * Supports generic 4-slot active cycling (Left/Right-Click), Rank upgrading (Middle-Click / [U]),
 * Codex unlocking ([+] button), Set A..D presets, and Weapon Inspection.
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
    private static final int INK = 0xff303030;
    private static final int MUTED = 0xff484848;
    private static final ResourceLocation SLOT = ResourceLocation.withDefaultNamespace("container/slot");
    private static final ResourceLocation BUTTON = ResourceLocation.withDefaultNamespace("widget/button");
    private static final ResourceLocation BUTTON_HIGHLIGHTED = ResourceLocation.withDefaultNamespace("widget/button_highlighted");
    private static final ResourceLocation BUTTON_DISABLED = ResourceLocation.withDefaultNamespace("widget/button_disabled");
    private static final ResourceLocation XP_BASE = ResourceLocation.withDefaultNamespace("hud/experience_bar_background");
    private static final ResourceLocation XP_FILL = ResourceLocation.withDefaultNamespace("hud/experience_bar_progress");

    private static int unlockPreviewCursor = 0;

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
        int btn = event.getButton();
        if (btn == 0 || btn == 1 || btn == 2) {
            if (drawer.isMouseOver(x, y) && btn == 0) {
                drawer.keyFocusItem = 0;
                drawer.mouseClicked(x, y, 0);
                event.getScreen().setFocused(drawer);
            } else if (drawer.onPaper(x, y)) {
                drawer.clickPaper(x, y, btn);
                event.getScreen().setFocused(drawer);
            }
        }
        drawer.pressButton = btn;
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

        private static List<BinderAbility> ownedPoolForSlot(BinderSnapshot snap, int slot) {
            boolean passiveSlot = slot >= 4;
            List<BinderAbility> out = new ArrayList<>();
            for (BinderAbility ab : BinderCatalog.all()) {
                if (snap.unlocked().contains(ab.id()) && ab.isPassive() == passiveSlot) {
                    out.add(ab);
                }
            }
            return out;
        }

        private static List<BinderAbility> unlockablePool(BinderSnapshot snap) {
            List<BinderAbility> out = new ArrayList<>();
            for (BinderAbility ab : BinderCatalog.all()) {
                if (!snap.unlocked().contains(ab.id())) out.add(ab);
            }
            return out;
        }

        private void cycleSlot(int slot, int dir, boolean clearSlot) {
            playClickSound();
            if (clearSlot) {
                BinderClientState.equip("", slot);
                return;
            }
            BinderSnapshot snap = BinderClientState.snapshot();
            List<BinderAbility> pool = ownedPoolForSlot(snap, slot);
            if (pool.isEmpty()) return;
            String curId = slot < 4 ? snap.active().get(slot) : snap.passive().get(slot - 4);
            int curIdx = -1;
            for (int i = 0; i < pool.size(); i++) {
                if (pool.get(i).id().equals(curId)) {
                    curIdx = i;
                    break;
                }
            }
            int nextIdx = curIdx < 0 ? (dir >= 0 ? 0 : pool.size() - 1)
                    : Math.floorMod(curIdx + dir, pool.size());
            BinderClientState.equip(pool.get(nextIdx).id(), slot);
        }

        private void handleUnlockButton(int mouseButton) {
            playClickSound();
            BinderSnapshot snap = BinderClientState.snapshot();
            if (Screen.hasShiftDown() && Minecraft.getInstance().player != null && Minecraft.getInstance().player.isCreative()) {
                BinderClientState.toggleCreativeFree();
                return;
            }
            List<BinderAbility> unowned = unlockablePool(snap);
            if (unowned.isEmpty()) return;
            if (mouseButton == 1) {
                unlockPreviewCursor = Math.floorMod(unlockPreviewCursor + 1, unowned.size());
            } else {
                BinderAbility target = unowned.get(Math.floorMod(unlockPreviewCursor, unowned.size()));
                BinderClientState.purchase(target.id());
            }
        }

        private void clickPaper(double mx, double my, int btn) {
            int x = (int) (mx - paperLeft);
            int y = (int) (my - paperTop);
            if (!compact() && y >= 5 && y < 16) {
                int startX = 46;
                for (int p = 0; p < AbilityTierSystem.PRESET_COUNT; p++) {
                    int px = startX + p * 13;
                    if (x >= px && x < px + 11) {
                        keyFocusItem = p + 1;
                        playClickSound();
                        if (btn == 1) BinderClientState.savePreset(p);
                        else BinderClientState.loadPreset(p);
                        return;
                    }
                }
                if (x >= 100 && x < 114) {
                    keyFocusItem = 5;
                    handleUnlockButton(btn);
                    return;
                }
            }
            for (int i = 0; i < 6; i++) {
                int lx = compact() ? compactX(i) : 7, ly = compact() ? compactY(i) : rowY(i);
                int width = compact() ? Math.max(17, (paperWidth - 13) / 2) : paperWidth - 14;
                if (x >= lx && x < lx + width && y >= ly && y < ly + (compact() ? 23 : 16)) {
                    keyFocusItem = 6 + i;
                    if (btn == 2) {
                        var ab = ability(i);
                        if (ab != null) {
                            playClickSound();
                            BinderClientState.upgrade(ab.id());
                        }
                    } else if (btn == 1) {
                        cycleSlot(i, -1, Screen.hasShiftDown());
                    } else {
                        cycleSlot(i, 1, false);
                    }
                    return;
                }
            }
            if (y >= INSPECT_Y && y < INSPECT_Y + INSPECT_H && x >= 7 && x < paperWidth - 7) {
                keyFocusItem = 12;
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
                    keyFocusItem = (keyFocusItem + 1) % 13;
                    return true;
                }
                if (keyCode == GLFW.GLFW_KEY_UP || keyCode == GLFW.GLFW_KEY_LEFT) {
                    keyFocusItem = Math.floorMod(keyFocusItem - 1, 13);
                    return true;
                }
                if (keyCode == GLFW.GLFW_KEY_U && keyFocusItem >= 6 && keyFocusItem <= 11) {
                    var ab = ability(keyFocusItem - 6);
                    if (ab != null) {
                        playClickSound();
                        BinderClientState.upgrade(ab.id());
                        return true;
                    }
                }
                if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER || keyCode == GLFW.GLFW_KEY_SPACE) {
                    if (keyFocusItem >= 1 && keyFocusItem <= 4 && !compact()) {
                        playClickSound();
                        BinderClientState.loadPreset(keyFocusItem - 1);
                        return true;
                    }
                    if (keyFocusItem == 5 && !compact()) {
                        handleUnlockButton(Screen.hasShiftDown() ? 1 : 0);
                        return true;
                    }
                    if (keyFocusItem >= 6 && keyFocusItem <= 11) {
                        cycleSlot(keyFocusItem - 6, Screen.hasShiftDown() ? -1 : 1, false);
                        return true;
                    }
                    if (keyFocusItem == 12) {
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
            text(g, "Loadout", 7, 6, INK);
            var snapshot = BinderClientState.snapshot();
            if (!compact()) {
                int startX = 46;
                for (int p = 0; p < AbilityTierSystem.PRESET_COUNT; p++) {
                    int px = startX + p * 13;
                    boolean sel = snapshot.activePreset() == p;
                    boolean overPreset = (localMx >= px && localMx < px + 11 && localMy >= 5 && localMy < 16)
                            || (kbFocus && keyFocusItem == p + 1);
                    g.blitSprite(sel || overPreset ? BUTTON_HIGHLIGHTED : BUTTON, px, 5, 11, 11);
                    String ch = Character.toString((char) ('A' + p));
                    g.drawString(font(), ch, px + 3, 7, sel ? 0xFFFFFFA0 : 0xFFFFFFFF, true);
                }
                boolean overUnlock = (localMx >= 100 && localMx < 114 && localMy >= 5 && localMy < 16)
                        || (kbFocus && keyFocusItem == 5);
                g.blitSprite(overUnlock ? BUTTON_HIGHLIGHTED : BUTTON, 100, 5, 14, 11);
                g.drawString(font(), "+", 104, 7, overUnlock ? 0xFFFFFFA0 : 0xFF8CFFAA, true);

                String balance = Integer.toString(snapshot.motes());
                int x = w - 6 - font().width(balance);
                g.pose().pushPose();
                g.pose().translate(x - 11, 4, 0);
                g.pose().scale(.65f, .65f, 1);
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
                int rowW = small ? Math.max(17, (w - 13) / 2) : (w - 14);
                boolean rowHover = (localMx >= x && localMx < x + rowW && localMy >= y && localMy < y + (small ? 23 : 16))
                        || (kbFocus && keyFocusItem == 6 + i);
                if (rowHover && !small) {
                    g.fill(x, y, x + rowW, y + 16, 0x30ffffff);
                    g.renderOutline(x, y, rowW, 16, 0xff6b562e);
                }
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
                    String nm = ability == null ? "Click to Equip"
                            : (ability.name() + " [" + AbilityTierSystem.rankRoman(snapshot.rankOf(ability.id())) + "]");
                    fit(g, nm, 26, y + 4, w - 36 - keySpace, ability == null ? MUTED : INK);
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
                String level = "Lvl " + stats.level() + "  •  " + AbilityTierSystem.presetName(snapshot.activePreset());
                fit(g, level, 7, 120, w - 14, INK);
                int bar = w - 14, fill = stats.needed() <= 0 ? bar : (int) Math.clamp((long) bar * stats.xp() / stats.needed(), 0, bar);
                g.blitSprite(XP_BASE, 7, 129, bar, 5);
                if (fill > 0) g.blitSprite(XP_FILL, bar, 5, 0, 0, 7, 129, fill, 5);
                if (!compact()) {
                    fit(g, "+" + number(stats.healthBonus() / 2) + " hearts   +" + number(stats.armorBonus()) + " armor", 7, 135, w - 14, MUTED);
                }
            } else {
                fit(g, snapshot.motes() + " motes  •  " + snapshot.unlocked().size() + " unlocked", 7, 125, w - 14, INK);
            }

            drawWeaponInspectSection(g, w, localMx, localMy, kbFocus && keyFocusItem == 12);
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
            var snap = BinderClientState.snapshot();

            if (!compact() && y >= 5 && y < 16) {
                if (x >= 46 && x < 98) {
                    int p = (x - 46) / 13;
                    lines.add(Component.literal(AbilityTierSystem.presetName(p)).withStyle(ChatFormatting.AQUA));
                    lines.add(Component.literal("Left-Click: Load Set  |  Right-Click: Save Set").withStyle(ChatFormatting.GRAY));
                    g.renderComponentTooltip(font(), lines, mx, my);
                    return;
                }
                if (x >= 100 && x < 114) {
                    List<BinderAbility> unowned = unlockablePool(snap);
                    lines.add(Component.literal("Codex Ability Unlock").withStyle(ChatFormatting.GOLD));
                    if (unowned.isEmpty()) {
                        lines.add(Component.literal("All " + BinderCatalog.all().size() + " abilities unlocked!").withStyle(ChatFormatting.GREEN));
                    } else {
                        BinderAbility next = unowned.get(Math.floorMod(unlockPreviewCursor, unowned.size()));
                        lines.add(Component.literal("Selected: " + next.name() + " (Tier " + AbilityTierSystem.tierRoman(AbilityTierSystem.tierOf(next)) + ")")
                                .withStyle(ChatFormatting.AQUA));
                        lines.add(Component.literal("Cost: " + next.motes() + " Motes & " + next.levels() + " XP Lvls (Req Lvl "
                                + AbilityTierSystem.requiredCareerLevelForUnlock(next) + ")").withStyle(ChatFormatting.YELLOW));
                        lines.add(Component.literal(next.description()).withStyle(ChatFormatting.GRAY));
                        lines.add(Component.literal("Left-Click: Unlock (near Station/Creative)  |  Right-Click: Cycle ("
                                + unowned.size() + " left)").withStyle(ChatFormatting.DARK_GRAY));
                    }
                    if (Minecraft.getInstance().player != null && Minecraft.getInstance().player.isCreative()) {
                        lines.add(Component.literal("Shift+Left-Click: Toggle Creative Free Costs ("
                                + (snap.creativeNoCost() ? "ON" : "OFF") + ")").withStyle(ChatFormatting.LIGHT_PURPLE));
                    }
                    g.renderComponentTooltip(font(), lines, mx, my);
                    return;
                }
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
                    lines.add(Component.literal(a.name() + " [Rank " + AbilityTierSystem.rankRoman(snap.rankOf(a.id())) + "]")
                            .withStyle(ChatFormatting.GOLD));
                    lines.add(Component.literal(a.description()).withStyle(ChatFormatting.GRAY));
                    lines.add(Component.literal("Left/Right-Click: Cycle Owned  |  Shift+Right-Click: Clear  |  Middle-Click / [U]: Upgrade")
                            .withStyle(ChatFormatting.DARK_AQUA));
                    g.renderComponentTooltip(font(), lines, mx, my);
                    return;
                }
                lines.add(Component.literal(i < 4 ? "Active Slot " + (i + 1) + " (" + key(i) + ")" : "Passive Slot " + (i - 3))
                        .withStyle(ChatFormatting.WHITE));
                lines.add(Component.literal("Left-Click to equip any unlocked ability (or use the Energy Binder block).")
                        .withStyle(ChatFormatting.GRAY));
                g.renderComponentTooltip(font(), lines, mx, my);
                return;
            }

            if (lines.isEmpty() && y >= 119 && y < INSPECT_Y) {
                var stats = BinderProgressView.read();
                if (stats != null) {
                    lines.add(Component.literal("Paracausal Level " + stats.level() + " (Unlocks Ability Tiers I-V)"));
                    lines.add(Component.literal(stats.xp() + " / " + stats.needed() + " Paracausal XP").withStyle(ChatFormatting.GRAY));
                }
                lines.add(Component.literal(snap.unlocked().size() + " / " + BinderCatalog.all().size() + " Codex Abilities Unlocked")
                        .withStyle(ChatFormatting.GOLD));
                lines.add(Component.literal(snap.motes() + " Motes of Light  •  " + snap.levels() + " XP levels")
                        .withStyle(ChatFormatting.YELLOW));
            }
            if (!lines.isEmpty()) g.renderComponentTooltip(font(), lines, mx, my);
        }

        @Override
        public void updateWidgetNarration(NarrationElementOutput out) {
            super.updateWidgetNarration(out);
            if (HudConfig.inventoryDrawerOpen && !tucked) {
                out.add(NarratedElementType.HINT, Component.literal(
                        "Arrow keys navigate Presets A to D, Codex Unlock, 6 Ability Slots, and Weapon Inspect. Enter cycles or activates; U upgrades rank."));
            }
        }
    }
}
