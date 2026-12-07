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
import com.jax.destiny2mc.status.StatusType;
import com.jax.destiny2mc.status.client.StatusHudRenderer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.lwjgl.glfw.GLFW;
import static com.jax.destiny2mc.binder.client.BinderGraphics.clip;
import static com.jax.destiny2mc.binder.client.BinderGraphics.passive;
import static com.jax.destiny2mc.binder.client.BinderGraphics.title;
import static com.jax.destiny2mc.client.ui.DestinyUiTextures.*;

/**
 * Concept A: Destiny 3.0 Subclass Aspect Diamond Screen (800x450 virtual studio canvas).
 *
 * Design Read: Paracausal Subclass & Aspect Attunement interface for Destiny/Warframe players,
 * in Bungie Lightfall/Final Shape 3.0 FUI visual language, dial ENERGY 2 / RHYTHM 3 / MOTION 1.
 *
 * Reasons for major visual decisions (R-31):
 * - Palette: Deep slate studio field (#131E27 -> #0E171E) with crisp #F5F5F5/#B8C4CE text (>= 9.5:1 AA contrast)
 *   and Masterwork Gold (#F5DC56) reserved for selected socket / Tier V Super trim.
 * - Layout: Asymmetric 35% Guardian 3D Stage & Verb Glossary on left + 65% 4-Diamond Generic Active Circuit & Aspect Sockets on right.
 * - Focal Motif: 4 equal 45-degree rotated Generic Active Ability Diamonds (slot 0..3, any active ability bindable in any slot)
 *   arranged in a 4-point Subclass Diamond circuit branching rightward to 2 Aspect & Glide Passive Diamonds (slot 4..5),
 *   paired with Element Attunement filters (ALL..PRISM) and Section browser tabs (GRENADE, MELEE, CLASS, SUPER, ASPECTS & GLIDE).
 * - Accessibility & States: Full Tab/Arrow/1-6/Enter/U/Delete keyboard operability, high-contrast focus rings,
 *   and explicit Empty, Synchronizing, and Server Feedback states.
 */
public final class SubclassDiamondBinderScreen extends Screen {
    private static final int W = 800, H = 450;
    private static final int TRAY_COLS = 5, TRAY_ROWS = 2, TRAY_PAGE = TRAY_COLS * TRAY_ROWS;
    private static final int MASTERWORK_SUPER_GOLD = 0xFFF5DC56;

    private static final String[] ELEMENT_FILTERS = {"all", "solar", "arc", "void", "stasis", "strand", "prismatic"};
    private static final String[] ELEMENT_LABELS = {"ALL", "SOLAR", "ARC", "VOID", "STASIS", "STRAND", "PRISM"};

    private static final String[] SECTION_KEYS = {"grenade", "melee", "class", "super", "passive"};
    private static final String[] SECTION_LABELS = {"GRENADE", "MELEE", "CLASS", "SUPER", "ASPECTS & GLIDE"};

    // 4 Generic Active Ability Diamonds (slots 0..3) in a 4-point diamond circuit + 2 Aspect/Glide Diamonds (slots 4..5)
    private static final int[] SOCKET_CX = {442, 360, 524, 442, 678, 678};
    private static final int[] SOCKET_CY = {96, 148, 148, 200, 118, 178};
    private static final int[] SOCKET_R = {22, 22, 22, 22, 21, 21};
    private static final String[] SOCKET_TITLES = {
            "ABILITY I", "ABILITY II", "ABILITY III", "ABILITY IV", "ASPECT I", "ASPECT II"
    };

    private int elemIdx = 0;    // 0 = ALL
    private int sectionIdx = 0; // 0 = Grenade, 1 = Melee, 2 = Class, 3 = Super, 4 = Aspects & Glide
    private int slot = 0;       // Active Diamonds 0..3 (any active ability), Passive Diamonds 4..5
    private int lastActiveSlot = 0;
    private int scroll = 0;
    private String selected = "", focus = "", lastMessage = "";
    private Object signature;
    private boolean switchingScreen, pending, inspectFocus;
    private int pendingTicks;
    private BinderSnapshot beforeRequest;
    private final List<Control> controls = new ArrayList<>();

    private float scale;
    private int ox, oy;
    private float guardianYaw = 202.0f;
    private boolean draggingGuardian = false;
    private String modelError = "";

