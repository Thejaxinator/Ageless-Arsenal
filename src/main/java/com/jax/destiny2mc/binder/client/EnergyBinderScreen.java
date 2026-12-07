package com.jax.destiny2mc.binder.client;

import com.jax.destiny2mc.binder.AbilityTierSystem;
import com.jax.destiny2mc.binder.BinderAbility;
import com.jax.destiny2mc.binder.BinderCatalog;
import com.jax.destiny2mc.binder.BinderClientState;
import com.jax.destiny2mc.binder.BinderSnapshot;
import com.jax.destiny2mc.binder.WarframeBinderCatalog;
import com.jax.destiny2mc.client.HudConfig;
import com.jax.destiny2mc.client.ui.DestinyUiTextures;
import com.jax.destiny2mc.progression.PlayerWallet;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;
import static com.jax.destiny2mc.binder.client.BinderGraphics.*;
import static com.jax.destiny2mc.client.ui.DestinyUiTextures.*;

/**
 * Classic Paracausal Subclass & Light Attunement Screen (800x450 virtual canvas).
 * Restored dedicated Energy Binder interface with 4 generic active sockets,
 * cooldown-only Supers (capped at 80s base cooldown), pure 60-entry Destiny pool,
 * and direct Void-Bound Tenno Arsenal navigation.
 */
public final class EnergyBinderScreen extends Screen {
    private static final int W = 800, H = 450;
    private static final int COLS = 4, ROWS = 3, PAGE_SIZE = COLS * ROWS;
    private static final int MASTERWORK_SUPER_GOLD = 0xFFF5DC56;
    private static final String[] TABS = {"GRENADE", "MELEE", "SUPER & CLASS", "ASPECTS & GLIDE"};
    private static final String[] TAB_ICONS = {
            "destiny/cat_grenade.png",
            "destiny/cat_melee.png",
            "destiny/cat_super.png",
            "destiny/cat_passive.png"
    };

    private int tab, scroll, slot;
    private String selected = "", focus = "", lastMessage = "";
    private Object signature;
    private boolean switchingScreen, pending, inspectFocus;
    private int pendingTicks;
    private BinderSnapshot beforeRequest;
    private final List<Control> controls = new ArrayList<>();
    private float scale;
    private int ox, oy;

    public EnergyBinderScreen() { super(Component.literal("Paracausal Subclass")); }
    @Override public boolean isPauseScreen() { return false; }

    @Override
    protected void init() {
        scale = Math.min(width / (float) W, height / (float) H);
        ox = Math.round((width - W * scale) / 2);
        oy = Math.round((height - H * scale) / 2);
        signature = null;
        switchingScreen = false;
        BinderClientState.refresh();
        sync();
    }

    @Override
    public void removed() {
        if (!switchingScreen && minecraft != null && minecraft.getConnection() != null) BinderClientState.close();
    }

    @Override
    public void tick() {
        if (pending && (BinderClientState.snapshot() != beforeRequest || --pendingTicks <= 0)) pending = false;
        sync();
    }

    private boolean isPlayerCreative() {
        return minecraft != null && minecraft.player != null && minecraft.player.isCreative();
    }

    private List<BinderAbility> entries() {
        return BinderCatalog.all().stream().filter(a -> !a.isWarframe()).filter(a -> switch (tab) {
            case 0 -> a.category().equalsIgnoreCase("grenade");
            case 1 -> a.category().equalsIgnoreCase("melee");
            case 2 -> !passive(a) && !a.category().equalsIgnoreCase("melee") && !a.category().equalsIgnoreCase("grenade");
            default -> passive(a);
        }).toList();
    }

    private BinderAbility byId(String id) { return BinderCatalog.get(id); }
    private String installed(BinderSnapshot s, int index) { return index < 4 ? s.active().get(index) : s.passive().get(index - 4); }

    private void tab(int next) {
        tab = next;
        scroll = 0;
        selected = "";
        if ((next == 3) != (slot >= 4)) {
            slot = next == 3 ? 4 : 0;
        }
        focus = "tab" + tab;
        signature = null;
        sync();
    }

    private void scroll(int amount) {
        int maxOffset = Math.max(0, ((entries().size() - 1) / COLS) * COLS - (ROWS - 1) * COLS);
        scroll = Math.clamp(scroll + amount, 0, maxOffset);
        signature = null;
        sync();
    }

    private void send(Runnable packet) {
        if (pending) return;
        beforeRequest = BinderClientState.snapshot();
        pending = true;
        pendingTicks = 40;
        packet.run();
        signature = null;
    }

