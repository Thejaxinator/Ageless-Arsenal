package com.jax.destiny2mc.client.ui;

import com.jax.destiny2mc.attachment.PlayerSubclassData;
import com.jax.destiny2mc.binder.client.AbilityGlyph;
import com.jax.destiny2mc.binder.client.BinderKeys;
import com.jax.destiny2mc.client.HudConfig;
import com.jax.destiny2mc.network.UpdateSubclassLoadoutPayload;
import com.jax.destiny2mc.subclass.Alignment;
import com.jax.destiny2mc.subclass.StatDeltas;
import com.jax.destiny2mc.subclass.SubclassClientState;
import com.jax.destiny2mc.subclass.SubclassDefinition;
import com.jax.destiny2mc.subclass.SubclassLoadout;
import com.jax.destiny2mc.subclass.SubclassPerkEntry;
import com.jax.destiny2mc.subclass.SubclassRegistry;
import com.jax.destiny2mc.subclass.SubclassVerbGlossary;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import static com.jax.destiny2mc.client.ui.DestinyUiTextures.*;

/**
 * Full-screen 800x450 Destiny 1 + Destiny 2 Subclass 3.0 & Prismatic Configuration Studio.
 * Built strictly on DestinyUiTextures.drawStudioCanvas800x450 with sharp 0px corners,
 * zero floating hover-flyouts, a scissor-clipped 3D Armored Guardian viewport,
 * Prismatic TRANSCENDENCE socket + 2x6 circular Facets constellation, and embedded Verb Glossary.
 */
@OnlyIn(Dist.CLIENT)
public final class SubclassSelectorScreen extends Screen {
    private enum SocketCategory {
        SUPER("SUPER ABILITY"),
        TRANSCENDENCE("TRANSCENDENT GRENADE"),
        CLASS("CLASS ABILITY"),
        JUMP("MOVEMENT JUMP"),
        MELEE("POWERED MELEE"),
        GRENADE("GRENADE");

        final String header;
        SocketCategory(String header) { this.header = header; }
    }

    private record HitZone(
            int x, int y, int w, int h, boolean circular, int cx, int cy, int r,
            Runnable onClick,
            SubclassPerkEntry inspectedEntry,
            String customTitle,
            String customBadge,
            String customBody
    ) {
        boolean contains(double vx, double vy) {
            if (circular) {
                double dx = vx - cx;
                double dy = vy - cy;
                return (dx * dx + dy * dy) <= (r * r);
            }
            return vx >= x && vx < (x + w) && vy >= y && vy < (y + h);
        }
    }

    private final Screen parent;
    private final List<HitZone> hitZones = new ArrayList<>();
    private SocketCategory selectedSocketCategory = SocketCategory.SUPER;
    private SubclassPerkEntry pinnedEntry = null;

