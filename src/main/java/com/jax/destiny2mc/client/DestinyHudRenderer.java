package com.jax.destiny2mc.client;

import com.jax.destiny2mc.client.gunfeel.SniperScopeOverlay;
import com.jax.destiny2mc.item.DestinyGunItem;
import com.jax.destiny2mc.weapon.GunDataHelper;
import com.jax.destiny2mc.weapon.WeaponPerkRegistry;
import com.jax.destiny2mc.weapon.WeaponSpec;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Renders the Destiny 2 (style 0) and Minecraft (style 1) ammo counter, center reticle,
 * and floating combat damage popups.
 */
public class DestinyHudRenderer {
    public static final ResourceLocation SIL_AUTO = ResourceLocation.fromNamespaceAndPath("destiny2mc", "textures/gui/silhouettes/sil_auto.png");
    public static final ResourceLocation SIL_HC = ResourceLocation.fromNamespaceAndPath("destiny2mc", "textures/gui/silhouettes/sil_hc.png");
    public static final ResourceLocation SIL_SNIPER = ResourceLocation.fromNamespaceAndPath("destiny2mc", "textures/gui/silhouettes/sil_sniper.png");
    public static final ResourceLocation SIL_SHOTGUN = ResourceLocation.fromNamespaceAndPath("destiny2mc", "textures/gui/silhouettes/sil_shotgun.png");

    private static final ResourceLocation AMMO_PRIMARY = ResourceLocation.fromNamespaceAndPath("destiny2mc", "textures/gui/hud/ammo_primary.png");
    private static final ResourceLocation AMMO_SPECIAL = ResourceLocation.fromNamespaceAndPath("destiny2mc", "textures/gui/hud/ammo_special.png");
    private static final ResourceLocation AMMO_HEAVY = ResourceLocation.fromNamespaceAndPath("destiny2mc", "textures/gui/hud/ammo_heavy.png");

    public static ResourceLocation getSilhouette(int n) {
        String icon = switch (n) {
            case 1 -> "hc";
            case 2 -> "sniper";
            case 3 -> "shotgun";
            case 4 -> "fusion";
            case 5 -> "linear";
            case 6 -> "trace";
            case 7 -> "rocket";
            case 8 -> "grenade";
            case 9 -> "bow";
            default -> "auto";
        };
        return ResourceLocation.fromNamespaceAndPath("destiny2mc", "textures/gui/silhouettes/sil_" + icon + ".png");
    }

    public static ResourceLocation getSilhouette(WeaponSpec spec) {
        String icon = switch (spec.id) {
            case "outbreak_perfected", "graviton_lance", "oversoul_edict", "bxr_55_battler" -> "pulse";
            case "tarnished_mettle", "total_lockdown", "fang_of_ir_yut", "vision_of_confluence", "dead_mans_tale", "hung_jury_sr4", "stryder_m1t" -> "scout";
            case "blood_feud", "riskrunner", "the_recluse", "bully_smg", "copperhead_rf" -> "smg";
            case "brigands_law", "forerunner", "ce_tactical_sidearm" -> "sidearm";
            case "song_of_ir_yut", "hammerhead", "conquest_lmg" -> "mg";
            case "subjugator_glaive" -> "glaive";
            default -> switch (spec.archetype) {
                case 1 -> "hc";
                case 2 -> "sniper";
                case 3 -> "shotgun";
                case 4 -> "fusion";
                case 5 -> "linear";
                case 6 -> "trace";
                case 7 -> "rocket";
                case 8 -> "grenade";
                case 9 -> "bow";
                default -> "auto";
            };
        };
        return ResourceLocation.fromNamespaceAndPath("destiny2mc", "textures/gui/silhouettes/sil_" + icon + ".png");
    }

    public static ResourceLocation getElementIcon(int element) {
        String name = switch (element) {
            case 1 -> "solar";
            case 2 -> "arc";
            case 3 -> "void";
            case 4 -> "stasis";
            case 5 -> "kinetic"; // Tinted Strand green via getElementColor(5)
            default -> "kinetic";
        };
        return ResourceLocation.fromNamespaceAndPath("destiny2mc", "textures/gui/hud/elem_" + name + ".png");
    }

    private static boolean isHeavyWeapon(WeaponSpec spec) {
        return com.jax.destiny2mc.cleanroom.ammo.AmmoTierResolver.of(spec) == com.jax.destiny2mc.cleanroom.ammo.AmmoTier.HEAVY;
    }