    public SubclassDiamondBinderScreen() {
        super(Component.literal("Subclass Aspect Diamond"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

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
        if (!switchingScreen && minecraft != null && minecraft.getConnection() != null) {
            BinderClientState.close();
        }
    }

    @Override
    public void tick() {
        if (pending && (BinderClientState.snapshot() != beforeRequest || --pendingTicks <= 0)) {
            pending = false;
        }
        sync();
    }

    private boolean isPlayerCreative() {
        return minecraft != null && minecraft.player != null && minecraft.player.isCreative();
    }

    private BinderAbility byId(String id) {
        return BinderCatalog.get(id);
    }

    private String installed(BinderSnapshot s, int index) {
        return index < 4 ? s.active().get(index) : s.passive().get(index - 4);
    }

    private static int sectionIndexForAbility(BinderAbility ab) {
        if (ab == null) return 0;
        if (passive(ab)) return 4;
        return switch (ab.category().toLowerCase(Locale.ROOT)) {
            case "melee" -> 1;
            case "class" -> 2;
            case "super" -> 3;
            default -> 0;
        };
    }

    private String activeElementKey(BinderSnapshot s) {
        if (elemIdx > 0 && elemIdx < ELEMENT_FILTERS.length) {
            return ELEMENT_FILTERS[elemIdx];
        }
        BinderAbility sel = byId(selected);
        if (sel != null && !sel.isWarframe() && !"kinetic".equalsIgnoreCase(sel.element())) {
            return sel.element().toLowerCase(Locale.ROOT);
        }
        for (int i = 0; i < 4; i++) {
            BinderAbility cur = byId(installed(s, i));
            if (cur != null && !cur.isWarframe() && !"kinetic".equalsIgnoreCase(cur.element())) {
                return cur.element().toLowerCase(Locale.ROOT);
            }
        }
        return "solar";
    }

    private List<BinderAbility> candidateEntries() {
        String elemFilter = ELEMENT_FILTERS[elemIdx];
        boolean wantPassive = sectionIdx == 4;
        String wantCat = SECTION_KEYS[sectionIdx];
        return BinderCatalog.all().stream()
                .filter(a -> !a.isWarframe())
                .filter(a -> passive(a) == wantPassive)
                .filter(a -> wantPassive || wantCat.equalsIgnoreCase(a.category()))
                .filter(a -> "all".equals(elemFilter)
                        || elemFilter.equalsIgnoreCase(a.element())
                        || (wantPassive && "kinetic".equalsIgnoreCase(a.element())))
                .toList();
    }

    private List<StatusType> verbsForElement(String elem) {
        return switch (elem.toLowerCase(Locale.ROOT)) {
            case "solar" -> List.of(StatusType.SCORCH, StatusType.IGNITION, StatusType.RADIANT, StatusType.RESTORATION, StatusType.CURE);
            case "arc" -> List.of(StatusType.JOLT, StatusType.BLIND, StatusType.AMPLIFIED, StatusType.BOLT_CHARGE);
            case "void" -> List.of(StatusType.VOLATILE, StatusType.WEAKEN, StatusType.SUPPRESS, StatusType.DEVOUR, StatusType.VOID_OVERSHIELD);
            case "stasis" -> List.of(StatusType.STASIS_SLOW, StatusType.STASIS_FREEZE, StatusType.FROST_ARMOR);
            case "strand" -> List.of(StatusType.SUSPEND, StatusType.SEVER, StatusType.UNRAVEL, StatusType.WOVEN_MAIL);
            default -> List.of(StatusType.SCORCH, StatusType.VOLATILE, StatusType.JOLT, StatusType.STASIS_FREEZE, StatusType.SUSPEND);
        };
    }

    private void selectSocket(int nextSlot) {
        slot = Math.clamp(nextSlot, 0, 5);
        if (slot < 4) {
            lastActiveSlot = slot;
        }
        scroll = 0;
        BinderSnapshot s = BinderClientState.snapshot();
        String curId = installed(s, slot);
        BinderAbility curAb = byId(curId);
        if (slot >= 4) {
            sectionIdx = 4;
        } else if (curAb != null && !curAb.isWarframe()) {
            sectionIdx = sectionIndexForAbility(curAb);
        } else if (sectionIdx == 4) {
            sectionIdx = 0;
        }
        if (curAb != null && !curAb.isWarframe()) {
            selected = curId;
        } else {
            selected = "";
        }
        signature = null;
        sync();
    }

    private void selectSection(int nextSec) {
        sectionIdx = Math.clamp(nextSec, 0, SECTION_KEYS.length - 1);
        scroll = 0;
        selected = "";
        if (sectionIdx == 4 && slot < 4) {
            slot = 4;
        } else if (sectionIdx < 4 && slot >= 4) {
            slot = Math.clamp(lastActiveSlot, 0, 3);
        }
        signature = null;
        sync();
    }

    private void scrollTray(int delta) {
        int maxOffset = Math.max(0, ((candidateEntries().size() - 1) / TRAY_COLS) * TRAY_COLS - (TRAY_ROWS - 1) * TRAY_COLS);
        scroll = Math.clamp(scroll + delta, 0, maxOffset);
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
        BinderSnapshot state = BinderClientState.snapshot();
        if ((slot >= 4) != (sectionIdx == 4)) {
            sectionIdx = slot >= 4 ? 4 : 0;
        }
        List<BinderAbility> list = candidateEntries();
        if (!list.isEmpty() && list.stream().noneMatch(a -> a.id().equals(selected))) {
            String curBound = installed(state, slot);
            if (!curBound.isEmpty() && list.stream().anyMatch(a -> a.id().equals(curBound))) {
                selected = curBound;
            } else {
                selected = list.getFirst().id();
            }
        }
        boolean creative = isPlayerCreative();
        boolean freeCosts = creative && state.creativeNoCost();
        HudConfig.ensureLoaded();

        Object next = List.of(elemIdx, sectionIdx, slot, scroll, selected, state, pending, HudConfig.pixelArtIcons, creative);
        if (next.equals(signature)) return;
        signature = next;
        if (getFocused() instanceof Control c) focus = c.id;
        clearWidgets();
        controls.clear();

        // 1. Header utility controls
        if (creative) {
            add("creativefree", "Toggle free Binder costs", 386, 4, 138, 18, !pending,
                    () -> send(BinderClientState::toggleCreativeFree));
        }
        add("iconstyle", "Toggle 64x HD or 16x Pixel icons", 530, 4, 122, 18, true, HudConfig::toggleIconArtStyle);
        add("warframe", "Open Void-Bound Tenno Arsenal", 658, 4, 124, 18, true, () -> {
            switchingScreen = true;
            minecraft.setScreen(new WarframeBinderScreen());
        });

        // 2. Left Stage: 3D Guardian reset + Loadout Presets A..D + Verb Glossary chips
        add("resetview", "Reset Guardian 3D rotation", 224, 88, 56, 16, true, () -> { guardianYaw = 202.0f; });
        for (int p = 0; p < AbilityTierSystem.PRESET_COUNT; p++) {
            final int presetIdx = p;
            add("preset" + p, "Load " + AbilityTierSystem.presetName(p), 20 + p * 68, 300, 62, 22, !pending,
                    () -> send(() -> BinderClientState.loadPreset(presetIdx)));
        }

        List<StatusType> verbs = verbsForElement(activeElementKey(state));
        for (int v = 0; v < verbs.size(); v++) {
            StatusType vt = verbs.get(v);
            int vx = 20 + (v % 2) * 135;
            int vy = 342 + (v / 2) * 24;
            Control vc = add("verb_" + vt.id(), vt.displayName() + ": " + vt.summary(), vx, vy, 129, 21, true, () -> {});
            vc.verb = vt;
        }

        // 3. Right Stage: Element Attunement Filter Bar
        for (int e = 0; e < ELEMENT_FILTERS.length; e++) {
            final int idx = e;
            add("elem" + e, ELEMENT_LABELS[e] + " element filter", 302 + e * 69, 34, 65, 22, true, () -> {
                elemIdx = idx;
                scroll = 0;
                selected = "";
            });
        }

        // 4. Right Stage: 4 Generic Active Diamonds (0..3) + 2 Passive Aspect Diamonds (4..5)
        for (int k = 0; k < 6; k++) {
            final int sIdx = k;
            BinderAbility cur = byId(installed(state, k));
            int cx = SOCKET_CX[k], cy = SOCKET_CY[k], r = SOCKET_R[k];
            Control sc = add("socket" + k, SOCKET_TITLES[k] + " socket, " + (cur == null ? "unbound" : cur.name()),
                    cx - r, cy - r, r * 2, r * 2, true, () -> selectSocket(sIdx));
            sc.ability = cur;
        }

        // 5. Section Tabs inside the Browser Tray (Grenade / Melee / Class / Super / Aspects & Glide)
        int[] secWidths = {78, 70, 70, 70, 122};
        int secX = 306;
        for (int s = 0; s < SECTION_LABELS.length; s++) {
            final int sIdx = s;
            int w = secWidths[s];
            add("sec" + s, SECTION_LABELS[s] + " section", secX, 242, w, 18, true, () -> selectSection(sIdx));
            secX += w + 4;
        }

        if (list.isEmpty() && elemIdx != 0) {
            add("resetfilter", "Show all elements for " + SECTION_LABELS[sectionIdx], 316, 318, 186, 22, true, () -> {
                elemIdx = 0;
                scroll = 0;
                selected = "";
            });
        }

        for (int i = 0; i < TRAY_PAGE && scroll + i < list.size(); i++) {
            BinderAbility ab = list.get(scroll + i);
            int col = i % TRAY_COLS;
            int row = i / TRAY_COLS;
            int bx = 306 + col * 43;
            int by = 266 + row * 53;
            add("cand_" + ab.id(), ab.name() + ", " + ab.element(), bx, by, 38, 38, true,
                    () -> { selected = ab.id(); }).ability = ab;
        }
        add("prev", "Previous section abilities", 306, 380, 32, 18, scroll > 0, () -> scrollTray(-TRAY_COLS));
        add("next", "Next section abilities", 489, 380, 32, 18, scroll + TRAY_PAGE < list.size(), () -> scrollTray(TRAY_COLS));

        BinderAbility a = byId(selected);
        if (a != null) {
            boolean owned = state.unlocked().contains(a.id());
            int reqCareer = AbilityTierSystem.requiredCareerLevelForUnlock(a);
            boolean tierOk = freeCosts || state.careerLevel() >= reqCareer;
            boolean available = owned
                    ? !installed(state, slot).equals(a.id())
                    : (tierOk && (freeCosts || (state.motes() >= a.motes() && state.levels() >= a.levels())));
            add("commit", owned ? "Bind " + a.name() + " to " + SOCKET_TITLES[slot] : "Unlock " + a.name(),
                    532, 386, 108, 26, available && !pending,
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
            add("upgrade", "Upgrade " + a.name(), 644, 386, 84, 26, canUpgrade && !pending,
                    () -> send(() -> BinderClientState.upgrade(a.id())));

            add("clear", "Clear " + SOCKET_TITLES[slot], 732, 386, 50, 26, !installed(state, slot).isEmpty() && !pending,
                    () -> send(() -> BinderClientState.equip("", slot)));
        }

        for (var c : controls) {
            if (c.id.equals(focus) && c.active) {
                setFocused(c);
                break;
            }
        }
        if (!state.message().isBlank() && !state.message().equals(lastMessage) && minecraft != null) {
            lastMessage = state.message();
            minecraft.getNarrator().sayNow(Component.literal(lastMessage));
        }
    }

    private final class Control extends AbstractWidget {
        final String id;
        final Runnable action;
        BinderAbility ability;
        StatusType verb;

        Control(String id, String name, int x, int y, int w, int h, boolean enabled, Runnable action) {
            super(ox + Math.round(x * scale), oy + Math.round(y * scale),
                    Math.max(1, Math.round(w * scale)), Math.max(1, Math.round(h * scale)), Component.literal(name));
            this.id = id;
            this.action = action;
            active = enabled;
        }

        void activate() {
            if (active) {
                focus = id;
                action.run();
                signature = null;
                sync();
            }
        }

        @Override public void onClick(double x, double y) { activate(); }
        @Override public boolean keyPressed(int k, int sc, int mods) {
            if (k == GLFW.GLFW_KEY_ENTER || k == GLFW.GLFW_KEY_SPACE || k == GLFW.GLFW_KEY_KP_ENTER) {
                activate();
                return true;
            }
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
        for (var c : controls) {
            if (c.id.equals(id)) return c.active && (c.isMouseOver(mx, my) || c.isFocused());
        }
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics g, int x, int y, float t) {}

    @Override
    public void render(GuiGraphics g, int mx, int my, float t) {
        sync();
        BinderSnapshot s = BinderClientState.snapshot();
        boolean creative = isPlayerCreative();
        boolean freeCosts = creative && s.creativeNoCost();
        String activeElem = activeElementKey(s);
        int elemColor = destinyElementColor(activeElem);

        g.fillGradient(0, 0, width, height, BG_DEEP, BG_BOTTOM);
        g.pose().pushPose();
        g.pose().translate(ox, oy, 0);
        g.pose().scale(scale, scale, 1.0f);

        // Studio backdrop centered behind the 4-Diamond Subclass Circuit
        drawStudioCanvas800x450(g, 488, 148, elemColor & 0x00FFFFFF);
        drawTinted(g, subclassSuperEmblem(activeElem), 686, 70, 88, 88, (0x1C << 24) | (elemColor & 0x00FFFFFF));

        // 1. Top Header Bar (y = 0..26)
        g.fillGradient(0, 0, 800, 26, 0xA80B1015, 0x660B1015);
        g.fill(0, 26, 800, 27, DIVIDER);
        drawTinted(g, tex("destiny/emblem_tricorn.png"), 20, 5, 16, 16, TEXT_BRIGHT);
        g.drawString(font, "PARACAUSAL SUBCLASS  //  4-DIAMOND ABILITY CONDUIT", 42, 9, TEXT_BRIGHT, false);

        if (creative) {
            drawCreativePill(g, 386, 4, 138, 18, freeCosts, mx, my);
        }
        drawIconStylePill(g, font, 530, 4, 122, 18, hover("iconstyle", mx, my));
        drawActionButton(g, "warframe", "TENNO ARSENAL ›", 658, 4, 124, 18, 0xFFD9BC85, false, true, mx, my);

        // =========================================================================
        // 2. LEFT STAGE: GUARDIAN 3D VIEWPORT, PRESETS & VERB GLOSSARY (x = 20..286)
        // =========================================================================
        drawFilledDiamond(g, 40, 54, 18, (0xD8 << 24) | blendDark(elemColor), elemColor);
        drawTinted(g, subclassEmblem(activeElem), 29, 43, 22, 22, 0xFFFFFFFF);

        String attuneName = (elemIdx == 0 ? (title(activeElem) + " Conduit") : (ELEMENT_LABELS[elemIdx] + " Attunement")).toUpperCase(Locale.ROOT);
        g.pose().pushPose();
        g.pose().translate(66, 38, 0);
        g.pose().scale(1.25f, 1.25f, 1.0f);
        g.drawString(font, clip(font, attuneName, 174), 0, 0, TEXT_BRIGHT, false);
        g.pose().popPose();

        int unlockedTier = s.careerLevel() >= 36 ? 5 : (s.careerLevel() >= 26 ? 4 : (s.careerLevel() >= 16 ? 3 : (s.careerLevel() >= 8 ? 2 : 1)));
        g.drawString(font, "LVL " + s.careerLevel() + "  •  TIER " + AbilityTierSystem.tierRoman(unlockedTier)
                + "  •  " + s.unlocked().size() + " UNLOCKED", 66, 56, elemColor, false);

        // 3D Armored Guardian Stage (x = 20..286, y = 82..292)
        g.fill(20, 82, 286, 292, 0x98101821);
        g.fill(20, 82, 286, 84, elemColor);
        drawSharpOutline(g, 20, 82, 266, 210, RULE_SOFT);
        drawCircleRing(g, 153, 232, 54, (0x2E << 24) | (elemColor & 0x00FFFFFF), 48);

        drawSmallChip(g, "resetview", "RESET 3D", 224, 88, 56, 16, D1_PERK_BLUE, mx, my);
        renderGuardianPreview(g, 153, 188);

        // Light Rating & Codex Mastery strip inside bottom of 3D stage (no separate Super Energy bar)
        g.fill(21, 258, 285, 291, 0xCC0B1117);
        g.drawString(font, "✦ " + (200 + s.careerLevel() * 5) + " LIGHT", 28, 264, D1_EXOTIC_GOLD, false);
        String targetTxt = SOCKET_TITLES[slot] + (slot < 4 ? (" [" + BinderKeys.keyName(slot) + "]") : " [PASSIVE]");
        g.drawString(font, targetTxt, 280 - font.width(targetTxt), 264, TEXT_BRIGHT, false);
        float codexFrac = Mth.clamp(s.unlocked().size() / (float) Math.max(1, BinderCatalog.all().size()), 0f, 1f);
        g.fill(28, 278, 278, 284, RULE_SOFT);
        g.fill(28, 278, 28 + Math.round(250 * codexFrac), 284, elemColor);

        // Loadout Presets A..D (y = 300..322)
        for (int p = 0; p < AbilityTierSystem.PRESET_COUNT; p++) {
            boolean activeSet = s.activePreset() == p;
            drawActionButton(g, "preset" + p, "SET " + (char) ('A' + p), 20 + p * 68, 300, 62, 22,
                    activeSet ? D1_EXOTIC_GOLD : D1_PERK_BLUE, activeSet, !pending, mx, my);
        }

        // Elemental Status Verb Glossary Chips (y = 328..416)
        g.drawString(font, "SUBCLASS VERB GLOSSARY (HOVER / TAB)", 20, 330, TEXT_SUB, false);
        List<StatusType> verbs = verbsForElement(activeElem);
        for (int v = 0; v < verbs.size(); v++) {
            StatusType vt = verbs.get(v);
            int vx = 20 + (v % 2) * 135;
            int vy = 342 + (v / 2) * 24;
            boolean overV = hover("verb_" + vt.id(), mx, my);
            int vCol = vt.argbColor();
            g.fill(vx, vy, vx + 129, vy + 21, overV ? 0x5524384A : 0x90121B24);
            g.fill(vx, vy, vx + 3, vy + 21, vCol);
            drawSharpOutline(g, vx, vy, 129, 21, overV ? TEXT_BRIGHT : RULE_SOFT);
            drawTinted(g, StatusHudRenderer.iconFor(vt), vx + 6, vy + 3, 15, 15, 0xFFFFFFFF);
            g.drawString(font, clip(font, vt.displayName(), 98), vx + 25, vy + 7, TEXT_BRIGHT, false);
        }

        // =========================================================================
        // 3. RIGHT STAGE: ELEMENT BAR & 4-DIAMOND GENERIC ACTIVE CIRCUIT (x = 302..782)
        // =========================================================================
        for (int e = 0; e < ELEMENT_FILTERS.length; e++) {
            int ex = 302 + e * 69;
            boolean curE = elemIdx == e;
            boolean overE = hover("elem" + e, mx, my);
            int eCol = e == 0 ? D1_PERK_BLUE : destinyElementColor(ELEMENT_FILTERS[e]);
            g.fill(ex, 34, ex + 65, 56, curE ? ((0x64 << 24) | (eCol & 0x00FFFFFF)) : (overE ? 0x30FFFFFF : 0x66101820));
            g.fill(ex, 34, ex + 65, 36, curE ? eCol : RULE_SOFT);
            drawSharpOutline(g, ex, 34, 65, 22, curE || overE ? TEXT_BRIGHT : RULE_SOFT);
            String elbl = ELEMENT_LABELS[e];
            g.drawString(font, elbl, ex + (65 - font.width(elbl)) / 2, 42, curE ? TEXT_BRIGHT : TEXT_SUB, false);
        }

        // Aspect Diamond Canvas Box (x = 302..782, y = 62..234)
        g.fill(302, 62, 782, 234, 0x7A0E161E);
        drawSharpOutline(g, 302, 62, 480, 172, RULE_SOFT);
        g.drawString(font, "4 GENERIC ACTIVE DIAMONDS (ANY ABILITY / SLOT)", 312, 69, TEXT_SUB, false);
        g.drawString(font, "ASPECTS & GLIDE", 636, 69, TEXT_SUB, false);

        // Draw crisp 4-point diamond circuit between slots 0..3 and branching conduits to Aspects 4..5
        int lineActive = (0xAA << 24) | (elemColor & 0x00FFFFFF);
        drawVectorLine(g, SOCKET_CX[0] - 14, SOCKET_CY[0] + 10, SOCKET_CX[1] + 14, SOCKET_CY[1] - 10, lineActive);
        drawVectorLine(g, SOCKET_CX[0] + 14, SOCKET_CY[0] + 10, SOCKET_CX[2] - 14, SOCKET_CY[2] - 10, lineActive);
        drawVectorLine(g, SOCKET_CX[1] + 14, SOCKET_CY[1] + 10, SOCKET_CX[3] - 14, SOCKET_CY[3] - 10, lineActive);
        drawVectorLine(g, SOCKET_CX[2] - 14, SOCKET_CY[2] + 10, SOCKET_CX[3] + 14, SOCKET_CY[3] - 10, lineActive);
        drawVectorLine(g, SOCKET_CX[1] + SOCKET_R[1], SOCKET_CY[1], SOCKET_CX[2] - SOCKET_R[2], SOCKET_CY[2], 0x44DCE8F2);

        drawVectorLine(g, SOCKET_CX[2] + SOCKET_R[2], SOCKET_CY[2] - 4, SOCKET_CX[4] - SOCKET_R[4], SOCKET_CY[4], 0x72DCE8F2);
        drawVectorLine(g, SOCKET_CX[2] + SOCKET_R[2], SOCKET_CY[2] + 4, SOCKET_CX[5] - SOCKET_R[5], SOCKET_CY[5], 0x72DCE8F2);

        for (int k = 0; k < 6; k++) {
            drawDiamondSocket(g, s, k, mx, my);
        }

        // =========================================================================
        // 4. SECTION TABS & SOCKET INSPECTION TRAY (x = 302..782, y = 238..418)
        // =========================================================================
        g.fill(302, 238, 782, 418, 0xB8101821);
        g.fill(302, 238, 782, 240, elemColor);
        drawSharpOutline(g, 302, 238, 480, 180, RULE_SOFT);

        int[] secWidths = {78, 70, 70, 70, 122};
        int secX = 306;
        for (int sec = 0; sec < SECTION_LABELS.length; sec++) {
            int w = secWidths[sec];
            boolean curSec = sectionIdx == sec;
            boolean overSec = hover("sec" + sec, mx, my);
            int secCol = sec == 3 ? MASTERWORK_SUPER_GOLD : elemColor;
            g.fill(secX, 242, secX + w, 260, curSec ? ((0x64 << 24) | (secCol & 0x00FFFFFF)) : (overSec ? 0x30FFFFFF : 0x550D151D));
            g.fill(secX, 242, secX + w, 244, curSec ? secCol : RULE_SOFT);
            drawSharpOutline(g, secX, 242, w, 18, curSec || overSec ? TEXT_BRIGHT : RULE_SOFT);
            String slbl = SECTION_LABELS[sec];
            g.pose().pushPose();
            g.pose().translate(secX + (w - font.width(slbl) * 0.76f) / 2f, 248, 0);
            g.pose().scale(0.76f, 0.76f, 1.0f);
            g.drawString(font, slbl, 0, 0, curSec ? TEXT_BRIGHT : TEXT_SUB, false);
            g.pose().popPose();
            secX += w + 4;
        }
        String bindBadge = "TARGET: " + SOCKET_TITLES[slot];
        g.pose().pushPose();
        g.pose().translate(776 - font.width(bindBadge) * 0.74f, 248, 0);
        g.pose().scale(0.74f, 0.74f, 1.0f);
        g.drawString(font, bindBadge, 0, 0, D1_EXOTIC_GOLD, false);
        g.pose().popPose();

        List<BinderAbility> cands = candidateEntries();
        if (cands.isEmpty()) {
            g.drawString(font, "No " + ELEMENT_LABELS[elemIdx] + " abilities in " + SECTION_LABELS[sectionIdx] + ".", 312, 296, TEXT_BRIGHT, false);
            if (elemIdx != 0) {
                drawActionButton(g, "resetfilter", "SHOW ALL ELEMENTS", 316, 318, 186, 22, D1_PERK_BLUE, false, true, mx, my);
            }
        } else {
            for (int i = 0; i < TRAY_PAGE && scroll + i < cands.size(); i++) {
                BinderAbility ab = cands.get(scroll + i);
                int col = i % TRAY_COLS;
                int row = i / TRAY_COLS;
                int bx = 306 + col * 43;
                int by = 266 + row * 53;

                boolean isSel = ab.id().equals(selected);
                boolean isOver = hover("cand_" + ab.id(), mx, my);
                boolean owned = s.unlocked().contains(ab.id());
                boolean equipped = s.active().contains(ab.id()) || s.passive().contains(ab.id());
                int abCol = destinyElementColor(ab.element());
                int abRank = owned ? s.rankOf(ab.id()) : 1;
                boolean isSup = AbilityTierSystem.isSuper(ab);

                int fill = owned
                        ? (equipped ? ((0x96 << 24) | (abCol & 0x00FFFFFF)) : (isSel ? 0x8824425E : 0xAA16222E))
                        : 0x880E141B;
                g.fill(bx, by, bx + 38, by + 38, fill);
                g.fill(bx, by, bx + 38, by + 2, owned ? (abRank >= 3 || isSup ? D1_EXOTIC_GOLD : abCol) : RULE_SOFT);
                drawSharpOutline(g, bx, by, 38, 38, (isSel || isOver) ? TEXT_BRIGHT : (owned ? 0x66FFFFFF : RULE_SOFT));
                if (isSel) {
                    drawSharpOutline(g, bx - 1, by - 1, 40, 40, D1_EXOTIC_GOLD);
                }
                AbilityGlyph.draw(g, ab.id(), bx + 7, by + 7, 24, owned ? 0xFFFFFFFF : 0x88B8C4CE);

                String mini = owned ? ("R-" + AbilityTierSystem.rankRoman(abRank)) : ("T" + AbilityTierSystem.tierRoman(AbilityTierSystem.tierOf(ab)));
                int miniCol = owned ? (abRank >= 3 ? D1_EXOTIC_GOLD : D1_UPGRADE_GREEN) : TEXT_SUB;
                g.pose().pushPose();
                g.pose().translate(bx + 19 - font.width(mini) * 0.35f, by + 40, 0);
                g.pose().scale(0.70f, 0.70f, 1.0f);
                g.drawString(font, mini, 0, 0, miniCol, false);
                g.pose().popPose();
            }
        }

        drawActionButton(g, "prev", "‹", 306, 380, 32, 18, D1_PERK_BLUE, false, scroll > 0, mx, my);
        drawActionButton(g, "next", "›", 489, 380, 32, 18, D1_PERK_BLUE, false, scroll + TRAY_PAGE < cands.size(), mx, my);
        String pg = (cands.isEmpty() ? 0 : scroll + 1) + "-" + Math.min(scroll + TRAY_PAGE, cands.size()) + " / " + cands.size();
        g.drawString(font, pg, 413 - font.width(pg) / 2, 385, TEXT_SUB, false);

        if (!s.message().isBlank() || pending) {
            String feedback = pending ? "Synchronizing Binder..." : s.message();
            g.drawString(font, clip(font, feedback, 214), 306, 403, D1_EXOTIC_GOLD, false);
        }

        // Vertical divider separating Candidate Grid and Inspection Card
        g.fill(526, 264, 527, 412, DIVIDER);

        // Right-half Inspection Card (x = 532..778)
        BinderAbility a = byId(selected);
        if (a != null) {
            int tint = destinyElementColor(a.element());
            int tier = AbilityTierSystem.tierOf(a);
            int reqCareer = AbilityTierSystem.requiredCareerLevelForUnlock(a);
            boolean owned = s.unlocked().contains(a.id());
            int rank = owned ? s.rankOf(a.id()) : 1;
            boolean isSup = AbilityTierSystem.isSuper(a);

            g.fill(532, 265, 564, 297, isSup ? MASTERWORK_SUPER_GOLD : tint);
            g.fill(534, 267, 562, 295, 0xEE10171F);
            drawSharpOutline(g, 532, 265, 32, 32, TEXT_BRIGHT);
            AbilityGlyph.draw(g, a.id(), 536, 269, 24, tint);

            g.drawString(font, clip(font, a.name().toUpperCase(Locale.ROOT), 208), 570, 266, TEXT_BRIGHT, false);
            String meta = (title(a.element()) + " " + title(a.category()) + " • T" + AbilityTierSystem.tierRoman(tier)
                    + (owned ? (" • R-" + AbilityTierSystem.rankRoman(rank)) : (" • LVL " + reqCareer))).toUpperCase(Locale.ROOT);
            g.drawString(font, clip(font, meta, 208), 570, 277, isSup ? MASTERWORK_SUPER_GOLD : tint, false);

            int effCd = AbilityTierSystem.effectiveCooldownTicks(a, rank);
            String statsLine = effCd > 0
                    ? String.format(Locale.ROOT, "CD %.1fs  •  +%d%% Potency  •  Any Active Diamond",
                    effCd / 20f, Math.round((AbilityTierSystem.potencyMultiplier(rank) - 1f) * 100))
                    : "Passive Aspect / Glide";
            g.drawString(font, clip(font, statsLine, 208), 570, 288, TEXT_SUB, false);

            int dy = 302;
            for (var line : font.split(Component.literal(a.description()), 244)) {
                if (dy >= 352) break;
                g.drawString(font, line, 532, dy, 0xFFE2EAF2, false);
                dy += 10;
            }

            g.fill(532, 355, 778, 356, RULE_SOFT);
            boolean bound = installed(s, slot).equals(a.id());
            boolean tierOk = freeCosts || s.careerLevel() >= reqCareer;
            boolean canPay = tierOk && (freeCosts || (s.motes() >= a.motes() && s.levels() >= a.levels()));

            String reqText;
            if (freeCosts && (!owned || rank < AbilityTierSystem.MAX_RANK)) {
                reqText = "★ FREE COSTS: 0 Motes, 0 Glimmer, All Tiers Open";
            } else if (!owned) {
                reqText = !tierOk
                        ? ("Locked: Requires Paracausal Level " + reqCareer)
                        : ("Unlock: " + a.motes() + " Motes + " + a.levels() + " XP Levels");
            } else if (rank < AbilityTierSystem.MAX_RANK) {
                int nr = rank + 1;
                int mcReq = AbilityTierSystem.upgradeModCompCost(a, nr);
                reqText = "R-" + AbilityTierSystem.rankRoman(nr) + " (Lvl "
                        + AbilityTierSystem.requiredCareerLevelForUpgrade(a, nr) + "): "
                        + AbilityTierSystem.upgradeMoteCost(a, nr) + "M + "
                        + AbilityTierSystem.upgradeGlimmerCost(a, nr) + "G"
                        + (mcReq > 0 ? (" + " + mcReq + "MC") : "");
            } else {
                reqText = "MASTERWORKED RANK III (-24% CD, +35% Potency)";
            }
            g.drawString(font, clip(font, reqText, 246), 532, 362,
                    freeCosts ? D1_EXOTIC_GOLD : (owned ? (rank >= 3 ? D1_EXOTIC_GOLD : D1_UPGRADE_GREEN) : (canPay ? D1_EXOTIC_GOLD : TEXT_SUB)), false);

            String commitLbl = owned ? (bound ? "BOUND" : "BIND [ENT]") : (freeCosts ? "FREE ★" : "UNLOCK");
            drawActionButton(g, "commit", commitLbl, 532, 386, 108, 26,
                    freeCosts && !owned ? D1_EXOTIC_GOLD : D1_PERK_BLUE,
                    owned && !bound, !pending && (owned ? !bound : canPay), mx, my);

            boolean upEnabled = false;
            for (var c : controls) if ("upgrade".equals(c.id)) upEnabled = c.active;
            String upLbl = !owned ? "LOCKED" : (rank >= AbilityTierSystem.MAX_RANK ? "R-III ★" : ("R-" + AbilityTierSystem.rankRoman(rank + 1) + " [U]"));
            drawActionButton(g, "upgrade", upLbl, 644, 386, 84, 26, D1_EXOTIC_GOLD, false, upEnabled, mx, my);
            drawActionButton(g, "clear", "CLR", 732, 386, 50, 26, D1_STAT_LOSS, false, !pending && !installed(s, slot).isEmpty(), mx, my);
        } else {
            g.drawString(font, "Select an ability node to inspect.", 548, 324, TEXT_SUB, false);
        }

        // 5. Solid Black Control Footer (y = 424..450)
        g.fill(0, 424, 800, 450, FOOTER_BLACK);
        int glim = minecraft != null && minecraft.player != null ? PlayerWallet.glimmer(minecraft.player) : 0;
        int mc = minecraft != null && minecraft.player != null ? PlayerWallet.modComponents(minecraft.player) : 0;
        String wallet = freeCosts
                ? "★ FREE COSTS ACTIVE  (0 MOTES • 0 GLIMMER • ALL TIERS OPEN)"
                : String.format("MOTES %d   •   GLIMMER %d   •   MOD COMP %d   •   XP LVL %d",
                s.motes(), glim, mc, s.levels());
        g.drawString(font, wallet, 20, 433, D1_EXOTIC_GOLD, false);
        String keys = "[1-6] Diamond   [Tab] Focus   [Enter] Bind/Unlock   [U] Upgrade   [G] Set A-D   [V] 64x/16x";
        g.drawString(font, keys, 784 - font.width(keys), 433, TEXT_BRIGHT, false);

        drawHoverTooltips(g, s, freeCosts, mx, my);

        g.pose().popPose();
    }

    private void drawDiamondSocket(GuiGraphics g, BinderSnapshot s, int k, int mx, int my) {
        int cx = SOCKET_CX[k], cy = SOCKET_CY[k], r = SOCKET_R[k];
        BinderAbility cur = byId(installed(s, k));
        boolean selSocket = slot == k;
        boolean over = hover("socket" + k, mx, my);
        boolean hasSuper = cur != null && AbilityTierSystem.isSuper(cur);
        int curCol = cur != null
                ? (cur.isWarframe() ? WarframeBinderCatalog.accentColor(cur.id())
                : (hasSuper ? MASTERWORK_SUPER_GOLD : destinyElementColor(cur.element())))
                : D1_PERK_BLUE;

        int outerBorder = (selSocket || over) ? TEXT_BRIGHT : (cur != null ? curCol : 0x66FFFFFF);
        int fill = cur != null
                ? ((0xDF << 24) | blendDark(curCol))
                : (selSocket ? 0xAA1D3042 : 0x99101820);

        if (selSocket) {
            drawFilledDiamond(g, cx, cy, r + 3, 0x00000000, D1_EXOTIC_GOLD);
        }
        drawFilledDiamond(g, cx, cy, r, fill, outerBorder);

        int iconSz = 20;
        if (cur != null) {
            AbilityGlyph.draw(g, cur.id(), cx - iconSz / 2, cy - iconSz / 2, iconSz, 0xFFFFFFFF);
        } else {
            AbilityGlyph.draw(g, "unbound", cx - iconSz / 2, cy - iconSz / 2, iconSz, 0x77B8C4CE);
        }

        String keyBadge = k < 4 ? ("[" + BinderKeys.keyName(k) + "]") : ("P" + (k - 3));
        String rankTag = cur != null ? (" R-" + AbilityTierSystem.rankRoman(s.rankOf(cur.id()))) : "";
        String nm = cur != null ? clip(font, cur.name(), k >= 4 ? 76 : 74) : "Unbound";

        if (k == 1) {
            // Left active diamond: right-align caption to the left of the diamond
            String hdr = keyBadge + rankTag;
            g.pose().pushPose();
            g.pose().translate(cx - r - 6 - font.width(hdr) * 0.74f, cy - 9, 0);
            g.pose().scale(0.74f, 0.74f, 1.0f);
            g.drawString(font, hdr, 0, 0, selSocket ? D1_EXOTIC_GOLD : TEXT_SUB, false);
            g.pose().popPose();
            g.pose().pushPose();
            g.pose().translate(cx - r - 6 - font.width(nm) * 0.80f, cy + 1, 0);
            g.pose().scale(0.80f, 0.80f, 1.0f);
            g.drawString(font, nm, 0, 0, cur != null ? TEXT_BRIGHT : TEXT_SUB, false);
            g.pose().popPose();
        } else {
            int labelX = cx + r + 6;
            String hdr = (k >= 4 ? (SOCKET_TITLES[k] + " ") : "") + keyBadge + rankTag;
            g.pose().pushPose();
            g.pose().translate(labelX, cy - 9, 0);
            g.pose().scale(0.74f, 0.74f, 1.0f);
            g.drawString(font, hdr, 0, 0, selSocket ? D1_EXOTIC_GOLD : TEXT_SUB, false);
            g.pose().popPose();
            g.pose().pushPose();
            g.pose().translate(labelX, cy + 1, 0);
            g.pose().scale(0.80f, 0.80f, 1.0f);
            g.drawString(font, nm, 0, 0, cur != null ? TEXT_BRIGHT : TEXT_SUB, false);
            g.pose().popPose();
        }
    }

    private void renderGuardianPreview(GuiGraphics g, int centerX, int centerY) {
        Player p = minecraft != null ? minecraft.player : null;
        if (p == null) {
            g.drawString(font, "Awaiting Guardian telemetry...", 72, 178, TEXT_SUB, false);
            return;
        }
        int scL = ox + Math.round(22 * scale);
        int scT = oy + Math.round(85 * scale);
        int scR = ox + Math.round(284 * scale);
        int scB = oy + Math.round(256 * scale);
        g.enableScissor(scL, scT, scR, scB);
        float oldBody = p.yBodyRot;
        float oldY = p.getYRot();
        float oldX = p.getXRot();
        float oldHeadO = p.yHeadRotO;
        float oldHead = p.yHeadRot;
        try {
            p.yBodyRot = 180.0f;
            p.setYRot(180.0f);
            p.setXRot(0.0f);
            p.yHeadRot = 180.0f;
            p.yHeadRotO = 180.0f;
            Quaternionf pose = new Quaternionf()
                    .rotateZ((float) Math.PI)
                    .rotateX((float) Math.toRadians(6.0f))
                    .rotateY((float) Math.toRadians(guardianYaw));
            Quaternionf cam = new Quaternionf().rotateX((float) Math.toRadians(6.0f));
            InventoryScreen.renderEntityInInventory(
                    g, centerX, centerY + 46, 68.0f,
                    new Vector3f(0.0f, p.getBbHeight() * 0.52f, 0.0f),
                    pose, cam, p);
        } catch (RuntimeException ex) {
            if (modelError.isEmpty()) {
                modelError = "Guardian model preview unavailable.";
            }
            g.drawString(font, modelError, 58, 178, TEXT_SUB, false);
        } finally {
            p.yBodyRot = oldBody;
            p.setYRot(oldY);
            p.setXRot(oldX);
            p.yHeadRotO = oldHeadO;
            p.yHeadRot = oldHead;
            g.disableScissor();
        }
    }

    private void drawHoverTooltips(GuiGraphics g, BinderSnapshot s, boolean freeCosts, int mx, int my) {
        double vx = (mx - ox) / scale;
        double vy = (my - oy) / scale;
        for (Control c : controls) {
            boolean activeFocus = c.isMouseOver(mx, my) || (inspectFocus && c.isFocused());
            if (!activeFocus) continue;
            if (c.verb != null) {
                StatusType vt = c.verb;
                String kindStr = (vt.isBeneficial() ? "SUBCLASS BUFF" : "ELEMENTAL VERB")
                        + "  •  MAX STACKS x" + vt.maxStacks();
                DestinyUiTextures.drawD1Tooltip(g, font, vt.displayName().toUpperCase(Locale.ROOT),
                        kindStr, vt.argbColor(), vt.summary(),
                        (int) Math.round(vx), (int) Math.round(vy), 14);
                return;
            }
            if (c.ability != null && (c.id.startsWith("socket") || c.id.startsWith("cand_"))) {
                BinderAbility ab = c.ability;
                boolean owned = s.unlocked().contains(ab.id());
                int tier = AbilityTierSystem.tierOf(ab);
                int req = AbilityTierSystem.requiredCareerLevelForUnlock(ab);
                int rk = owned ? s.rankOf(ab.id()) : 1;
                String st = owned
                        ? (title(ab.element()).toUpperCase(Locale.ROOT) + " " + title(ab.category()).toUpperCase(Locale.ROOT)
                        + "  •  TIER " + AbilityTierSystem.tierRoman(tier) + "  •  RANK " + AbilityTierSystem.rankRoman(rk))
                        : (freeCosts ? "FREE UNLOCK ACTIVE" : ("REQUIRES PARACAUSAL LVL " + req));
                int stCol = owned ? D1_UPGRADE_GREEN : ((freeCosts || s.careerLevel() >= req) ? D1_EXOTIC_GOLD : TEXT_SUB);
                DestinyUiTextures.drawD1Tooltip(g, font, ab.name().toUpperCase(Locale.ROOT),
                        st, stCol, ab.description(), (int) Math.round(vx), (int) Math.round(vy), 18);
                return;
            }
        }
    }

    private static void drawVectorLine(GuiGraphics g, int x0, int y0, int x1, int y1, int argb) {
        int steps = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));
        if (steps <= 0) {
            g.fill(x0, y0, x0 + 1, y0 + 1, argb);
            return;
        }
        for (int i = 0; i <= steps; i++) {
            int px = x0 + Math.round((x1 - x0) * (i / (float) steps));
            int py = y0 + Math.round((y1 - y0) * (i / (float) steps));
            g.fill(px, py, px + 1, py + 1, argb);
        }
    }

    private void drawActionButton(GuiGraphics g, String id, String label, int x, int y, int w, int h,
                                  int accentColor, boolean selectedBtn, boolean enabled, int mx, int my) {
        boolean over = hover(id, mx, my);
        int fill = !enabled ? 0x16FFFFFF
                : (selectedBtn ? ((0x68 << 24) | (accentColor & 0x00FFFFFF))
                : (over ? ((0x54 << 24) | (accentColor & 0x00FFFFFF)) : 0x3016222C));
        g.fill(x, y, x + w, y + h, fill);
        g.fill(x, y, x + 3, y + h, enabled ? accentColor : RULE_SOFT);
        drawSharpOutline(g, x, y, w, h, (selectedBtn || over) && enabled ? TEXT_BRIGHT : (enabled ? 0x66FFFFFF : RULE_SOFT));
        String clipped = clip(font, label, w - 8);
        g.drawString(font, clipped, x + (w - font.width(clipped)) / 2, y + (h - 8) / 2,
                enabled ? TEXT_BRIGHT : TEXT_SUB, false);
    }

    private void drawSmallChip(GuiGraphics g, String id, String label, int x, int y, int w, int h,
                               int accent, int mx, int my) {
        boolean over = hover(id, mx, my);
        g.fill(x, y, x + w, y + h, over ? ((0x60 << 24) | (accent & 0x00FFFFFF)) : 0x4414202B);
        g.fill(x, y, x + 2, y + h, accent);
        drawSharpOutline(g, x, y, w, h, over ? TEXT_BRIGHT : 0x55FFFFFF);
        g.pose().pushPose();
        g.pose().translate(x + (w - font.width(label) * 0.72f) / 2f, y + (h - 6) / 2f, 0);
        g.pose().scale(0.72f, 0.72f, 1.0f);
        g.drawString(font, label, 0, 0, TEXT_BRIGHT, false);
        g.pose().popPose();
    }

    private void drawCreativePill(GuiGraphics g, int x, int y, int w, int h, boolean freeOn, int mx, int my) {
        boolean over = hover("creativefree", mx, my);
        int accent = freeOn ? D1_EXOTIC_GOLD : D1_PERK_BLUE;
        g.fill(x, y, x + w, y + h, freeOn ? 0x58483A10 : (over ? 0x55223648 : 0x3014202B));
        g.fill(x, y, x + 3, y + h, accent);
        drawSharpOutline(g, x, y, w, h, over || freeOn ? TEXT_BRIGHT : 0x55FFFFFF);
        String lbl = freeOn ? "★ FREE COSTS: ON" : "COSTS: STANDARD";
        g.pose().pushPose();
        g.pose().translate(x + (w - font.width(lbl) * 0.72f) / 2f, y + (h - 6) / 2f, 0);
        g.pose().scale(0.72f, 0.72f, 1.0f);
        g.drawString(font, lbl, 0, 0, freeOn ? D1_EXOTIC_GOLD : TEXT_BRIGHT, false);
        g.pose().popPose();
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

    @Override
    public void mouseMoved(double x, double y) {
        inspectFocus = false;
        super.mouseMoved(x, y);
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        double vx = (x - ox) / scale;
        double vy = (y - oy) / scale;
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT && vx >= 22 && vx < 284 && vy >= 106 && vy < 256) {
            draggingGuardian = true;
            return true;
        }
        return super.mouseClicked(x, y, button);
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (draggingGuardian && button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            guardianYaw = (guardianYaw - (float) dx * 1.35f) % 360.0f;
            return true;
        }
        return super.mouseDragged(x, y, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) draggingGuardian = false;
        return super.mouseReleased(x, y, button);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        double vx = (x - ox) / scale;
        double vy = (y - oy) / scale;
        if (vx >= 302 && vx < 528 && vy >= 240 && vy < 416 && dy != 0) {
            scrollTray(dy > 0 ? -TRAY_COLS : TRAY_COLS);
            return true;
        }
        return super.mouseScrolled(x, y, dx, dy);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        inspectFocus = true;
        if (key >= GLFW.GLFW_KEY_1 && key <= GLFW.GLFW_KEY_6) {
            selectSocket(key - GLFW.GLFW_KEY_1);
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
            scrollTray(key == GLFW.GLFW_KEY_PAGE_DOWN ? TRAY_PAGE : -TRAY_PAGE);
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }
}