    public SubclassSelectorScreen(Screen parent) {
        super(Component.literal("Subclass Configuration"));
        this.parent = parent;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        if (minecraft != null) {
            minecraft.setScreen(parent);
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {}

    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        Player player = minecraft != null ? minecraft.player : null;
        if (player == null) {
            onClose();
            return;
        }

        PlayerSubclassData data = SubclassClientState.get();
        SubclassDefinition def = data.activeDefinition();
        SubclassLoadout loadout = data.activeLoadout();
        if (!def.isSynthesis() && selectedSocketCategory == SocketCategory.TRANSCENDENCE) {
            selectedSocketCategory = SocketCategory.SUPER;
        }

        float factor = Math.min(width / 800.0f, height / 450.0f);
        float ox = (width - 800.0f * factor) / 2.0f;
        float oy = (height - 450.0f * factor) / 2.0f;
        double vx = (mx - ox) / factor;
        double vy = (my - oy) / factor;

        // Pass 1: 800x450 Studio Canvas Backdrop & Concentric Rings centered behind Guardian + Core Sockets
        g.fillGradient(0, 0, width, height, BG_DEEP, BG_BOTTOM);
        g.pose().pushPose();
        g.pose().translate(ox, oy, 0);
        g.pose().scale(factor, factor, 1.0f);
        drawStudioCanvas800x450(g, 110, 192, def.accentArgb() & 0x00FFFFFF);
        drawGuardianBackdropFrame(g, def, data);
        g.pose().popPose();

        // Pass 2: Scissor-clipped 3D Armored Guardian Viewport in native GUI coordinates
        renderScissoredGuardian(g, player, ox, oy, factor, mx, my);

        // Pass 3: Sharp 0px 800x450 FUI Zones (Header, Sockets, Aspects/Fragments, Inspection Card, Footer)
        hitZones.clear();
        g.pose().pushPose();
        g.pose().translate(ox, oy, 0);
        g.pose().scale(factor, factor, 1.0f);

        drawZone1HeaderBar(g, data, def, loadout, vx, vy);
        drawZone2GuardianStatsOverlay(g, data, def, loadout);
        drawZone3SuperAndAbilities(g, data, def, loadout, vx, vy);
        drawZone4AspectsAndFragments(g, data, def, loadout, vx, vy);

        HitZone hovered = null;
        for (HitZone hz : hitZones) {
            if (hz.contains(vx, vy)) {
                hovered = hz;
                break;
            }
        }
        SubclassPerkEntry inspected = (hovered != null && hovered.inspectedEntry() != null)
                ? hovered.inspectedEntry()
                : (pinnedEntry != null ? pinnedEntry : defaultInspectedEntry(def, loadout));

        drawZone5InspectionCard(g, data, def, loadout, inspected, hovered);
        drawZone6Footer(g, data);

        g.pose().popPose();
    }

    // -------------------------------------------------------------------------
    // Zone 1: Header Bar (Unlocked Subclass Pills, Presets [A..D], Icon Style Pill, Back)
    // -------------------------------------------------------------------------
    private void drawZone1HeaderBar(GuiGraphics g, PlayerSubclassData data, SubclassDefinition activeDef,
                                    SubclassLoadout loadout, double vx, double vy) {
        g.fill(0, 0, 800, 36, 0xCC0A1016);
        g.fill(0, 36, 800, 37, DIVIDER);
        g.fill(0, 0, 800, 2, activeDef.accentArgb());

        int sx = 16;
        for (SubclassDefinition candidate : SubclassRegistry.all()) {
            if (!data.isSubclassUnlocked(candidate.id())) continue; // 7th subclass stays hidden until unlocked
            boolean active = candidate.id().equals(activeDef.id());
            int tabW = 74;
            int tabY = 6;
            int tabH = 24;
            boolean over = vx >= sx && vx < sx + tabW && vy >= tabY && vy < tabY + tabH;

            int accent = candidate.accentArgb();
            int bg = active ? ((0x58 << 24) | (accent & 0x00FFFFFF))
                    : (over ? 0x38FFFFFF : 0x24121A22);
            g.fill(sx, tabY, sx + tabW, tabY + tabH, bg);
            g.fill(sx, tabY + tabH - 2, sx + tabW, tabY + tabH, active ? accent : 0x44FFFFFF);
            drawSharpOutline(g, sx, tabY, tabW, tabH, active ? TEXT_BRIGHT : (over ? 0xAAFFFFFF : 0x40FFFFFF));

            drawTinted(g, subclassEmblem(candidate.elementKey()), sx + 5, tabY + 5, 14, 14, 0xFFFFFFFF);
            String title = candidate.displayName().toUpperCase(Locale.ROOT);
            drawScaledLabel(g, title, sx + 22, tabY + 9, 0.76f, active ? TEXT_BRIGHT : TEXT_SUB);

            final ResourceLocation targetId = candidate.id();
            final SubclassLoadout savedForTarget = data.loadoutFor(targetId);
            hitZones.add(new HitZone(sx, tabY, tabW, tabH, false, 0, 0, 0,
                    () -> sendLoadoutUpdate(targetId, savedForTarget),
                    null,
                    candidate.displayName().toUpperCase(Locale.ROOT) + " SUBCLASS",
                    candidate.alignment().label().toUpperCase(Locale.ROOT) + " ALIGNMENT",
                    candidate.subtitle() + ". Switching active Subclass drains Super and Transcendence meters and starts ability cooldowns."));
            sx += tabW + 4;
        }

        // Presets [A] [B] [C] [D]
        int px = 492;
        drawScaledLabel(g, "PRESETS", px, 15, 0.68f, TEXT_MUTED);
        px += 38;
        for (int i = 0; i < 4; i++) {
            final int presetIdx = i;
            char letter = (char) ('A' + i);
            int bw = 20;
            int by = 8;
            int bh = 20;
            boolean isCur = data.activePreset() == i;
            boolean over = vx >= px && vx < px + bw && vy >= by && vy < by + bh;
            PlayerSubclassData.PresetSlot slotInfo = data.presets().get(i);
            SubclassDefinition slotDef = SubclassRegistry.getOrSolar(slotInfo.subclassId());

            g.fill(px, by, px + bw, by + bh, isCur ? 0x554684B8 : (over ? 0x38FFFFFF : 0x26101820));
            g.fill(px, by, px + bw, by + 2, slotDef.accentArgb());
            drawSharpOutline(g, px, by, bw, bh, isCur ? TEXT_BRIGHT : 0x55FFFFFF);
            g.drawString(font, String.valueOf(letter), px + 7, by + 6, isCur ? TEXT_BRIGHT : TEXT_SUB, false);

            hitZones.add(new HitZone(px, by, bw, bh, false, 0, 0, 0,
                    () -> {
                        if (hasShiftDown()) {
                            PacketDistributor.sendToServer(new UpdateSubclassLoadoutPayload(
                                    UpdateSubclassLoadoutPayload.MODE_SAVE_PRESET, presetIdx,
                                    activeDef.id(), loadout));
                        } else {
                            PacketDistributor.sendToServer(new UpdateSubclassLoadoutPayload(
                                    UpdateSubclassLoadoutPayload.MODE_LOAD_PRESET, presetIdx,
                                    activeDef.id(), loadout));
                        }
                    },
                    null,
                    "LOADOUT PRESET [" + letter + "]",
                    slotDef.displayName().toUpperCase(Locale.ROOT),
                    "Click to equip Preset [" + letter + "]. Hold [SHIFT] + Click to overwrite Preset [" + letter + "] with your current Subclass & sockets."));
            px += bw + 3;
        }

        // Icon Resolution Toggle Pill (64x HD <-> 16x Pixel)
        int pillX = 626;
        boolean overPill = vx >= pillX && vx < pillX + 108 && vy >= 9 && vy < 27;
        drawIconStylePill(g, font, pillX, 9, 108, 18, overPill);
        hitZones.add(new HitZone(pillX, 9, 108, 18, false, 0, 0, 0,
                HudConfig::toggleIconArtStyle, null,
                "ICON ART RESOLUTION", "CLIENT PREFERENCE",
                "Switch Subclass, Perk, and Status HUD icons dynamically between 64x64 Official HD vectors and 16x16 PixelForge sprites."));

        // [ESC] CLOSE Button
        int closeX = 740;
        boolean overClose = vx >= closeX && vx < closeX + 46 && vy >= 9 && vy < 27;
        g.fill(closeX, 9, closeX + 46, 27, overClose ? 0x44FFFFFF : 0x26101820);
        drawSharpOutline(g, closeX, 9, 46, 18, overClose ? TEXT_BRIGHT : 0x55FFFFFF);
        drawScaledLabel(g, "CLOSE", closeX + 11, 15, 0.74f, TEXT_BRIGHT);
        hitZones.add(new HitZone(closeX, 9, 46, 18, false, 0, 0, 0,
                this::onClose, null, null, null, null));
    }

    // -------------------------------------------------------------------------
    // Zone 2: Left 3D Armored Guardian Viewport (x = 16..204, y = 46..414)
    // -------------------------------------------------------------------------
    private void drawGuardianBackdropFrame(GuiGraphics g, SubclassDefinition def, PlayerSubclassData data) {
        int x = 16, y = 46, w = 188, h = 368;
        g.fill(x, y, x + w, y + h, 0x660B1117);
        g.fill(x, y, x + w, y + 2, def.accentArgb());
        drawSharpOutline(g, x, y, w, h, 0x44FFFFFF);
        drawCircleRing(g, x + w / 2, y + 148, 66, (0x44 << 24) | (def.accentArgb() & 0x00FFFFFF), 64);
        drawCircleRing(g, x + w / 2, y + 148, 48, 0x24FFFFFF, 48);
    }

    private void renderScissoredGuardian(GuiGraphics g, Player player, float ox, float oy, float factor, int mx, int my) {
        int sx1 = Math.round(ox + 18f * factor);
        int sy1 = Math.round(oy + 72f * factor);
        int sx2 = Math.round(ox + 202f * factor);
        int sy2 = Math.round(oy + 304f * factor);
        if (sx2 <= sx1 || sy2 <= sy1) return;

        int entityScale = Math.max(18, Math.round(88f * factor));
        g.enableScissor(sx1, sy1, sx2, sy2);
        InventoryScreen.renderEntityInInventoryFollowsMouse(
                g, sx1, sy1, sx2, sy2, entityScale, 0.06f, (float) mx, (float) my, player);
        g.disableScissor();
    }

    private void drawZone2GuardianStatsOverlay(GuiGraphics g, PlayerSubclassData data,
                                               SubclassDefinition def, SubclassLoadout loadout) {
        int x = 16, y = 46, w = 188;
        g.drawString(font, def.displayName().toUpperCase(Locale.ROOT), x + 10, y + 8, TEXT_BRIGHT, false);
        String alignBadge = def.alignment().label().toUpperCase(Locale.ROOT);
        drawScaledLabel(g, alignBadge, x + 10, y + 20, 0.72f, def.alignment().barColor());

        // Bottom Guardian Telemetry Box inside Zone 2 (y = 308..410)
        int infoY = 308;
        g.fill(x + 6, infoY, x + w - 6, 408, 0xAA0A0F14);
        drawSharpOutline(g, x + 6, infoY, w - 12, 100, 0x36FFFFFF);

        // Super Meter
        boolean supFull = data.superEnergy() >= 1000;
        drawScaledLabel(g, "SUPER [" + BinderKeys.superKeyName() + "]", x + 12, infoY + 7, 0.72f,
                supFull ? 0xFFF5DC56 : TEXT_SUB);
        String supPct = (data.superEnergy() / 10) + "%";
        drawScaledLabel(g, supPct, x + w - 34, infoY + 7, 0.72f, supFull ? 0xFFF5DC56 : TEXT_BRIGHT);
        g.fill(x + 12, infoY + 16, x + w - 12, infoY + 21, 0xFF18222C);
        int supFill = Math.round((w - 24) * (data.superEnergy() / 1000.0f));
        if (supFill > 0) {
            g.fill(x + 12, infoY + 16, x + 12 + supFill, infoY + 21, supFull ? 0xFFF5DC56 : def.accentArgb());
        }

        // Prismatic Dual Meter OR Effective Cooldown Readouts
        int rowY = infoY + 27;
        if (def.isSynthesis()) {
            drawScaledLabel(g, "LIGHT / DARKNESS [" + BinderKeys.transcendKeyName() + "]", x + 12, rowY, 0.68f, 0xFFE582B2);
            int barW = (w - 28) / 2;
            g.fill(x + 12, rowY + 8, x + 12 + barW, rowY + 12, 0xFF18222C);
            g.fill(x + 12, rowY + 8, x + 12 + Math.round(barW * (data.lightTranscendence() / 1000f)), rowY + 12, 0xFF77D4FC);
            int rx = x + 16 + barW;
            g.fill(rx, rowY + 8, rx + barW, rowY + 12, 0xFF18222C);
            g.fill(rx, rowY + 8, rx + Math.round(barW * (data.darkTranscendence() / 1000f)), rowY + 12, 0xFFD9822B);
            rowY += 18;
        }

        StatDeltas totals = def.computeTotalDeltas(loadout);
        SubclassPerkEntry grn = SubclassDefinition.findInPool(def.grenades(), loadout.grenadeId());
        SubclassPerkEntry mel = SubclassDefinition.findInPool(def.melees(), loadout.meleeId());
        SubclassPerkEntry cls = SubclassDefinition.findInPool(def.classAbilities(), loadout.classAbilityId());
        float gSec = ((grn != null ? grn.baseCooldownTicks() : 400) * totals.grenadeCooldownMultiplier()) / 20.0f;
        float mSec = ((mel != null ? mel.baseCooldownTicks() : 300) * totals.meleeCooldownMultiplier()) / 20.0f;
        float cSec = ((cls != null ? cls.baseCooldownTicks() : 480) * totals.classCooldownMultiplier()) / 20.0f;

        drawStatSummaryLine(g, "GRENADE [" + BinderKeys.grenadeKeyName() + "]", String.format(Locale.ROOT, "%.1fs", gSec),
                totals.discipline(), x + 12, rowY, w - 24);
        drawStatSummaryLine(g, "MELEE [" + BinderKeys.meleeKeyName() + "]", String.format(Locale.ROOT, "%.1fs", mSec),
                totals.strength(), x + 12, rowY + 13, w - 24);
        drawStatSummaryLine(g, "CLASS [" + BinderKeys.classKeyName() + "]", String.format(Locale.ROOT, "%.1fs", cSec),
                totals.recovery(), x + 12, rowY + 26, w - 24);
        if (!def.isSynthesis()) {
            int drPct = Math.round(totals.damageResistanceBonus() * 100f);
            drawStatSummaryLine(g, "RESILIENCE DR", (drPct >= 0 ? "+" : "") + drPct + "%",
                    totals.resilience(), x + 12, rowY + 39, w - 24);
        }
    }

    private void drawStatSummaryLine(GuiGraphics g, String label, String val, int delta, int x, int y, int w) {
        drawScaledLabel(g, label, x, y, 0.68f, TEXT_MUTED);
        int col = delta > 0 ? D1_UPGRADE_GREEN : (delta < 0 ? D1_STAT_LOSS : TEXT_BRIGHT);
        String full = val + (delta != 0 ? (" (" + (delta > 0 ? "+" : "") + delta + ")") : "");
        int fw = Math.round(font.width(full) * 0.68f);
        drawScaledLabel(g, full, x + w - fw, y, 0.68f, col);
    }

    // -------------------------------------------------------------------------
    // Zone 3: Upper-Center Super, Prismatic TRANSCENDENCE Socket & 4 Ability Sockets (x = 214..538, y = 46..220)
    // -------------------------------------------------------------------------
    private void drawZone3SuperAndAbilities(GuiGraphics g, PlayerSubclassData data, SubclassDefinition def,
                                            SubclassLoadout loadout, double vx, double vy) {
        int x = 214, y = 46, w = 324, h = 172;
        g.fill(x, y, x + w, y + h, 0x660B1117);
        drawSharpOutline(g, x, y, w, h, 0x36FFFFFF);
        drawScaledLabel(g, "SUPER & ABILITIES", x + 10, y + 7, 0.74f, TEXT_MUTED);
        g.fill(x + 10, y + 17, x + w - 10, y + 18, RULE_SOFT);

        // Super 45-degree Diamond Socket (cx = 258, cy = 78, r = 24)
        SubclassPerkEntry equippedSuper = SubclassDefinition.findInPool(def.supers(), loadout.superId());
        int supCx = 258;
        int supCy = def.isSynthesis() ? 74 : 88;
        int supR = 23;
        boolean supSelected = selectedSocketCategory == SocketCategory.SUPER;
        boolean overSup = Math.abs(vx - supCx) + Math.abs(vy - supCy) <= supR;
        int supBorder = supSelected ? 0xFFF5DC56 : (overSup ? TEXT_BRIGHT : def.accentArgb());
        drawFilledDiamond(g, supCx, supCy, supR, 0xDD101822, supBorder);
        drawFilledDiamond(g, supCx, supCy, supR - 3, ((0x55 << 24) | (def.accentArgb() & 0x00FFFFFF)), 0);
        if (equippedSuper != null) {
            AbilityGlyph.draw(g, equippedSuper.iconKey(), supCx - 12, supCy - 12, 24, 0xFFFFFFFF);
        }
        drawScaledLabel(g, "SUPER", supCx - 11, supCy + supR + 3, 0.66f, supSelected ? 0xFFF5DC56 : TEXT_SUB);
        hitZones.add(new HitZone(supCx - supR, supCy - supR, supR * 2, supR * 2, false, 0, 0, 0,
                () -> {
                    selectedSocketCategory = SocketCategory.SUPER;
                    pinnedEntry = equippedSuper;
                }, equippedSuper, null, null, null));

        // Prismatic Exclusive TRANSCENDENCE Grenade Socket (below Super diamond when Synthesis)
        if (def.isSynthesis() && !def.transcendentGrenades().isEmpty()) {
            SubclassPerkEntry eqTrans = SubclassDefinition.findInPool(def.transcendentGrenades(), loadout.transcendentGrenadeId());
            int tx = 238, ty = 112, ts = 40;
            boolean tSel = selectedSocketCategory == SocketCategory.TRANSCENDENCE;
            boolean overT = vx >= tx && vx < tx + ts && vy >= ty && vy < ty + ts;
            g.fill(tx, ty, tx + ts, ty + ts, tSel ? 0x55E582B2 : 0xCC121822);
            g.fill(tx, ty, tx + ts, ty + 2, 0xFFE582B2);
            drawSharpOutline(g, tx, ty, ts, ts, tSel ? TEXT_BRIGHT : (overT ? 0xFFE582B2 : 0x88E582B2));
            if (eqTrans != null) {
                AbilityGlyph.draw(g, eqTrans.iconKey(), tx + 8, ty + 6, 24, 0xFFFFFFFF);
            }
            drawScaledLabel(g, "TRANSCENDENCE", tx - 5, ty + ts + 2, 0.58f, tSel ? 0xFFE582B2 : TEXT_MUTED);
            hitZones.add(new HitZone(tx, ty, ts, ts, false, 0, 0, 0,
                    () -> {
                        selectedSocketCategory = SocketCategory.TRANSCENDENCE;
                        pinnedEntry = eqTrans;
                    }, eqTrans, null, null, null));
        }

        // 4 Primary Ability Sockets: CLASS [V], JUMP [SPACE], MELEE [C], GRENADE [X]
        SocketCategory[] cats = {SocketCategory.CLASS, SocketCategory.JUMP, SocketCategory.MELEE, SocketCategory.GRENADE};
        String[] shortNames = {"CLASS", "JUMP", "MELEE", "GRENADE"};
        SubclassPerkEntry[] equippedEntries = {
                SubclassDefinition.findInPool(def.classAbilities(), loadout.classAbilityId()),
                SubclassDefinition.findInPool(def.jumps(), loadout.jumpId()),
                SubclassDefinition.findInPool(def.melees(), loadout.meleeId()),
                SubclassDefinition.findInPool(def.grenades(), loadout.grenadeId())
        };

        int sockStartX = 310;
        int sockY = 72;
        int sockSize = 38;
        int sockGap = 16;
        for (int i = 0; i < 4; i++) {
            int sx = sockStartX + i * (sockSize + sockGap);
            SocketCategory cat = cats[i];
            SubclassPerkEntry eq = equippedEntries[i];
            boolean sel = selectedSocketCategory == cat;
            boolean over = vx >= sx && vx < sx + sockSize && vy >= sockY && vy < sockY + sockSize;

            int elemCol = eq != null ? elementAccent(eq.element(), def.accentArgb()) : def.accentArgb();
            g.fill(sx, sockY, sx + sockSize, sockY + sockSize, sel ? ((0x50 << 24) | (elemCol & 0x00FFFFFF)) : 0xCC111922);
            g.fill(sx, sockY, sx + sockSize, sockY + 2, elemCol);
            drawSharpOutline(g, sx, sockY, sockSize, sockSize, sel ? TEXT_BRIGHT : (over ? 0xCCFFFFFF : 0x55FFFFFF));
            if (eq != null) {
                AbilityGlyph.draw(g, eq.iconKey(), sx + 7, sockY + 7, 24, 0xFFFFFFFF);
            }
            int lblW = Math.round(font.width(shortNames[i]) * 0.64f);
            drawScaledLabel(g, shortNames[i], sx + (sockSize - lblW) / 2, sockY + sockSize + 4, 0.64f, sel ? TEXT_BRIGHT : TEXT_MUTED);

            hitZones.add(new HitZone(sx, sockY, sockSize, sockSize, false, 0, 0, 0,
                    () -> {
                        selectedSocketCategory = cat;
                        pinnedEntry = eq;
                    }, eq, null, null, null));
        }

        // Active Socket Option Strip (y = 148..212) — direct 1-click selection, zero floating flyout popups!
        int stripX = 304;
        int stripY = 142;
        g.fill(stripX, stripY, x + w - 10, y + h - 8, 0x99090E13);
        drawSharpOutline(g, stripX, stripY, (x + w - 10) - stripX, (y + h - 8) - stripY, 0x30FFFFFF);
        drawScaledLabel(g, "SELECT " + selectedSocketCategory.header + ":", stripX + 6, stripY + 5, 0.66f, def.accentArgb());

        List<SubclassPerkEntry> pool = switch (selectedSocketCategory) {
            case SUPER -> def.supers();
            case TRANSCENDENCE -> def.transcendentGrenades();
            case CLASS -> def.classAbilities();
            case JUMP -> def.jumps();
            case MELEE -> def.melees();
            case GRENADE -> def.grenades();
        };
        ResourceLocation equippedId = switch (selectedSocketCategory) {
            case SUPER -> loadout.superId();
            case TRANSCENDENCE -> loadout.transcendentGrenadeId();
            case CLASS -> loadout.classAbilityId();
            case JUMP -> loadout.jumpId();
            case MELEE -> loadout.meleeId();
            case GRENADE -> loadout.grenadeId();
        };

        int optX = stripX + 8;
        int optY = stripY + 18;
        int optS = 32;
        for (SubclassPerkEntry opt : pool) {
            boolean isEq = opt.id().equals(equippedId);
            boolean over = vx >= optX && vx < optX + optS && vy >= optY && vy < optY + optS;
            int eCol = elementAccent(opt.element(), def.accentArgb());

            g.fill(optX, optY, optX + optS, optY + optS,
                    isEq ? ((0x66 << 24) | (eCol & 0x00FFFFFF)) : (over ? 0x38FFFFFF : 0xCC121A23));
            g.fill(optX, optY + optS - 2, optX + optS, optY + optS, isEq ? 0xFFF5DC56 : eCol);
            drawSharpOutline(g, optX, optY, optS, optS, isEq ? 0xFFF5DC56 : (over ? TEXT_BRIGHT : 0x48FFFFFF));
            AbilityGlyph.draw(g, opt.iconKey(), optX + 6, optY + 5, 20, 0xFFFFFFFF);

            hitZones.add(new HitZone(optX, optY, optS, optS, false, 0, 0, 0,
                    () -> equipSocketOption(def, loadout, selectedSocketCategory, opt.id()),
                    opt, null, null, null));
            optX += optS + 5;
        }
    }

    // -------------------------------------------------------------------------
    // Zone 4: Lower-Center Aspects & Fragments Matrix (x = 214..538, y = 226..414)
    // Includes 2x6 Circular Constellation Grid for Prismatic's 12 Exclusive Facets!
    // -------------------------------------------------------------------------
    private void drawZone4AspectsAndFragments(GuiGraphics g, PlayerSubclassData data, SubclassDefinition def,
                                              SubclassLoadout loadout, double vx, double vy) {
        int x = 214, y = 226, w = 324, h = 188;
        g.fill(x, y, x + w, y + h, 0x660B1117);
        drawSharpOutline(g, x, y, w, h, 0x36FFFFFF);

        int fragCap = def.computeFragmentSlotCap(loadout.aspects());
        drawScaledLabel(g, "ASPECTS (" + loadout.aspects().size() + " / 2)", x + 10, y + 7, 0.74f, TEXT_BRIGHT);
        String capText = "FRAGMENT SLOTS: " + loadout.fragments().size() + " / " + fragCap;
        int capW = Math.round(font.width(capText) * 0.72f);
        drawScaledLabel(g, capText, x + w - 10 - capW, y + 7, 0.72f,
                loadout.fragments().size() >= fragCap && fragCap > 0 ? D1_UPGRADE_GREEN : TEXT_SUB);
        g.fill(x + 10, y + 17, x + w - 10, y + 18, RULE_SOFT);

        // Equipped Aspect Sockets (2 slots on left) + Aspect Pool (on right)
        int eqAspX = x + 10;
        int aspY = y + 23;
        for (int slot = 0; slot < 2; slot++) {
            ResourceLocation aid = slot < loadout.aspects().size() ? loadout.aspects().get(slot) : null;
            SubclassPerkEntry asp = aid != null ? SubclassDefinition.findInPool(def.aspects(), aid) : null;
            int sx = eqAspX + slot * 40;
            boolean over = vx >= sx && vx < sx + 34 && vy >= aspY && vy < aspY + 34;
            int col = asp != null ? elementAccent(asp.element(), def.accentArgb()) : 0x44FFFFFF;
            g.fill(sx, aspY, sx + 34, aspY + 34, asp != null ? ((0x48 << 24) | (col & 0x00FFFFFF)) : 0x880D131A);
            drawSharpOutline(g, sx, aspY, 34, 34, asp != null ? TEXT_BRIGHT : (over ? 0x88FFFFFF : 0x38FFFFFF));
            if (asp != null) {
                AbilityGlyph.draw(g, asp.iconKey(), sx + 7, aspY + 5, 20, 0xFFFFFFFF);
                // Draw 2 or 3 Fragment slot diamond pips at bottom of Aspect card
                int pips = asp.fragmentSlots();
                int pipStart = sx + 17 - ((pips - 1) * 4);
                for (int p = 0; p < pips; p++) {
                    drawFilledDiamond(g, pipStart + p * 8, aspY + 29, 2, 0xFFF5DC56, 0);
                }
                final ResourceLocation removeId = asp.id();
                hitZones.add(new HitZone(sx, aspY, 34, 34, false, 0, 0, 0,
                        () -> toggleAspect(def, loadout, removeId), asp, null, null, null));
            }
        }

        // Divider between Equipped Aspects and Aspect Pool
        g.fill(x + 94, aspY + 2, x + 95, aspY + 32, DIVIDER);

        int poolAspX = x + 103;
        for (SubclassPerkEntry asp : def.aspects()) {
            boolean equipped = loadout.aspects().contains(asp.id());
            boolean over = vx >= poolAspX && vx < poolAspX + 32 && vy >= aspY + 1 && vy < aspY + 33;
            int eCol = elementAccent(asp.element(), def.accentArgb());
            g.fill(poolAspX, aspY + 1, poolAspX + 32, aspY + 33,
                    equipped ? ((0x64 << 24) | (eCol & 0x00FFFFFF)) : (over ? 0x34FFFFFF : 0xAA101720));
            g.fill(poolAspX, aspY + 1, poolAspX + 32, aspY + 3, eCol);
            drawSharpOutline(g, poolAspX, aspY + 1, 32, 32, equipped ? 0xFFF5DC56 : (over ? TEXT_BRIGHT : 0x44FFFFFF));
            AbilityGlyph.draw(g, asp.iconKey(), poolAspX + 6, aspY + 6, 20, 0xFFFFFFFF);

            String slotNum = "+" + asp.fragmentSlots();
            drawScaledLabel(g, slotNum, poolAspX + 20, aspY + 24, 0.58f, 0xFFF5DC56);

            hitZones.add(new HitZone(poolAspX, aspY + 1, 32, 32, false, 0, 0, 0,
                    () -> toggleAspect(def, loadout, asp.id()), asp, null, null, null));
            poolAspX += 36;
        }

        // Fragments Section (y = 292..410)
        int fragHeaderY = y + 66;
        g.fill(x + 10, fragHeaderY - 3, x + w - 10, fragHeaderY - 2, RULE_SOFT);
        drawScaledLabel(g, def.isSynthesis() ? "PRISMATIC FACETS (2x6 CONSTELLATION)" : "FRAGMENTS (MAX 5 • ASPECT-CAPPED)",
                x + 10, fragHeaderY + 2, 0.72f, def.isSynthesis() ? 0xFFE582B2 : TEXT_BRIGHT);

        // 5 Equipped Fragment Slots Row (y = 304..332)
        int eqFragY = fragHeaderY + 13;
        for (int s = 0; s < 5; s++) {
            int fx = x + 10 + s * 32;
            boolean unlockedSlot = s < fragCap;
            ResourceLocation fid = (unlockedSlot && s < loadout.fragments().size()) ? loadout.fragments().get(s) : null;
            SubclassPerkEntry fEntry = fid != null ? SubclassDefinition.findInPool(def.fragments(), fid) : null;

            int bg = !unlockedSlot ? 0x5506090C : (fEntry != null ? 0x66304659 : 0x990E151D);
            int border = !unlockedSlot ? 0x22FFFFFF : (fEntry != null ? def.accentArgb() : 0x48FFFFFF);
            g.fill(fx, eqFragY, fx + 26, eqFragY + 26, bg);
            drawSharpOutline(g, fx, eqFragY, 26, 26, border);

            if (!unlockedSlot) {
                drawScaledLabel(g, "X", fx + 10, eqFragY + 9, 0.72f, 0x44FFFFFF);
            } else if (fEntry != null) {
                AbilityGlyph.draw(g, fEntry.iconKey(), fx + 4, eqFragY + 4, 18, 0xFFFFFFFF);
                final ResourceLocation remFid = fEntry.id();
                hitZones.add(new HitZone(fx, eqFragY, 26, 26, false, 0, 0, 0,
                        () -> toggleFragment(def, loadout, remFid), fEntry, null, null, null));
            }
        }

        // Selectable Fragment Pool:
        // - Prismatic renders a 2x6 circular constellation grid of all 12 exclusive Facets!
        // - Mono-element subclasses render a crisp sharp-bordered horizontal row of 6 Fragments!
        if (def.isSynthesis()) {
            int startCx = x + 36;
            int startCy = eqFragY + 44;
            int stepX = 48;
            int stepY = 32;
            int r = 13;
            List<SubclassPerkEntry> facets = def.fragments();
            for (int i = 0; i < facets.size(); i++) {
                SubclassPerkEntry facet = facets.get(i);
                int col = i % 6;
                int row = i / 6;
                int cx = startCx + col * stepX;
                int cy = startCy + row * stepY;

                // Connect constellation hairlines between adjacent Facet nodes
                if (col < 5 && (i + 1) < facets.size()) {
                    g.fill(cx + r, cy, cx + stepX - r, cy + 1, 0x26E582B2);
                }
                if (row == 0 && (i + 6) < facets.size()) {
                    g.fill(cx, cy + r, cx + 1, cy + stepY - r, 0x26E582B2);
                }

                boolean equipped = loadout.fragments().contains(facet.id());
                double dx = vx - cx, dy = vy - cy;
                boolean over = (dx * dx + dy * dy) <= (r * r);

                drawFilledCircle(g, cx, cy, r, equipped ? 0x88E582B2 : (over ? 0x44FFFFFF : 0xCC101720));
                drawCircleRing(g, cx, cy, r, equipped ? 0xFFF5DC56 : (over ? TEXT_BRIGHT : 0x88E582B2), 36);
                AbilityGlyph.draw(g, facet.iconKey(), cx - 8, cy - 8, 16, 0xFFFFFFFF);

                hitZones.add(new HitZone(0, 0, 0, 0, true, cx, cy, r,
                        () -> toggleFragment(def, loadout, facet.id()), facet, null, null, null));
            }
        } else {
            int fx = x + 10;
            int fy = eqFragY + 38;
            int fs = 34;
            for (SubclassPerkEntry frag : def.fragments()) {
                boolean equipped = loadout.fragments().contains(frag.id());
                boolean over = vx >= fx && vx < fx + fs && vy >= fy && vy < fy + fs;
                g.fill(fx, fy, fx + fs, fy + fs,
                        equipped ? ((0x62 << 24) | (def.accentArgb() & 0x00FFFFFF)) : (over ? 0x34FFFFFF : 0xCC101720));
                g.fill(fx, fy + fs - 2, fx + fs, fy + fs, equipped ? 0xFFF5DC56 : def.accentArgb());
                drawSharpOutline(g, fx, fy, fs, fs, equipped ? 0xFFF5DC56 : (over ? TEXT_BRIGHT : 0x48FFFFFF));
                AbilityGlyph.draw(g, frag.iconKey(), fx + 7, fy + 6, 20, 0xFFFFFFFF);

                hitZones.add(new HitZone(fx, fy, fs, fs, false, 0, 0, 0,
                        () -> toggleFragment(def, loadout, frag.id()), frag, null, null, null));
                fx += fs + 8;
            }
        }
    }

    // -------------------------------------------------------------------------
    // Zone 5: Fixed Right-Hand D1/D2 Inspection Card, Stat Delta Bars & Verb Glossary (x = 548..784, y = 46..414)
    // -------------------------------------------------------------------------
    private void drawZone5InspectionCard(GuiGraphics g, PlayerSubclassData data, SubclassDefinition def,
                                         SubclassLoadout loadout, SubclassPerkEntry entry, HitZone hoveredCustom) {
        int x = 548, y = 46, w = 236, h = 368;
        g.fill(x, y, x + w, y + h, TOOLTIP_BODY);
        g.fill(x, y, x + w, y + 36, TOOLTIP_HEADER);

        int accent = entry != null ? elementAccent(entry.element(), def.accentArgb()) : def.accentArgb();
        g.fill(x, y, x + w, y + 2, accent);
        g.fill(x, y + 36, x + w, y + 37, DIVIDER);
        drawSharpOutline(g, x, y, w, h, 0x55FFFFFF);

        if (hoveredCustom != null && hoveredCustom.inspectedEntry() == null && hoveredCustom.customTitle() != null) {
            g.drawString(font, hoveredCustom.customTitle(), x + 10, y + 8, TEXT_BRIGHT, false);
            drawScaledLabel(g, hoveredCustom.customBadge() == null ? "" : hoveredCustom.customBadge(),
                    x + 10, y + 22, 0.72f, accent);
            int ly = y + 46;
            for (FormattedCharSequence line : font.split(Component.literal(hoveredCustom.customBody()), w - 20)) {
                g.drawString(font, line, x + 10, ly, TEXT_SUB, false);
                ly += 11;
            }
            return;
        }

        if (entry == null) return;

        AbilityGlyph.draw(g, entry.iconKey(), x + 8, y + 7, 22, 0xFFFFFFFF);
        String title = entry.name().toUpperCase(Locale.ROOT);
        drawScaledLabel(g, title, x + 35, y + 8, 0.86f, TEXT_BRIGHT);

        String catBadge = entry.element().toUpperCase(Locale.ROOT) + " " + entry.category().replace('_', ' ').toUpperCase(Locale.ROOT);
        if (entry.fragmentSlots() > 0) {
            catBadge += "  •  " + entry.fragmentSlots() + " FRAGMENT SLOTS";
        } else if (entry.baseCooldownTicks() > 0) {
            catBadge += "  •  " + (entry.baseCooldownTicks() / 20) + "S BASE CD";
        }
        drawScaledLabel(g, catBadge, x + 35, y + 21, 0.66f, accent);

        int cursorY = y + 44;
        if (entry.triggerHint() != null && !entry.triggerHint().isBlank()) {
            g.fill(x + 8, cursorY, x + w - 8, cursorY + 14, 0x334684B8);
            g.fill(x + 8, cursorY, x + 10, cursorY + 14, accent);
            drawScaledLabel(g, "INPUT: " + entry.triggerHint(), x + 14, cursorY + 4, 0.68f, TEXT_BRIGHT);
            cursorY += 20;
        }

        for (FormattedCharSequence line : font.split(Component.literal(entry.description()), w - 18)) {
            g.drawString(font, line, x + 9, cursorY, 0xFFDCE4EC, false);
            cursorY += 11;
        }

        // Fragment Stat & Cooldown Delta Bars (#68B868 gain / #D9534F penalty)
        List<StatDeltas.StatRow> statRows = entry.statDeltas().nonZeroRows();
        if (!statRows.isEmpty()) {
            cursorY += 6;
            g.fill(x + 8, cursorY, x + w - 8, cursorY + 1, RULE_SOFT);
            cursorY += 5;
            drawScaledLabel(g, "STAT & COOLDOWN DELTAS", x + 9, cursorY, 0.66f, TEXT_MUTED);
            cursorY += 10;

            for (StatDeltas.StatRow row : statRows) {
                boolean pos = row.delta() > 0;
                int barCol = pos ? D1_UPGRADE_GREEN : D1_STAT_LOSS;
                drawScaledLabel(g, row.label(), x + 9, cursorY + 1, 0.68f, TEXT_SUB);
                String dTxt = (pos ? "+" : "") + row.delta();
                drawScaledLabel(g, dTxt, x + w - 30, cursorY + 1, 0.72f, barCol);

                int trackX = x + 118;
                int trackW = 78;
                int midX = trackX + trackW / 2;
                g.fill(trackX, cursorY + 2, trackX + trackW, cursorY + 7, 0xFF10151B);
                g.fill(midX, cursorY + 1, midX + 1, cursorY + 8, 0x66FFFFFF);
                int span = Math.clamp(Math.round((Math.abs(row.delta()) / 20.0f) * (trackW / 2.0f)), 2, trackW / 2);
                if (pos) {
                    g.fill(midX + 1, cursorY + 2, midX + 1 + span, cursorY + 7, barCol);
                } else {
                    g.fill(midX - span, cursorY + 2, midX, cursorY + 7, barCol);
                }
                cursorY += 12;
            }
        }

        // Embedded Subclass 3.0 Verb Glossary
        List<SubclassVerbGlossary.VerbEntry> verbs = SubclassVerbGlossary.resolveFor(entry);
        if (!verbs.isEmpty()) {
            int glossaryY = Math.max(cursorY + 6, y + h - 8 - verbs.size() * 40 - 12);
            if (glossaryY + 34 < y + h) {
                g.fill(x + 8, glossaryY, x + w - 8, glossaryY + 1, DIVIDER);
                glossaryY += 4;
                drawScaledLabel(g, "SUBCLASS VERB GLOSSARY", x + 9, glossaryY, 0.64f, TEXT_MUTED);
                glossaryY += 9;

                for (SubclassVerbGlossary.VerbEntry v : verbs) {
                    if (glossaryY + 28 > y + h - 4) break;
                    g.fill(x + 8, glossaryY, x + w - 8, glossaryY + 33, 0x880B1015);
                    g.fill(x + 8, glossaryY, x + 10, glossaryY + 33, v.argbColor());
                    drawScaledLabel(g, v.title(), x + 14, glossaryY + 3, 0.70f, v.argbColor());

                    int vLineY = glossaryY + 12;
                    for (FormattedCharSequence vl : font.split(Component.literal(v.definition()), (int) ((w - 26) / 0.68f))) {
                        if (vLineY > glossaryY + 26) break;
                        g.pose().pushPose();
                        g.pose().translate(x + 14, vLineY, 0);
                        g.pose().scale(0.68f, 0.68f, 1.0f);
                        g.drawString(font, vl, 0, 0, TEXT_SUB, false);
                        g.pose().popPose();
                        vLineY += 7;
                    }
                    glossaryY += 36;
                }
            }
        }
    }

    // -------------------------------------------------------------------------
    // Zone 6: Pure Black Footer Control Bar (y = 422..450)
    // -------------------------------------------------------------------------
    private void drawZone6Footer(GuiGraphics g, PlayerSubclassData data) {
        g.fill(0, 422, 800, 450, FOOTER_BLACK);
        g.fill(0, 422, 800, 423, DIVIDER);

        String notice = SubclassClientState.activeNotice();
        if (data.isMidSuper() || data.isTranscendent()) {
            drawScaledLabel(g, "COMBAT LOCKOUT: Cannot swap Subclass or sockets while Super or Transcendence is active.",
                    16, 433, 0.78f, D1_STAT_LOSS);
            return;
        }
        if (!notice.isEmpty()) {
            drawScaledLabel(g, notice, 16, 433, 0.78f, D1_UPGRADE_GREEN);
            return;
        }
        String controls = "[LMB] Equip / Toggle   [SHIFT+LMB] Save Preset A-D   ["
                + BinderKeys.superKeyName() + "] Super   ["
                + BinderKeys.grenadeKeyName() + "] Tap/Hold Grenade   ["
                + BinderKeys.meleeKeyName() + "] Melee   ["
                + BinderKeys.classKeyName() + "] Class   ["
                + BinderKeys.transcendKeyName() + "] Transcend   [ESC] Dismiss";
        drawScaledLabel(g, controls, 16, 433, 0.74f, TEXT_SUB);
    }

    // -------------------------------------------------------------------------
    // Input & Packet Dispatch Helpers
    // -------------------------------------------------------------------------
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            float factor = Math.min(width / 800.0f, height / 450.0f);
            float ox = (width - 800.0f * factor) / 2.0f;
            float oy = (height - 450.0f * factor) / 2.0f;
            double vx = (mouseX - ox) / factor;
            double vy = (mouseY - oy) / factor;

            for (HitZone hz : hitZones) {
                if (hz.contains(vx, vy)) {
                    if (hz.inspectedEntry() != null) {
                        pinnedEntry = hz.inspectedEntry();
                    }
                    if (hz.onClick() != null) {
                        hz.onClick().run();
                    }
                    return true;
                }
            }
        } else if (button == 1) {
            onClose();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE || (minecraft != null && minecraft.options.keyInventory.matches(keyCode, scanCode))) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void equipSocketOption(SubclassDefinition def, SubclassLoadout cur, SocketCategory cat, ResourceLocation id) {
        SubclassLoadout next = switch (cat) {
            case SUPER -> new SubclassLoadout(id, cur.classAbilityId(), cur.jumpId(), cur.meleeId(), cur.grenadeId(), cur.transcendentGrenadeId(), cur.aspects(), cur.fragments());
            case TRANSCENDENCE -> new SubclassLoadout(cur.superId(), cur.classAbilityId(), cur.jumpId(), cur.meleeId(), cur.grenadeId(), id, cur.aspects(), cur.fragments());
            case CLASS -> new SubclassLoadout(cur.superId(), id, cur.jumpId(), cur.meleeId(), cur.grenadeId(), cur.transcendentGrenadeId(), cur.aspects(), cur.fragments());
            case JUMP -> new SubclassLoadout(cur.superId(), cur.classAbilityId(), id, cur.meleeId(), cur.grenadeId(), cur.transcendentGrenadeId(), cur.aspects(), cur.fragments());
            case MELEE -> new SubclassLoadout(cur.superId(), cur.classAbilityId(), cur.jumpId(), id, cur.grenadeId(), cur.transcendentGrenadeId(), cur.aspects(), cur.fragments());
            case GRENADE -> new SubclassLoadout(cur.superId(), cur.classAbilityId(), cur.jumpId(), cur.meleeId(), id, cur.transcendentGrenadeId(), cur.aspects(), cur.fragments());
        };
        sendLoadoutUpdate(def.id(), next);
    }