    private static void drawTintedIcon(GuiGraphics gui, ResourceLocation tex, int x, int y, int size, int argb) {
        float a = ((argb >>> 24) & 0xFF) / 255.0f;
        float r = ((argb >>> 16) & 0xFF) / 255.0f;
        float g = ((argb >>> 8) & 0xFF) / 255.0f;
        float b = (argb & 0xFF) / 255.0f;
        RenderSystem.enableBlend();
        gui.setColor(r, g, b, a);
        gui.blit(tex, x, y, 0.0f, 0.0f, size, size, size, size);
        gui.setColor(1.0f, 1.0f, 1.0f, 1.0f);
    }

    public static int getEffectiveElement(ItemStack itemStack, WeaponSpec weaponSpec) {
        if (weaponSpec.perkId == 18 && GunDataHelper.getMag(itemStack, weaponSpec) == 1) {
            return 1;
        }
        return weaponSpec.element;
    }

    public static int getElementColor(int n) {
        return switch (n) {
            case 1 -> 0xFFF2721B;
            case 2 -> 0xFF5CC2F2;
            case 3 -> 0xFFB184E5;
            case 4 -> 0xFF4D88FF;
            case 5 -> 0xFF35E076;
            default -> 0xFFF4F4F8;
        };
    }

    public static String getElementTag(int n) {
        return switch (n) {
            case 1 -> "SOL";
            case 2 -> "ARC";
            case 3 -> "VOID";
            case 4 -> "STA";
            case 5 -> "STR";
            default -> "KIN";
        };
    }

    public static void drawInfinityGlyph(GuiGraphics guiGraphics, int n, int n2, int n3) {
        guiGraphics.fill(n + 1, n2, n + 5, n2 + 1, n3);
        guiGraphics.fill(n + 1, n2 + 6, n + 5, n2 + 7, n3);
        guiGraphics.fill(n, n2 + 1, n + 1, n2 + 6, n3);
        guiGraphics.fill(n + 10, n2, n + 14, n2 + 1, n3);
        guiGraphics.fill(n + 10, n2 + 6, n + 14, n2 + 7, n3);
        guiGraphics.fill(n + 14, n2 + 1, n + 15, n2 + 6, n3);
        guiGraphics.fill(n + 5, n2 + 1, n + 7, n2 + 3, n3);
        guiGraphics.fill(n + 8, n2 + 4, n + 10, n2 + 6, n3);
        guiGraphics.fill(n + 8, n2 + 1, n + 10, n2 + 3, n3);
        guiGraphics.fill(n + 5, n2 + 4, n + 7, n2 + 6, n3);
        guiGraphics.fill(n + 6, n2 + 3, n + 9, n2 + 4, n3);
    }

    public static void drawDiamond(GuiGraphics guiGraphics, int n, int n2, int n3) {
        guiGraphics.fill(n, n2 - 3, n + 1, n2 - 2, n3);
        guiGraphics.fill(n - 1, n2 - 2, n + 2, n2 - 1, n3);
        guiGraphics.fill(n - 2, n2 - 1, n + 3, n2, n3);
        guiGraphics.fill(n - 3, n2, n + 4, n2 + 1, n3);
        guiGraphics.fill(n - 2, n2 + 1, n + 3, n2 + 2, n3);
        guiGraphics.fill(n - 1, n2 + 2, n + 2, n2 + 3, n3);
        guiGraphics.fill(n, n2 + 3, n + 1, n2 + 4, n3);
    }

    public static void drawScaledText(GuiGraphics guiGraphics, Font font, String string, int n, int n2, float f, int n3) {
        PoseStack poseStack = guiGraphics.pose();
        poseStack.pushPose();
        poseStack.translate((float) n, (float) n2, 0.0f);
        poseStack.scale(f, f, 1.0f);
        guiGraphics.drawString(font, string, 0, 0, n3, true);
        poseStack.popPose();
    }

    public static String trimName(String string, int n) {
        if (string.length() > n) {
            return string.substring(0, n);
        }
        return string;
    }

