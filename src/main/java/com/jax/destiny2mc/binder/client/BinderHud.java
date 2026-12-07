package com.jax.destiny2mc.binder.client;

import com.jax.destiny2mc.attachment.PlayerSubclassData;
import com.jax.destiny2mc.client.DestinyHudRenderer;
import com.jax.destiny2mc.client.HudConfig;
import com.jax.destiny2mc.client.ui.TranscendenceHudOverlay;
import com.jax.destiny2mc.item.DestinyGunItem;
import com.jax.destiny2mc.subclass.SubclassClientState;
import com.jax.destiny2mc.subclass.SubclassDefinition;
import com.jax.destiny2mc.subclass.SubclassLoadout;
import com.jax.destiny2mc.subclass.SubclassPerkEntry;
import com.jax.destiny2mc.weapon.WeaponSpec;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;

/**
 * Unified lower-left Destiny 2 / Minecraft Combat HUD controller:
 * - Completely hides the ammo counter when no firearm (DestinyGunItem) is equipped.
 * - Renders the horizontal Super bar ([Z]), optional Prismatic Transcendence bar ([B]),
 *   and 3 Ability Cooldown tiles ([X] Grenade, [C] Melee, [V] Class).
 * - Preserves dynamic clearance from vanilla hotbar, offhand, hearts, armor, and XP bar at all GUI scales.
 */
public final class BinderHud {
    private static int lastClusterTopY = -1;

    private BinderHud() {}

    public static int lastClusterTopY() {
        return lastClusterTopY;
    }

    public static void render(GuiGraphics g, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || mc.screen != null || mc.options.hideGui || player.isSpectator()) {
            lastClusterTopY = -1;
            return;
        }
        HudConfig.ensureLoaded();
        ItemStack held = player.getMainHandItem();
        WeaponSpec weapon = held.getItem() instanceof DestinyGunItem gun ? gun.spec : null;
        boolean showAbil = HudConfig.showAbilities;
        if (weapon == null && !showAbil) {
            lastClusterTopY = -1;
            return;
        }

        PlayerSubclassData data = SubclassClientState.get();
        int theme = HudConfig.validStyle();
        boolean synthesis = showAbil && TranscendenceHudOverlay.isVisible(data);
        int abilW = showAbil ? AbilityHudStyles.width(theme) : 0;
        int abilH = showAbil ? AbilityHudStyles.height(theme, synthesis) : 0;
        boolean leftOffhand = player.getMainArm() == HumanoidArm.RIGHT && !player.getOffhandItem().isEmpty();

        CombatHudLayout layout = CombatHudLayout.place(
                g.guiWidth(), g.guiHeight(), theme, HudConfig.getScale(),
                abilW, abilH, statusSpace(mc, player), weapon != null, leftOffhand);

        lastClusterTopY = layout.topMostY();