    private void sync() {
        List<BinderAbility> list = entries();
        if (!list.isEmpty() && list.stream().noneMatch(a -> a.id().equals(selected))) selected = list.getFirst().id();
        BinderSnapshot state = BinderClientState.snapshot();
        boolean creative = isPlayerCreative();
        boolean freeCosts = creative && state.creativeNoCost();
        HudConfig.ensureLoaded();
        Object next = List.of(tab, scroll, slot, selected, state, pending, HudConfig.pixelArtIcons, creative);
        if (next.equals(signature)) return;
        signature = next;
        if (getFocused() instanceof Control c) focus = c.id;
        clearWidgets();
        controls.clear();

        if (creative) {
            add("creativefree", "Toggle free Binder costs", 398, 4, 144, 18, !pending,
                    () -> send(BinderClientState::toggleCreativeFree));
        }

        add("iconstyle", "Toggle 64x HD or 16x Pixel icons", 548, 4, 124, 18, true, HudConfig::toggleIconArtStyle);

        for (int i = 0; i < TABS.length; i++) {
            int t = i;
            add("tab" + i, TABS[i] + " abilities", 42 + i * 142, 90, 136, 24, true, () -> tab(t));
        }
        add("warframe", "Void-Bound Tenno abilities", 622, 90, 146, 24, true, () -> {
            switchingScreen = true;
            minecraft.setScreen(new WarframeBinderScreen());
        });

        for (int p = 0; p < AbilityTierSystem.PRESET_COUNT; p++) {
            final int presetIdx = p;
            add("preset" + p, "Load " + AbilityTierSystem.presetName(p), 456 + p * 48, 48, 44, 24, !pending,
                    () -> send(() -> BinderClientState.loadPreset(presetIdx)));
        }

        for (int i = 0; i < PAGE_SIZE && scroll + i < list.size(); i++) {
            BinderAbility a = list.get(scroll + i);
            int col = i % COLS;
            int row = i / COLS;
            int cx = 74 + col * 68;
            int cy = 158 + row * 58;
            add("entry" + a.id(), a.name() + ", " + a.element(), cx - 20, cy - 20, 40, 40, true,
                    () -> { selected = a.id(); }).ability = a;
        }
        add("prev", "Previous abilities", 42, 314, 34, 18, scroll > 0, () -> scroll(-COLS));
        add("next", "More abilities", 296, 314, 34, 18, scroll + PAGE_SIZE < list.size(), () -> scroll(COLS));

        BinderAbility a = byId(selected);
        if (a != null) {
            boolean owned = state.unlocked().contains(selected);
            int reqCareer = AbilityTierSystem.requiredCareerLevelForUnlock(a);
            boolean tierOk = freeCosts || state.careerLevel() >= reqCareer;
            boolean available = owned
                    ? !installed(state, slot).equals(selected)
                    : (tierOk && (freeCosts || (state.motes() >= a.motes() && state.levels() >= a.levels())));
            add("commit", owned ? "Bind " + a.name() : "Unlock " + a.name(), 376, 304, 152, 28, available && !pending,
                    () -> send(() -> {
                        if (owned) BinderClientState.equip(a.id(), slot);
                        else BinderClientState.purchase(a.id());
                    }));

            int rank = state.rankOf(a.id());
            boolean canUpgrade = owned && rank < AbilityTierSystem.MAX_RANK && (freeCosts || (
                    state.careerLevel() >= AbilityTierSystem.requiredCareerLevelForUpgrade(a, rank + 1)
                            && state.motes() >= AbilityTierSystem.upgradeMoteCost(a, rank + 1)
                            && (minecraft.player != null
                            && PlayerWallet.glimmer(minecraft.player) >= AbilityTierSystem.upgradeGlimmerCost(a, rank + 1)
                            && PlayerWallet.modComponents(minecraft.player) >= AbilityTierSystem.upgradeModCompCost(a, rank + 1))));
            add("upgrade", "Upgrade " + a.name(), 536, 304, 142, 28, canUpgrade && !pending,
                    () -> send(() -> BinderClientState.upgrade(a.id())));

            add("clear", "Clear " + slotLabel(slot), 686, 304, 82, 28, !installed(state, slot).isEmpty() && !pending,
                    () -> send(() -> BinderClientState.equip("", slot)));
        }

        for (int i = 0; i < 6; i++) {
            final int k = i;
            String id = installed(state, i);
            BinderAbility cur = byId(id);
            int sx = 42 + i * 122 + (i >= 4 ? 12 : 0);
            add("slot" + i, slotLabel(i) + ", " + (cur == null ? "empty" : cur.name()), sx, 362, 114, 48, true, () -> {
                if ((tab == 3) != (k >= 4)) { tab = k >= 4 ? 3 : 0; scroll = 0; selected = ""; }
                slot = k;
            }).ability = cur;
        }

        for (var c : controls) if (c.id.equals(focus) && c.active) { setFocused(c); break; }
        if (!state.message().isBlank() && !state.message().equals(lastMessage)) {
            lastMessage = state.message();
            minecraft.getNarrator().sayNow(Component.literal(lastMessage));
        }
    }

    private static String slotLabel(int i) { return i < 4 ? "active " + (i + 1) : "passive " + (i - 3); }

    private final class Control extends AbstractWidget {
        final String id;
        final Runnable action;
        BinderAbility ability;

