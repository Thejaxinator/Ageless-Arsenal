package com.vanguardbars.combat;

import com.vanguardbars.VanguardBarsMod;
import com.vanguardbars.tag.VanguardTags;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * Destiny 2 & Warframe combatant factions mapped to optional datapack tags and crest textures.
 */
public enum FactionType {
    NONE("none", null, null, 0xFFD8DCE6),
    FALLEN("fallen", VanguardTags.Factions.FALLEN, crest("fallen"), 0xFF69A8E8),
    HIVE("hive", VanguardTags.Factions.HIVE, crest("hive"), 0xFF7AD688),
    VEX("vex", VanguardTags.Factions.VEX, crest("vex"), 0xFFE86A58),
    CABAL("cabal", VanguardTags.Factions.CABAL, crest("cabal"), 0xFFE0524A),
    SCORN("scorn", VanguardTags.Factions.SCORN, crest("scorn"), 0xFFD99A3E),
    DREAD("dread", VanguardTags.Factions.DREAD, crest("dread"), 0xFFC56CE8),
    ECLIPSE("eclipse", VanguardTags.Factions.ECLIPSE, crest("eclipse"), 0xFF56E0C8),
    TAKEN("taken", VanguardTags.Factions.TAKEN, crest("taken"), 0xFF9BE8D8),
    CORPUS("corpus", VanguardTags.Factions.CORPUS, crest("corpus"), 0xFF4CC9F0);

    public static final ResourceLocation ULTRA_SKULL_TEXTURE = crest("ultra_skull");

    private static final FactionType[] TAGGED_FACTIONS = {
        FALLEN, HIVE, VEX, CABAL, SCORN, DREAD, ECLIPSE, TAKEN, CORPUS
    };

    private final String id;
    @Nullable
    private final TagKey<EntityType<?>> tagKey;
    @Nullable
    private final ResourceLocation crestTexture;
    private final int accentArgb;

    FactionType(
            String id,
            @Nullable TagKey<EntityType<?>> tagKey,
            @Nullable ResourceLocation crestTexture,
            int accentArgb
    ) {
        this.id = id;
        this.tagKey = tagKey;
        this.crestTexture = crestTexture;
        this.accentArgb = accentArgb;
    }

    public String id() {
        return this.id;
    }

    @Nullable
    public TagKey<EntityType<?>> tagKey() {
        return this.tagKey;
    }

    @Nullable
    public ResourceLocation crestTexture() {
        return this.crestTexture;
    }

    public int accentArgb() {
        return this.accentArgb;
    }

    public static FactionType fromEntityType(EntityType<?> type) {
        for (FactionType faction : TAGGED_FACTIONS) {
            if (faction.tagKey != null && type.is(faction.tagKey)) {
                return faction;
            }
        }
        return NONE;
    }

    private static ResourceLocation crest(String name) {
        return VanguardBarsMod.id("textures/gui/factions/" + name + ".png");
    }
}