        long now = mc.level.getGameTime();
        if (weapon != null) {
            DestinyHudRenderer.renderWeaponCardAt(g, mc.font, held, weapon, now, partialTick,
                    layout.left(), layout.ammoBaseline(), layout.scale(), theme);
        }
        if (showAbil) {
            drawScaledCluster(g, theme, layout.left(), layout.abilityTop(), layout.scale(), data);
        }
    }

    private static int statusSpace(Minecraft mc, LocalPlayer player) {
        if (mc.gameMode == null || !mc.gameMode.canHurtPlayer()) return 28;
        int rows = Math.max(1, (int) Math.ceil((Math.max(player.getMaxHealth(), player.getHealth())
                + player.getAbsorptionAmount()) / 20f));
        int extra = (rows - 1) * Math.max(3, 12 - rows);
        int airExtra = player.getAirSupply() < player.getMaxAirSupply() ? 10 : 0;
        return 56 + extra + (player.getArmorValue() > 0 ? 10 : 0) + airExtra;
    }

    private static void drawScaledCluster(GuiGraphics g, int theme, int left, int top, float scale, PlayerSubclassData data) {
        SubclassDefinition def = data.activeDefinition();
        SubclassLoadout l = data.activeLoadout();

        SubclassPerkEntry sup = SubclassDefinition.findInPool(def.supers(), l.superId());
        String supIcon = sup != null ? sup.iconKey() : l.superId().getPath();

        boolean useTransGrenade = data.isTranscendent() && !SubclassLoadout.EMPTY_ID.equals(l.transcendentGrenadeId());
        SubclassPerkEntry grn = useTransGrenade
                ? SubclassDefinition.findInPool(def.transcendentGrenades(), l.transcendentGrenadeId())
                : SubclassDefinition.findInPool(def.grenades(), l.grenadeId());
        SubclassPerkEntry mel = SubclassDefinition.findInPool(def.melees(), l.meleeId());
        SubclassPerkEntry cls = SubclassDefinition.findInPool(def.classAbilities(), l.classAbilityId());

        List<AbilityHudStyles.CooldownTile> tiles = List.of(
                new AbilityHudStyles.CooldownTile(
                        grn != null ? grn.iconKey() : l.grenadeId().getPath(),
                        grn != null ? grn.element() : def.elementKey(),
                        BinderKeys.grenadeKeyName(),
                        data.grenadeCdTicks(),
                        data.grenadeMaxCdTicks(),
                        BinderKeys.grenadeHoldProgress()),
                new AbilityHudStyles.CooldownTile(
                        mel != null ? mel.iconKey() : l.meleeId().getPath(),
                        mel != null ? mel.element() : def.elementKey(),
                        BinderKeys.meleeKeyName(),
                        data.meleeCdTicks(),
                        data.meleeMaxCdTicks(),
                        0.0f),
                new AbilityHudStyles.CooldownTile(
                        cls != null ? cls.iconKey() : l.classAbilityId().getPath(),
                        cls != null ? cls.element() : def.elementKey(),
                        BinderKeys.classKeyName(),
                        data.classCdTicks(),
                        data.classMaxCdTicks(),
                        0.0f)
        );

        var pose = g.pose();
        pose.pushPose();
        pose.translate(left, top, 0);
        pose.scale(scale, scale, 1);
        AbilityHudStyles.drawCluster(g, theme, 0, 0, data, supIcon, BinderKeys.superKeyName(), tiles);
        pose.popPose();
    }

    public static void renderPreview(GuiGraphics g, ItemStack gun, WeaponSpec spec, float partialTick,
                                     int x, int y, int width, int height) {
        if (width < 2 || height < 2) return;
        var mc = Minecraft.getInstance();
        HudConfig.ensureLoaded();
        int style = HudConfig.validStyle();
        PlayerSubclassData data = SubclassClientState.get();
        boolean showAbil = HudConfig.showAbilities;
        boolean synthesis = showAbil && TranscendenceHudOverlay.isVisible(data);
        int abilH = showAbil ? AbilityHudStyles.height(style, synthesis) : 0;
        int w = Math.max(CombatHudLayout.ammoWidth(style), showAbil ? AbilityHudStyles.width(style) : 0);
        int h = CombatHudLayout.ammoHeight(style) + abilH + (abilH > 0 ? 3 : 0);
        float scale = Math.min(HudConfig.getScale(), Math.min((width - 2f) / w, (height - 2f) / h));
        int left = x + 6;
        int top = y + (height - (int) Math.ceil(h * scale)) / 2;
        int baseline = top + (int) Math.ceil(CombatHudLayout.ammoHeight(style) * scale);
        long now = mc.level == null ? 0 : mc.level.getGameTime();

        g.enableScissor(x, y, x + width, y + height);
        DestinyHudRenderer.renderWeaponCardAt(g, mc.font, gun, spec, now, partialTick, left, baseline, scale, style);
        if (showAbil) {
            drawScaledCluster(g, style, left, baseline + CombatHudLayout.gap(scale), scale, data);
        }
        g.disableScissor();
    }
}