        Control(String id, String name, int x, int y, int w, int h, boolean enabled, Runnable action) {
            super(ox + Math.round(x * scale), oy + Math.round(y * scale),
                    Math.max(1, Math.round(w * scale)), Math.max(1, Math.round(h * scale)), Component.literal(name));
            this.id = id;
            this.action = action;
            active = enabled;
        }

        void activate() {
            if (active) { focus = id; action.run(); signature = null; sync(); }
        }

        @Override public void onClick(double x, double y) { activate(); }
        @Override public boolean keyPressed(int k, int sc, int mods) {
            if (k == GLFW.GLFW_KEY_ENTER || k == GLFW.GLFW_KEY_SPACE || k == GLFW.GLFW_KEY_KP_ENTER) { activate(); return true; }
            return false;
        }
        @Override protected void renderWidget(GuiGraphics g, int x, int y, float t) {}
        @Override protected void updateWidgetNarration(NarrationElementOutput out) { defaultButtonNarrationText(out); }
    }

    private Control add(String id, String name, int x, int y, int w, int h, boolean enabled, Runnable r) {
        var c = new Control(id, name, x, y, w, h, enabled, r);
        controls.add(c);
        addWidget(c);
        return c;
    }

    private boolean hover(String id, int mx, int my) {
        for (var c : controls) if (c.id.equals(id)) return c.active && (c.isMouseOver(mx, my) || c.isFocused());
        return false;
    }

    private void d1Button(GuiGraphics g, String id, String label, int x, int y, int w, int h,
                          int accentColor, boolean selectedBtn, boolean enabled, int mx, int my) {
        boolean over = hover(id, mx, my);
        int fill = !enabled ? 0x14FFFFFF
                : (selectedBtn ? ((0x68 << 24) | (accentColor & 0x00FFFFFF))
                : (over ? ((0x52 << 24) | (accentColor & 0x00FFFFFF)) : 0x2416222C));
        g.fill(x, y, x + w, y + h, fill);
        g.fill(x, y, x + 3, y + h, enabled ? accentColor : RULE_SOFT);
        drawSharpOutline(g, x, y, w, h, (selectedBtn || over) && enabled ? TEXT_BRIGHT : (enabled ? 0x66FFFFFF : RULE_SOFT));
        String clipped = clip(font, label, w - 10);
        g.drawString(font, clipped, x + (w - font.width(clipped)) / 2, y + (h - 8) / 2,
                enabled ? TEXT_BRIGHT : TEXT_SUB, false);
    }

    private void drawCreativeCostPill(GuiGraphics g, int x, int y, int w, int h, boolean freeOn, int mx, int my) {
        boolean over = hover("creativefree", mx, my);
        int accent = freeOn ? D1_EXOTIC_GOLD : D1_PERK_BLUE;
        int fill = freeOn ? 0x58483A10 : (over ? 0x55223648 : 0x3014202B);
        g.fill(x, y, x + w, y + h, fill);
        g.fill(x, y, x + 3, y + h, accent);
        drawSharpOutline(g, x, y, w, h, over || freeOn ? TEXT_BRIGHT : 0x55FFFFFF);
        String lbl = freeOn ? "★ FREE COSTS: ON" : "COSTS: STANDARD";
        g.pose().pushPose();
        g.pose().translate(x + (w - font.width(lbl) * 0.72f) / 2f, y + (h - 6) / 2f, 0);
        g.pose().scale(0.72f, 0.72f, 1.0f);
        g.drawString(font, lbl, 0, 0, freeOn ? D1_EXOTIC_GOLD : (over ? TEXT_BRIGHT : TEXT_SUB), false);
        g.pose().popPose();
    }

    @Override public void renderBackground(GuiGraphics g, int x, int y, float t) {}