    public static void renderHitmarker(GuiGraphics guiGraphics, int n, int n2) {
        int n3 = ClientWeaponState.hitmarkerTicks;
        if (n3 > 0) {
            int n4 = ClientWeaponState.hitmarkerFlags;
            int n5 = (n4 & 1) != 0 ? -664490 : ((n4 & 2) != 0 ? -2079174 : -285212673);
            for (int i = 4; i <= 9; ++i) {
                guiGraphics.fill(n - i, n2 - i, n - i + 1, n2 - i + 1, n5);
                guiGraphics.fill(n + i, n2 - i, n + i + 1, n2 - i + 1, n5);
                guiGraphics.fill(n - i, n2 + i, n - i + 1, n2 + i + 1, n5);
                guiGraphics.fill(n + i, n2 + i, n + i + 1, n2 + i + 1, n5);
            }
            if ((n4 & 1) != 0) {
                guiGraphics.fill(n - 6, n2 - 5, n - 5, n2 - 4, -2079174);
                guiGraphics.fill(n + 6, n2 - 5, n + 7, n2 - 4, -2079174);
                guiGraphics.fill(n - 6, n2 + 5, n - 5, n2 + 6, -2079174);
                guiGraphics.fill(n + 6, n2 + 5, n + 7, n2 + 6, -2079174);
            }
        }
    }

    public static void renderFloatingNumbers(GuiGraphics guiGraphics, Minecraft minecraft, int n, int n2) {
        if (HudConfig.showDamageNums) {
            LocalPlayer localPlayer = minecraft.player;
            Font font = minecraft.font;
            for (int i = 0; i < 8; ++i) {
                int n3;
                int n4 = ClientWeaponState.POP_AGE[i];
                if (n4 >= 20) continue;
                double d = (double) ClientWeaponState.POP_X[i] - localPlayer.getX();
                double d3 = (double) ClientWeaponState.POP_Z[i] - localPlayer.getZ();
                double d4 = Math.toRadians(localPlayer.getYRot());
                double d5 = -(d * Math.cos(d4) + d3 * Math.sin(d4));
                double d6 = d3 * Math.cos(d4) - d * Math.sin(d4);
                if (d6 <= 0.5) continue;
                int n5 = n + (int) (d5 / d6 * 140.0) + ((i & 3) * 6 - 9);
                int n6 = n2 - 14 - n4 * 2;
                int n7 = Math.round(ClientWeaponState.POP_DMG[i] * 10.0f);
                String string = Integer.toString(n7);
                if (ClientWeaponState.POP_CRIT[i] != 0) {
                    string = string.concat("!");
                    n3 = -664490;
                } else {
                    n3 = -1;
                }
                guiGraphics.drawCenteredString(font, string, n5, n6, n3);
            }
        }
    }

    public static void renderCenterReticleAndScope(GuiGraphics guiGraphics, float f) {
        ItemStack itemStack;
        ClientWeaponState.lastPartialTick = f;
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer localPlayer = minecraft.player;
        if (localPlayer != null && (itemStack = localPlayer.getItemInHand(InteractionHand.MAIN_HAND)).getItem() instanceof DestinyGunItem) {
            WeaponSpec weaponSpec = ((DestinyGunItem) itemStack.getItem()).spec;
            int n = guiGraphics.guiWidth();
            int n2 = guiGraphics.guiHeight();
            int n3 = n / 2;
            int n4 = n2 / 2;
            float f2 = ClientWeaponState.getSmoothAds(f);
            int n5 = minecraft.crosshairPickEntity instanceof LivingEntity ? -2079174 : -285212673;

            if (SniperScopeOverlay.renderIfScoped(guiGraphics, itemStack, f2)) {
                com.jax.destiny2mc.cleanroom.client.CleanroomClientController.renderCleanroomHitMarker(guiGraphics);
                DestinyHudRenderer.renderFloatingNumbers(guiGraphics, minecraft, n3, n4);
                return;
            }

            if (f2 > .72f) {
                if (weaponSpec.id.equals("darci") && minecraft.options.getCameraType().isFirstPerson()) DarciOptic.draw(guiGraphics, n3, n4);
                guiGraphics.fill(n3, n4, n3 + 1, n4 + 1, n5);
            } else {
                int gap = (int) ((1 - f2 * .72f) * (5 + ClientWeaponState.bloom * 9));
                guiGraphics.fill(n3, n4, n3 + 1, n4 + 1, n5);
                guiGraphics.fill(n3 - gap - 4, n4, n3 - gap, n4 + 1, n5);
                guiGraphics.fill(n3 + gap + 1, n4, n3 + gap + 5, n4 + 1, n5);
                guiGraphics.fill(n3, n4 - gap - 4, n3 + 1, n4 - gap, n5);
                guiGraphics.fill(n3, n4 + gap + 1, n3 + 1, n4 + gap + 5, n5);
            }
            com.jax.destiny2mc.cleanroom.client.CleanroomClientController.renderCleanroomHitMarker(guiGraphics);
            DestinyHudRenderer.renderFloatingNumbers(guiGraphics, minecraft, n3, n4);
        }
    }

