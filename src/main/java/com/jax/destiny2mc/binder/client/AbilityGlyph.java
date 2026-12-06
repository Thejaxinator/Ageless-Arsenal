package com.jax.destiny2mc.binder.client;

import com.jax.destiny2mc.client.HudConfig;
import com.jax.destiny2mc.client.ui.DestinyUiTextures;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;

/**
 * Renders ability icons across EnergyBinderScreen, WarframeBinderScreen, BinderInventory Drawer,
 * and all 6 AbilityHudStyles, switching dynamically between Official HD Bungie icons (64x64)
 * and PixelForge 16x16 Pixel Art icons via HudConfig.pixelArtIcons!
 */
public final class AbilityGlyph {
    private static final String DIRECTORY = "binder/ability/";
    private static final ResourceLocation EMPTY = sprite("unbound");
    private static final ResourceLocation UNKNOWN = sprite("unidentified");
    private static final Map<String, ResourceLocation> names = new HashMap<>();
    private static final Map<ResourceLocation, Boolean> texExistsCache = new HashMap<>();

    private AbilityGlyph() {}

    private static ResourceLocation sprite(String id) {
        return ResourceLocation.fromNamespaceAndPath("destiny2mc", DIRECTORY + id);
    }

    public static void draw(GuiGraphics graphics, String abilityId, int x, int y, int size, int argb) {
        if (size < 1 || argb >>> 24 == 0) return;
        HudConfig.ensureLoaded();

        String cleanId = (abilityId == null || abilityId.isEmpty()) ? "unbound" : abilityId;
        ResourceLocation directTex = DestinyUiTextures.abilityTexture(cleanId);
        boolean exists = texExistsCache.computeIfAbsent(directTex,
                rl -> Minecraft.getInstance().getResourceManager().getResource(rl).isPresent());
        if (exists) {
            DestinyUiTextures.drawTinted(graphics, directTex, x, y, size, size, argb);
            return;
        }

        // Fallback to GUI sprite atlas for custom resource-pack or unknown IDs
        ResourceLocation name = abilityId == null || abilityId.isEmpty()
                ? EMPTY : names.computeIfAbsent(abilityId, id -> {
            var path = ResourceLocation.tryBuild("destiny2mc", DIRECTORY + id);
            return path == null ? UNKNOWN : path;
        });
        var atlas = Minecraft.getInstance().getGuiSprites();
        var icon = atlas.getSprite(name);
        if (icon.contents().name().equals(MissingTextureAtlasSprite.getLocation())) icon = atlas.getSprite(UNKNOWN);
        graphics.blit(x, y, 0, size, size, icon,
                ((argb >>> 16) & 255) / 255f, ((argb >>> 8) & 255) / 255f,
                (argb & 255) / 255f, (argb >>> 24) / 255f);
    }
}