    @Override
    public void render(GuiGraphics g, int mx, int my, float t) {
        sync();
        var s = BinderClientState.snapshot();
        boolean creative = isPlayerCreative();
        boolean freeCosts = creative && s.creativeNoCost();
        var list = entries();
        BinderAbility a = byId(selected);
        String elem = a != null ? a.element() : "kinetic";
        int elemTint = destinyElementColor(elem);

        g.fillGradient(0, 0, width, height, BG_DEEP, BG_BOTTOM);
        g.pose().pushPose();
        g.pose().translate(ox, oy, 0);
        g.pose().scale(scale, scale, 1.0f);

        drawStudioCanvas800x450(g, 566, 224, elemTint & 0x00FFFFFF);
        drawTinted(g, tex("destiny/emblem_traveler.png"), 646, 134, 118, 118, 0x12FFFFFF);
        drawTinted(g, subclassSuperEmblem(elem), 664, 286, 92, 92, (0x20 << 24) | (elemTint & 0x00FFFFFF));

        g.fillGradient(0, 0, 800, 26, 0x880B1015, 0x440B1015);
        g.fill(0, 26, 800, 27, 0x38FFFFFF);
        drawTinted(g, tex("destiny/emblem_tricorn.png"), 42, 5, 16, 16, 0xCCDCE8F2);
        g.drawString(font, "GUARDIAN PARACAUSAL SUBCLASS  //  THE TRAVELER'S LIGHT", 64, 9, TEXT_SUB, false);
        if (creative) {
            drawCreativeCostPill(g, 398, 4, 144, 18, freeCosts, mx, my);
        }
        drawIconStylePill(g, font, 548, 4, 124, 18, hover("iconstyle", mx, my));
        drawTinted(g, tex("destiny/emblem_titan.png"), 688, 5, 15, 15, 0x66DCE8F2);
        drawTinted(g, tex("destiny/emblem_hunter.png"), 710, 5, 15, 15, 0x66DCE8F2);
        drawTinted(g, tex("destiny/emblem_warlock.png"), 732, 5, 15, 15, 0x66DCE8F2);
        drawTinted(g, tex("destiny/emblem_ghost.png"), 754, 5, 15, 15, D1_EXOTIC_GOLD);

        drawCircleRing(g, 66, 57, 25, (0x55 << 24) | (elemTint & 0x00FFFFFF), 44);
        drawFilledDiamond(g, 66, 57, 21, (0xCC << 24) | blendDark(elemTint), TEXT_BRIGHT);
        drawTinted(g, subclassEmblem(elem), 53, 44, 26, 26, 0xFFFFFFFF);

        g.pose().pushPose();
        g.pose().translate(100, 39, 0);
        g.pose().scale(1.65f, 1.65f, 1.0f);
        g.drawString(font, "ENERGY BINDER", 0, 0, TEXT_BRIGHT, false);
        g.pose().popPose();

        int unlockedTier = s.careerLevel() >= 36 ? 5 : (s.careerLevel() >= 26 ? 4 : (s.careerLevel() >= 16 ? 3 : (s.careerLevel() >= 8 ? 2 : 1)));
        g.drawString(font, "PARACAUSAL LEVEL " + s.careerLevel() + "   •   TIER "
                + AbilityTierSystem.tierRoman(unlockedTier) + "   •   "
                + s.unlocked().size() + " UNLOCKED", 101, 63, elemTint, false);

        g.drawString(font, "LOADOUT SETS  ([G] SWAP)", 456, 36, TEXT_SUB, false);
        for (int p = 0; p < AbilityTierSystem.PRESET_COUNT; p++) {
            String lbl = "SET " + (char) ('A' + p);
            boolean activeSet = s.activePreset() == p;
            d1Button(g, "preset" + p, lbl, 456 + p * 48, 48, 44, 24,
                    activeSet ? D1_EXOTIC_GOLD : D1_PERK_BLUE, activeSet, !pending, mx, my);
        }

        // Light Rating & Codex Mastery bar in upper-right header
        g.pose().pushPose();
        g.pose().translate(658, 36, 0);
        g.pose().scale(1.30f, 1.30f, 1.0f);
        g.drawString(font, "✦ " + (200 + s.careerLevel() * 5), 0, 0, D1_EXOTIC_GOLD, false);
        g.pose().popPose();
        float codexFrac = Mth.clamp(s.unlocked().size() / (float) Math.max(1, BinderCatalog.all().size()), 0f, 1f);
        String codexHdr = "CODEX " + s.unlocked().size() + " / " + BinderCatalog.all().size();
        g.drawString(font, codexHdr, 658, 53, TEXT_SUB, false);
        g.fill(658, 64, 768, 69, RULE_SOFT);
        g.fill(658, 64, 658 + Math.round(110 * codexFrac), 69, elemTint);

        for (int i = 0; i < TABS.length; i++) {
            int tx = 42 + i * 142;
            boolean curTab = tab == i;
            boolean overTab = hover("tab" + i, mx, my);
            g.fill(tx, 90, tx + 136, 114, curTab ? 0x664684B8 : (overTab ? 0x28FFFFFF : 0x2210161E));
            if (curTab) g.fill(tx, 112, tx + 136, 114, elemTint);
            drawSharpOutline(g, tx, 90, 136, 24, curTab || overTab ? TEXT_BRIGHT : RULE_SOFT);
            drawTinted(g, tex(TAB_ICONS[i]), tx + 8, 94, 16, 16, curTab ? elemTint : TEXT_SUB);
            g.drawString(font, TABS[i], tx + 28, 98, curTab ? TEXT_BRIGHT : TEXT_SUB, false);
        }
        d1Button(g, "warframe", "VOID-BOUND // TENNO ›", 622, 90, 146, 24, 0xFFD9BC85, false, true, mx, my);

        g.fill(42, 122, 768, 123, DIVIDER);

        for (int r = 0; r < ROWS; r++) {
            int cy = 158 + r * 58;
            g.fill(74, cy, 278, cy + 1, 0x1EFFFFFF);
        }
        for (int c = 0; c < COLS; c++) {
            int cx = 74 + c * 68;
            g.fill(cx, 158, cx + 1, 274, 0x16FFFFFF);
        }

        if (list.isEmpty()) {
            g.drawString(font, "No abilities found in this category.", 54, 206, TEXT_SUB, false);
        }

        for (int i = 0; i < PAGE_SIZE && scroll + i < list.size(); i++) {
            BinderAbility nodeAb = list.get(scroll + i);
            int col = i % COLS;
            int row = i / COLS;
            int cx = 74 + col * 68;
            int cy = 158 + row * 58;
            int rad = 18;

            boolean isSelected = nodeAb.id().equals(selected);
            boolean isOver = hover("entry" + nodeAb.id(), mx, my);
            boolean owned = s.unlocked().contains(nodeAb.id());
            boolean isEquipped = s.active().contains(nodeAb.id()) || s.passive().contains(nodeAb.id());
            int tier = AbilityTierSystem.tierOf(nodeAb);
            int reqLvl = AbilityTierSystem.requiredCareerLevelForUnlock(nodeAb);
            int abRank = owned ? s.rankOf(nodeAb.id()) : 1;
            int nodeElemCol = destinyElementColor(nodeAb.element());
            boolean isSup = AbilityTierSystem.isSuper(nodeAb);

            if (isSelected || isOver) {
                drawCircleRing(g, cx, cy, rad + 4, isSup ? MASTERWORK_SUPER_GOLD : TEXT_BRIGHT, 36);
            }
            if (owned) {
                int fill = isEquipped ? ((0xEE << 24) | (nodeElemCol & 0x00FFFFFF))
                        : (isSelected ? D1_PERK_BLUE : 0xAA1B2B38);
                int ring = abRank >= 3 ? D1_EXOTIC_GOLD : (isEquipped ? TEXT_BRIGHT : D1_UPGRADE_GREEN);
                drawFilledCircle(g, cx, cy, rad, fill);
                drawCircleRing(g, cx, cy, rad, ring, 36);
                drawCircleRing(g, cx, cy, rad + 1, ring, 36);
                AbilityGlyph.draw(g, nodeAb.id(), cx - 10, cy - 10, 20, 0xFFFFFFFF);
            } else {
                drawFilledCircle(g, cx, cy, rad, 0x8810161C);
                drawCircleRing(g, cx, cy, rad, 0x44FFFFFF, 32);
                float tierProg = freeCosts ? 1.0f : Mth.clamp(s.careerLevel() / (float) Math.max(1, reqLvl), 0f, 1f);
                drawProgressArc(g, cx, cy, rad + 1, tierProg, tierProg >= 1f ? D1_EXOTIC_GOLD : D1_UPGRADE_GREEN);
                AbilityGlyph.draw(g, nodeAb.id(), cx - 10, cy - 10, 20, tierProg >= 1f ? 0xCCFFFFFF : 0x88B8C4CE);
            }

            String subLbl = owned
                    ? (abRank >= 3 ? "★ R-III" : ("R-" + AbilityTierSystem.rankRoman(abRank)))
                    : ((isSup ? "SUP " : "T") + AbilityTierSystem.tierRoman(tier));
            int subCol = owned ? (abRank >= 3 ? D1_EXOTIC_GOLD : D1_UPGRADE_GREEN)
                    : ((freeCosts || s.careerLevel() >= reqLvl) ? D1_EXOTIC_GOLD : TEXT_SUB);
            g.pose().pushPose();
            g.pose().translate(cx - font.width(subLbl) * 0.36f, cy + 22, 0);
            g.pose().scale(0.72f, 0.72f, 1.0f);
            g.drawString(font, subLbl, 0, 0, subCol, false);
            g.pose().popPose();
        }

        d1Button(g, "prev", "‹", 42, 314, 34, 18, D1_PERK_BLUE, false, scroll > 0, mx, my);
        d1Button(g, "next", "›", 296, 314, 34, 18, D1_PERK_BLUE, false, scroll + PAGE_SIZE < list.size(), mx, my);
        String pageStr = (list.isEmpty() ? 0 : scroll + 1) + "-" + Math.min(scroll + PAGE_SIZE, list.size()) + " OF " + list.size();
        g.drawString(font, pageStr, 186 - font.width(pageStr) / 2, 319, TEXT_SUB, false);

        if (a != null) {
            int tint = destinyElementColor(a.element());
            int tier = AbilityTierSystem.tierOf(a);
            int reqCareer = AbilityTierSystem.requiredCareerLevelForUnlock(a);
            boolean owned = s.unlocked().contains(selected);
            int rank = owned ? s.rankOf(a.id()) : 1;
            int nextRank = Math.min(AbilityTierSystem.MAX_RANK, rank + 1);
            boolean isSup = AbilityTierSystem.isSuper(a);

            g.fill(376, 134, 418, 176, isSup ? MASTERWORK_SUPER_GOLD : tint);
            g.fill(378, 136, 416, 174, 0xDD121820);
            drawSharpOutline(g, 376, 134, 42, 42, TEXT_BRIGHT);
            AbilityGlyph.draw(g, a.id(), 383, 141, 28, tint);

            String upName = a.name().toUpperCase(Locale.ROOT);
            float nScale = Math.min(1.45f, 330.0f / Math.max(1, font.width(upName)));
            g.pose().pushPose();
            g.pose().translate(428, 136, 0);
            g.pose().scale(nScale, nScale, 1.0f);
            g.drawString(font, upName, 0, 0, TEXT_BRIGHT, false);
            g.pose().popPose();

            String subHdr = (title(a.element()) + (isSup ? " SUPER" : "") + "  •  TIER " + AbilityTierSystem.tierRoman(tier)
                    + (owned ? ("  •  RANK " + AbilityTierSystem.rankRoman(rank) + " / III")
                    : (freeCosts ? "  •  FREE UNLOCK" : ("  •  UNLOCKS AT LEVEL " + reqCareer)))).toUpperCase(Locale.ROOT);
            g.drawString(font, subHdr, 428, 158, isSup ? MASTERWORK_SUPER_GOLD : tint, false);

            int yy = 182;
            for (var line : font.split(Component.literal(a.description()), 386)) {
                if (yy >= 212) break;
                g.drawString(font, line, 376, yy, 0xFFD8E2EC, false);
                yy += 10;
            }

            g.fill(376, 215, 768, 216, DIVIDER);

            boolean previewUpgrade = owned && rank < AbilityTierSystem.MAX_RANK && hover("upgrade", mx, my);
            int curCdTicks = AbilityTierSystem.effectiveCooldownTicks(a, rank);
            int curEffBar = curCdTicks <= 0 ? 100 : Mth.clamp(48 + (rank - 1) * 18, 20, 100);
            int nxtEffBar = curCdTicks <= 0 ? 100 : (previewUpgrade || owned && rank < 3 ? Mth.clamp(48 + (nextRank - 1) * 18, 20, 100) : curEffBar);
            int curPotBar = Mth.clamp(Math.round(55 * AbilityTierSystem.potencyMultiplier(rank)), 20, 100);
            int nxtPotBar = (owned && rank < 3) ? Mth.clamp(Math.round(55 * AbilityTierSystem.potencyMultiplier(nextRank)), 20, 100) : curPotBar;

            drawD1AbilityBar(g, "Cooldown Rate", 476, 223, 168, curEffBar, nxtEffBar,
                    curCdTicks > 0 ? String.format(Locale.ROOT, "%.1fs", curCdTicks / 20f) : "Passive");
            drawD1AbilityBar(g, "Light Potency", 476, 239, 168, curPotBar, nxtPotBar,
                    "+" + Math.round((AbilityTierSystem.potencyMultiplier(rank) - 1f) * 100) + "%");
            drawD1AbilityBar(g, "Tier Mastery", 476, 255, 168, rank * 33 + 1, rank * 33 + 1,
                    "Rank " + AbilityTierSystem.rankRoman(rank));

            g.fill(376, 272, 768, 273, DIVIDER);

            boolean bound = installed(s, slot).equals(selected);
            boolean tierOk = freeCosts || s.careerLevel() >= reqCareer;
            boolean canPay = tierOk && (freeCosts || (s.motes() >= a.motes() && s.levels() >= a.levels()));
            String costInfo;
            if (pending) {
                costInfo = "Synchronizing Paracausal Ledger...";
            } else if (freeCosts && (!owned || rank < AbilityTierSystem.MAX_RANK)) {
                costInfo = "★ FREE COSTS ACTIVE: 0 Cost & All Paracausal Tiers Open";
            } else if (!owned) {
                costInfo = !tierOk
                        ? ("Requires Paracausal Level " + reqCareer + " (Complete Bounties & Combat Patrols)")
                        : ("Unlock Requirement:  " + a.motes() + " Motes of Light  +  " + a.levels() + " XP Levels");
            } else if (rank < AbilityTierSystem.MAX_RANK) {
                int nr = rank + 1;
                int mcReq = AbilityTierSystem.upgradeModCompCost(a, nr);
                costInfo = "Rank " + AbilityTierSystem.rankRoman(nr) + " Upgrade (Req Lvl "
                        + AbilityTierSystem.requiredCareerLevelForUpgrade(a, nr) + "):  "
                        + AbilityTierSystem.upgradeMoteCost(a, nr) + " Motes  +  "
                        + AbilityTierSystem.upgradeGlimmerCost(a, nr) + "G"
                        + (mcReq > 0 ? ("  +  " + mcReq + " Mod Comp") : "");
            } else {
                costInfo = "MASTERWORKED AT RANK III  (-24% Cooldown, +35% Paracausal Potency)";
            }
            g.drawString(font, clip(font, costInfo, 390), 376, 282,
                    freeCosts ? D1_EXOTIC_GOLD : (owned ? (rank >= 3 ? D1_EXOTIC_GOLD : D1_UPGRADE_GREEN) : (canPay ? D1_EXOTIC_GOLD : TEXT_SUB)), false);

            d1Button(g, "commit", owned ? (bound ? "BOUND TO SLOT" : "BIND TO SLOT") : (freeCosts ? "FREE UNLOCK ★" : "UNLOCK LIGHT"),
                    376, 304, 152, 28, freeCosts && !owned ? D1_EXOTIC_GOLD : D1_PERK_BLUE,
                    owned && !bound, !pending && (owned ? !bound : canPay), mx, my);

            String upLbl = !owned ? "LOCKED" : (rank >= AbilityTierSystem.MAX_RANK ? "RANK III ★"
                    : (freeCosts ? ("FREE -> R-" + AbilityTierSystem.rankRoman(rank + 1)) : ("UPGRADE -> R-" + AbilityTierSystem.rankRoman(rank + 1))));
            boolean upEnabled = false;
            for (var c : controls) if ("upgrade".equals(c.id)) upEnabled = c.active;
            d1Button(g, "upgrade", upLbl, 536, 304, 142, 28, D1_EXOTIC_GOLD, false, upEnabled, mx, my);
            d1Button(g, "clear", "CLEAR", 686, 304, 82, 28, D1_STAT_LOSS, false, !pending && !installed(s, slot).isEmpty(), mx, my);
        }

        g.fill(42, 344, 768, 345, RULE_SOFT);
        g.drawString(font, "GENERIC ACTIVE SLOTS  (" + AbilityTierSystem.presetName(s.activePreset()).toUpperCase(Locale.ROOT) + ")",
                42, 349, TEXT_SUB, false);
        if (!s.message().isBlank()) {
            g.drawString(font, clip(font, s.message(), 240), 278, 349, D1_EXOTIC_GOLD, false);
        }
        g.drawString(font, "ASPECTS & MOVEMENT", 542, 349, TEXT_SUB, false);

        for (int i = 0; i < 6; i++) {
            int sx = 42 + i * 122 + (i >= 4 ? 12 : 0);
            int sy = 362;
            var current = byId(installed(s, i));
            boolean chosenSlot = slot == i;
            boolean overSlot = hover("slot" + i, mx, my);
            boolean isSupSlot = current != null && AbilityTierSystem.isSuper(current);
            int slotCol = current != null
                    ? (current.isWarframe() ? WarframeBinderCatalog.accentColor(current.id())
                    : (isSupSlot ? MASTERWORK_SUPER_GOLD : destinyElementColor(current.element())))
                    : D1_PERK_BLUE;

            g.fill(sx, sy, sx + 114, sy + 48, chosenSlot ? 0x55294155 : 0x88121B24);
            g.fill(sx, sy, sx + 114, sy + 2, current != null ? slotCol : RULE_SOFT);
            drawSharpOutline(g, sx, sy, 114, 48, (chosenSlot || overSlot) ? TEXT_BRIGHT : (current != null ? 0x66FFFFFF : RULE_SOFT));

            String key = i < 4 ? ("[" + BinderKeys.keyName(i) + "]") : ("P" + (i - 3));
            String rk = current != null ? (" • R-" + AbilityTierSystem.rankRoman(s.rankOf(current.id()))) : "";
            g.drawString(font, key + rk, sx + 6, sy + 6, chosenSlot ? D1_EXOTIC_GOLD : TEXT_SUB, false);
            if (current != null) {
                AbilityGlyph.draw(g, current.id(), sx + 92, sy + 5, 16, slotCol);
            }
            String label = current == null ? "Unbound Socket" : current.name();
            g.drawString(font, clip(font, label, 102), sx + 6, sy + 26, current == null ? TEXT_SUB : TEXT_BRIGHT, false);
        }

        g.fill(0, 424, 800, 450, FOOTER_BLACK);
        int glim = minecraft != null && minecraft.player != null ? PlayerWallet.glimmer(minecraft.player) : 0;
        int mc = minecraft != null && minecraft.player != null ? PlayerWallet.modComponents(minecraft.player) : 0;
        String currencies = freeCosts
                ? "★ FREE COSTS ACTIVE  (0 MOTES • 0 GLIMMER • ALL TIERS OPEN)"
                : String.format("MOTES %d   •   GLIMMER %d   •   MOD COMP %d   •   XP LVL %d",
                s.motes(), glim, mc, s.levels());
        g.drawString(font, currencies, 20, 433, D1_EXOTIC_GOLD, false);
        String footerPrompts = "[1-6] Slot   [Enter] Bind/Unlock   [U] Upgrade   [G] Set A-D   [V] 64x/16x   [Esc] Close";
        g.drawString(font, footerPrompts, 784 - font.width(footerPrompts), 433, TEXT_BRIGHT, false);

        drawHoveredNodeD1Tooltip(g, s, freeCosts, mx, my);

        g.pose().popPose();
    }