    private void toggleAspect(SubclassDefinition def, SubclassLoadout cur, ResourceLocation aspectId) {
        List<ResourceLocation> nextAspects = new ArrayList<>(cur.aspects());
        if (nextAspects.contains(aspectId)) {
            if (nextAspects.size() <= 1) {
                SubclassClientState.pushLocalNotice("At least 1 Aspect must remain equipped.");
                return;
            }
            nextAspects.remove(aspectId);
        } else {
            if (nextAspects.size() >= 2) {
                nextAspects.set(1, aspectId);
            } else {
                nextAspects.add(aspectId);
            }
        }
        int newCap = def.computeFragmentSlotCap(nextAspects);
        List<ResourceLocation> trimmedFrags = cur.fragments().size() > newCap
                ? cur.fragments().subList(0, newCap)
                : cur.fragments();
        SubclassLoadout next = new SubclassLoadout(
                cur.superId(), cur.classAbilityId(), cur.jumpId(), cur.meleeId(), cur.grenadeId(),
                cur.transcendentGrenadeId(), nextAspects, trimmedFrags);
        sendLoadoutUpdate(def.id(), next);
    }

    private void toggleFragment(SubclassDefinition def, SubclassLoadout cur, ResourceLocation fragId) {
        int cap = def.computeFragmentSlotCap(cur.aspects());
        List<ResourceLocation> nextFrags = new ArrayList<>(cur.fragments());
        if (nextFrags.contains(fragId)) {
            nextFrags.remove(fragId);
        } else {
            if (cap <= 0) {
                SubclassClientState.pushLocalNotice("Equip an Aspect to unlock Fragment slots.");
                return;
            }
            if (nextFrags.size() >= cap) {
                SubclassClientState.pushLocalNotice("Fragment capacity (" + cap + ") reached — unequip a Fragment first.");
                return;
            }
            nextFrags.add(fragId);
        }
        SubclassLoadout next = new SubclassLoadout(
                cur.superId(), cur.classAbilityId(), cur.jumpId(), cur.meleeId(), cur.grenadeId(),
                cur.transcendentGrenadeId(), cur.aspects(), nextFrags);
        sendLoadoutUpdate(def.id(), next);
    }