    public static void renderStrikeObjectiveHud(GuiGraphics guiGraphics, Font font) {
        // Compatibility entry point only.
    }

    public static void renderWeaponTelemetryHud(GuiGraphics guiGraphics, float f) {
        com.jax.destiny2mc.binder.client.BinderHud.render(guiGraphics, f);
    }

    public static void renderWeaponCardAt(GuiGraphics guiGraphics, Font font, ItemStack itemStack, WeaponSpec weaponSpec,
                                          long l, float f, int x, int baselineY, float scale, int style) {
        int effElem = DestinyHudRenderer.getEffectiveElement(itemStack, weaponSpec);
        int elemColor = DestinyHudRenderer.getElementColor(effElem);
        int rarityColor = weaponSpec.isExotic ? -2047399 : -7713086;
        int mag = GunDataHelper.getMag(itemStack, weaponSpec);
        int reserve = GunDataHelper.getReserve(itemStack, weaponSpec);
        int maxMag = WeaponPerkRegistry.getEffectiveMagSize(itemStack, weaponSpec);
        int magColor = mag * 4 <= maxMag ? -1561558 : -1;

        float reloadFrac = -1.0f;
        var playerRef = Minecraft.getInstance().player;
        if (playerRef != null && playerRef.getMainHandItem() == itemStack) {
            float cr = com.jax.destiny2mc.cleanroom.client.CleanroomClientController.reloadNormalized(
                    com.jax.destiny2mc.cleanroom.state.CleanroomClock.nowMillis());
            if (cr > 0.0f) reloadFrac = cr;
        }
        if (reloadFrac < 0.0f) {
            var gsRel = itemStack.get(com.jax.destiny2mc.cleanroom.component.CleanroomRegistries.GUN_STATE.get());
            long relEnd = gsRel != null && gsRel.reloadEndGameTick() > 0L ? gsRel.reloadEndGameTick() : GunDataHelper.getLong(itemStack, "d2_rel_end");
            if (relEnd > l) {
                float relDur = gsRel != null && gsRel.reloadDurationTicks() > 0 ? gsRel.reloadDurationTicks() : GunDataHelper.getInt(itemStack, "d2_rel_dur", 36);
                reloadFrac = Math.clamp(1.0f - ((float) (relEnd - l) - f) / relDur, 0.0f, 1.0f);
            }
        }

        String name = DestinyHudRenderer.trimName(weaponSpec.displayName, 17);
        PoseStack poseStack = guiGraphics.pose();
        poseStack.pushPose();
        poseStack.translate((float) x, (float) baselineY, 0.0f);
        poseStack.scale(scale, scale, 1.0f);

        if (HudConfig.showPerks) {
            DestinyHudRenderer.renderActivePerkBanner(guiGraphics, font, itemStack, weaponSpec, l, 0, style == 1 ? -48 : -44);
        }

        if (style == 1) {
            // Theme 1: Minecraft
            guiGraphics.fill(0, -34, 128, 0, -285212672);
            guiGraphics.fill(1, -33, 127, -1, -585168100);
            guiGraphics.fill(1, -33, 127, -32, -1433695349);
            guiGraphics.drawString(font, name, 5, -31, rarityColor, true);
            if (HudConfig.showIcon) {
                guiGraphics.renderFakeItem(itemStack, 5, -20);
            }
            int numX = HudConfig.showIcon ? 27 : 8;
            DestinyHudRenderer.drawScaledText(guiGraphics, font, Integer.toString(mag), numX, -19, 1.35f, magColor);
            if (!weaponSpec.usesSpecialAmmo) {
                DestinyHudRenderer.drawInfinityGlyph(guiGraphics, numX + 43, -16, -2236963);
            } else {
                guiGraphics.drawString(font, "/ ".concat(Integer.toString(reserve)), numX + 37, -17,
                        isHeavyWeapon(weaponSpec) ? 0xFFC58CFF : -11141291, true);
            }
            if (!(reloadFrac < 0.0f)) {
                int bar = (int) (reloadFrac * 124.0f);
                guiGraphics.fill(2, -2, 2 + bar, -1, elemColor);
            }
        } else {
            // Theme 0: Destiny 2
            guiGraphics.fill(0, -30, 134, 0, 1846547740);
            guiGraphics.fill(0, -30, 134, -29, 0x38FFFFFF);
            guiGraphics.fill(0, -1, 134, 0, 0x38FFFFFF);
            RenderSystem.enableBlend();
            if (HudConfig.showIcon) {
                guiGraphics.blit(DestinyHudRenderer.getSilhouette(weaponSpec), 4, -27, 0.0f, 0.0f, 54, 20, 54, 20);
            }
            String magStr = Integer.toString(mag);
            int magX = 95 - (int) ((float) font.width(magStr) * 1.85f);
            DestinyHudRenderer.drawScaledText(guiGraphics, font, magStr, magX, -23, 1.85f, magColor);
            guiGraphics.fill(100, -27, 101, -3, 0x66FFFFFF);
            boolean heavy = isHeavyWeapon(weaponSpec);
            if (!weaponSpec.usesSpecialAmmo) {
                DestinyHudRenderer.drawInfinityGlyph(guiGraphics, 106, -24, -591617);
                guiGraphics.fill(132, -30, 134, 0, -1);
                drawTintedIcon(guiGraphics, AMMO_PRIMARY, 118, -14, 10, 0xFFEAEAEA);
            } else {
                guiGraphics.drawString(font, Integer.toString(reserve), 105, -25, heavy ? 0xFFD8B0FF : -591617, true);
                int ammoStrip = heavy ? 0xFFB066FF : -11870616;
                guiGraphics.fill(132, -30, 134, 0, ammoStrip);
                drawTintedIcon(guiGraphics, heavy ? AMMO_HEAVY : AMMO_SPECIAL, 118, -14, 10, heavy ? 0xFFC58CFF : 0xFF7BE88C);
            }
            drawTintedIcon(guiGraphics, DestinyHudRenderer.getElementIcon(effElem), 104, -14, 10, elemColor);
            if (!(reloadFrac < 0.0f)) {
                int bar = (int) (reloadFrac * 132.0f);
                guiGraphics.fill(0, -2, bar, 0, elemColor);
            }
        }
        poseStack.popPose();
    }