    private void drawD1AbilityBar(GuiGraphics g, String label, int barX, int y, int barW,
                                  int curVal, int nextVal, String valueTag) {
        g.drawString(font, label, barX - 8 - font.width(label), y, TEXT_SUB, false);
        g.fill(barX, y + 1, barX + barW, y + 8, RULE_SOFT);
        int curPx = Math.round(barW * Mth.clamp(curVal / 100.0f, 0.04f, 1.0f));
        int nxtPx = Math.round(barW * Mth.clamp(nextVal / 100.0f, 0.04f, 1.0f));
        g.fill(barX, y + 1, barX + curPx, y + 8, TEXT_BRIGHT);
        if (nxtPx > curPx) {
            g.fill(barX + curPx, y + 1, barX + nxtPx, y + 8, D1_UPGRADE_GREEN);
        }
        g.drawString(font, valueTag, barX + barW + 10, y, nxtPx > curPx ? D1_UPGRADE_GREEN : TEXT_BRIGHT, false);
    }

    private void drawHoveredNodeD1Tooltip(GuiGraphics g, BinderSnapshot s, boolean freeCosts, int mx, int my) {
        double vx = (mx - ox) / scale;
        double vy = (my - oy) / scale;
        for (Control c : controls) {
            if (c.ability != null && c.id.startsWith("entry") && (c.isMouseOver(mx, my) || (inspectFocus && c.isFocused()))) {
                BinderAbility ab = c.ability;
                boolean owned = s.unlocked().contains(ab.id());
                int tier = AbilityTierSystem.tierOf(ab);
                int req = AbilityTierSystem.requiredCareerLevelForUnlock(ab);
                int rk = owned ? s.rankOf(ab.id()) : 1;
                String status = owned
                        ? (title(ab.element()).toUpperCase(Locale.ROOT) + "  •  TIER " + AbilityTierSystem.tierRoman(tier) + "  •  RANK " + AbilityTierSystem.rankRoman(rk))
                        : (freeCosts ? ("TIER " + AbilityTierSystem.tierRoman(tier) + "  •  FREE UNLOCK")
                        : ("TIER " + AbilityTierSystem.tierRoman(tier) + "  •  REQUIRES PARACAUSAL LVL " + req));
                int stCol = owned ? D1_UPGRADE_GREEN : ((freeCosts || s.careerLevel() >= req) ? D1_EXOTIC_GOLD : TEXT_SUB);
                DestinyUiTextures.drawD1Tooltip(g, font, ab.name().toUpperCase(Locale.ROOT), status, stCol,
                        ab.description(), (int) Math.round(vx), (int) Math.round(vy), 18);
                return;
            }
        }
    }