    private void sendLoadoutUpdate(ResourceLocation subclassId, SubclassLoadout next) {
        PacketDistributor.sendToServer(new UpdateSubclassLoadoutPayload(
                UpdateSubclassLoadoutPayload.MODE_APPLY_LOADOUT, 0, subclassId, next));
    }

    private SubclassPerkEntry defaultInspectedEntry(SubclassDefinition def, SubclassLoadout loadout) {
        return switch (selectedSocketCategory) {
            case SUPER -> SubclassDefinition.findInPool(def.supers(), loadout.superId());
            case TRANSCENDENCE -> SubclassDefinition.findInPool(def.transcendentGrenades(), loadout.transcendentGrenadeId());
            case CLASS -> SubclassDefinition.findInPool(def.classAbilities(), loadout.classAbilityId());
            case JUMP -> SubclassDefinition.findInPool(def.jumps(), loadout.jumpId());
            case MELEE -> SubclassDefinition.findInPool(def.melees(), loadout.meleeId());
            case GRENADE -> SubclassDefinition.findInPool(def.grenades(), loadout.grenadeId());
        };
    }

    private void drawScaledLabel(GuiGraphics g, String text, int x, int y, float scale, int color) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1.0f);
        g.drawString(font, text, 0, 0, color, false);
        g.pose().popPose();
    }

    private static int elementAccent(String elem, int fallback) {
        if (elem == null) return fallback;
        return switch (elem.toLowerCase(Locale.ROOT)) {
            case "solar" -> 0xFFF2721B;
            case "arc" -> 0xFF5CC2F2;
            case "void" -> 0xFFB184E5;
            case "stasis" -> 0xFF4D88FF;
            case "strand" -> 0xFF35E076;
            case "prismatic" -> 0xFFE582B2;
            default -> fallback;
        };
    }
}