    public static void renderActivePerkBanner(GuiGraphics guiGraphics, Font font, ItemStack itemStack, WeaponSpec weaponSpec, long l, int n, int n2) {
        String label = null;
        int color = -2047399;
        if (GunDataHelper.getInt(itemStack, "d2_fc_active", 0) > 0) {
            label = "THE FIRST CURSE";
            color = 0xFFE6F2FF;
        } else if (GunDataHelper.getLong(itemStack, "d2_twin_exp") > l) {
            label = "TWIN CURSES";
            color = 0xFFFFD86B;
        } else if (GunDataHelper.getLong(itemStack, "d2_desp_exp") > l) {
            label = "DESPERATION (900 RPM)";
            color = 0xFF85CF83;
        } else if (GunDataHelper.getLong(itemStack, "d2_kc_exp") > l) {
            label = "KILL CLIP (+25%)";
            color = -9910798;
        } else if (GunDataHelper.getLong(itemStack, "d2_rmp_exp") > l && GunDataHelper.getInt(itemStack, "d2_rmp_stk", 0) > 0) {
            label = "RAMPAGE x" + GunDataHelper.getInt(itemStack, "d2_rmp_stk", 0);
            color = -886475;
        } else if (GunDataHelper.getLong(itemStack, "d2_rh_exp") > l && GunDataHelper.getInt(itemStack, "d2_rh_stk", 0) > 0) {
            label = "RAPID HIT x" + GunDataHelper.getInt(itemStack, "d2_rh_stk", 0);
        } else if (GunDataHelper.getLong(itemStack, "d2_outlaw") > l) {
            label = "OUTLAW READY";
        } else {
            int stacks = GunDataHelper.getInt(itemStack, "d2_pstack", 0);
            if (stacks > 0) {
                label = DestinyHudRenderer.trimName(weaponSpec.perkTitle, 14) + " x" + stacks;
            }
        }
        if (label != null) {
            int w = font.width(label) + 16;
            guiGraphics.fill(n, n2, n + w, n2 + 12, -870703064);
            DestinyHudRenderer.drawDiamond(guiGraphics, n + 5, n2 + 6, color);
            guiGraphics.drawString(font, label, n + 12, n2 + 2, color, true);
        }
    }
}