    private static int destinyElementColor(String element) {
        if (element == null) return 0xFFDCE6F0;
        return switch (element.toLowerCase(Locale.ROOT)) {
            case "solar" -> 0xFFF2721B;
            case "arc" -> 0xFF5CC2F2;
            case "void" -> 0xFFB184E5;
            case "stasis" -> 0xFF4D88FF;
            case "strand" -> 0xFF35E076;
            case "prismatic" -> 0xFFE582B2;
            default -> 0xFFDCE6F0;
        };
    }

    private static int blendDark(int argb) {
        int r = (((argb >>> 16) & 0xFF) * 28) / 100;
        int gr = (((argb >>> 8) & 0xFF) * 28) / 100;
        int b = ((argb & 0xFF) * 28) / 100;
        return (r << 16) | (gr << 8) | b;
    }

    @Override public void mouseMoved(double x, double y) { inspectFocus = false; super.mouseMoved(x, y); }
    @Override public boolean mouseScrolled(double x, double y, double dx, double dy) {
        double vx = (x - ox) / scale, vy = (y - oy) / scale;
        if (vx >= 36 && vx < 350 && vy >= 125 && vy < 336 && dy != 0) {
            scroll(dy > 0 ? -COLS : COLS);
            return true;
        }
        return super.mouseScrolled(x, y, dx, dy);
    }
    @Override public boolean keyPressed(int key, int scan, int mods) {
        inspectFocus = true;
        if (key >= GLFW.GLFW_KEY_1 && key <= GLFW.GLFW_KEY_6) {
            int k = key - GLFW.GLFW_KEY_1;
            if ((tab == 3) != (k >= 4)) { tab = k >= 4 ? 3 : 0; scroll = 0; selected = ""; }
            slot = k;
            signature = null;
            sync();
            return true;
        }
        if (key == GLFW.GLFW_KEY_U) {
            for (var c : controls) if ("upgrade".equals(c.id) && c.active) { c.activate(); return true; }
        }
        if (key == GLFW.GLFW_KEY_DELETE || key == GLFW.GLFW_KEY_BACKSPACE) {
            for (var c : controls) if ("clear".equals(c.id) && c.active) { c.activate(); return true; }
        }
        if (key == GLFW.GLFW_KEY_V) {
            HudConfig.toggleIconArtStyle();
            signature = null;
            sync();
            return true;
        }
        if (key == GLFW.GLFW_KEY_G) {
            send(BinderClientState::cyclePreset);
            return true;
        }
        if (key == GLFW.GLFW_KEY_PAGE_DOWN || key == GLFW.GLFW_KEY_PAGE_UP) {
            scroll(key == GLFW.GLFW_KEY_PAGE_DOWN ? PAGE_SIZE : -PAGE_SIZE);
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }
}
