package com.jax.destiny2mc.client;

import java.util.Properties;
import net.minecraft.client.Minecraft;

public class HudConfig {
    public static int hudStyle;
    public static int scalePreset;
    public static int recoilPreset;
    public static boolean showIcon;
    public static boolean showPerks;
    public static boolean customCrosshair;
    public static boolean showDamageNums;
    /** The inventory toggle and in-world visibility are independent per-client preferences. */
    public static boolean showAbilities = true;
    public static boolean inventoryDrawerOpen = false;
    /** Icon art toggle for Weapon Perks & Abilities: false = Official HD (64x64), true = PixelForge 16x16 Pixel Art. */
    public static boolean pixelArtIcons = false;
    public static boolean loaded = false;

    public static void resetDefaults() {
        hudStyle = 0;
        scalePreset = 1;
        recoilPreset = 1;
        showIcon = true;
        showPerks = true;
        customCrosshair = true;
        showDamageNums = true;
        pixelArtIcons = false;
    }

    static {
        resetDefaults();
    }

    public static String getIconArtStyleName() {
        return pixelArtIcons ? "Pixel Art (16x)" : "Official HD";
    }

    public static void toggleIconArtStyle() {
        ensureLoaded();
        pixelArtIcons = !pixelArtIcons;
        save();
    }

    public static float getScale() {
        return switch (scalePreset) {
            case 0 -> 0.7F;
            case 1 -> 0.82F;
            case 2 -> 0.95F;
            default -> 1.1F;
        };
    }

    public static float getRecoilMultiplier() {
        return switch (recoilPreset) {
            case 0 -> 0.75F;
            case 1 -> 1.0F;
            case 2 -> 1.35F;
            default -> 1.7F;
        };
    }

    public static String getStyleName() {
        return switch (hudStyle) {
            case 0 -> "Destiny 2 FUI";
            case 1 -> "Minecraft Compact";
            case 2 -> "Simple Minimal";
            case 3 -> "Borderlands 2";
            case 4 -> "Borderlands 4";
            default -> "Warframe Tenno";
        };
    }

    public static String getScaleName() {
        return switch (scalePreset) {
            case 0 -> "Small (70%)";
            case 1 -> "Compact (82%)";
            case 2 -> "Normal (95%)";
            default -> "Large (110%)";
        };
    }

    public static String getRecoilName() {
        return switch (recoilPreset) {
            case 0 -> "Soft (0.75x)";
            case 1 -> "Standard (1.0x)";
            case 2 -> "Heavy (1.35x)";
            default -> "Brutal (1.7x)";
        };
    }

    private static int getPropInt(Properties props, String key, int def, int max) {
        String raw = props.getProperty(key);
        if (raw != null && raw.length() == 1) {
            int val = raw.charAt(0) - '0';
            if (val >= 0 && val <= max) {
                return val;
            }
        }
        return def;
    }

    private static java.nio.file.Path preferences() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("config/destiny2mc_client.properties");
    }

    public static void ensureLoaded() {
        if (loaded) return;
        loaded = true;
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.gameDirectory == null) return;
        var path = preferences();
        if (!java.nio.file.Files.exists(path)) return;
        Properties properties = new Properties();
        try (var stream = java.nio.file.Files.newInputStream(path)) {
            properties.load(stream);
            hudStyle = getPropInt(properties, "hudStyle", 0, 5);
            scalePreset = getPropInt(properties, "scalePreset", 1, 3);
            recoilPreset = getPropInt(properties, "recoilPreset", 1, 3);
            showIcon = getPropInt(properties, "showIcon", 1, 1) != 0;
            showAbilities = getPropInt(properties, "showAbilities", 1, 1) != 0;
            inventoryDrawerOpen = getPropInt(properties, "inventoryDrawerOpen", 0, 1) != 0;
            showPerks = getPropInt(properties, "showPerks", 1, 1) != 0;
            customCrosshair = getPropInt(properties, "customCrosshair", 1, 1) != 0;
            showDamageNums = getPropInt(properties, "showDamageNums", 1, 1) != 0;
            pixelArtIcons = getPropInt(properties, "pixelArtIcons", 0, 1) != 0;
        } catch (java.io.IOException | IllegalArgumentException failure) {
            org.slf4j.LoggerFactory.getLogger("Ageless Arsenals").warn("Could not read HUD preferences", failure);
        }
    }

    public static void save() {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.gameDirectory == null) return;
        Properties properties = new Properties();
        properties.setProperty("hudStyle", Integer.toString(hudStyle));
        properties.setProperty("scalePreset", Integer.toString(scalePreset));
        properties.setProperty("recoilPreset", Integer.toString(recoilPreset));
        properties.setProperty("showIcon", showIcon ? "1" : "0");
        properties.setProperty("showAbilities", showAbilities ? "1" : "0");
        properties.setProperty("inventoryDrawerOpen", inventoryDrawerOpen ? "1" : "0");
        properties.setProperty("showPerks", showPerks ? "1" : "0");
        properties.setProperty("customCrosshair", customCrosshair ? "1" : "0");
        properties.setProperty("showDamageNums", showDamageNums ? "1" : "0");
        properties.setProperty("pixelArtIcons", pixelArtIcons ? "1" : "0");
        var path = preferences();
        try {
            java.nio.file.Files.createDirectories(path.getParent());
            try (var stream = java.nio.file.Files.newOutputStream(path)) {
                properties.store(stream, "Ageless Arsenals HUD, icon style, and recoil preferences");
            }
        } catch (java.io.IOException failure) {
            org.slf4j.LoggerFactory.getLogger("Ageless Arsenals").warn("Could not save HUD preferences", failure);
        }
    }
}
