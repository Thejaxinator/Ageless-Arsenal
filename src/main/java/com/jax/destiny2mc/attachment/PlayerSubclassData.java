package com.jax.destiny2mc.attachment;

import com.jax.destiny2mc.subclass.SubclassDefinition;
import com.jax.destiny2mc.subclass.SubclassLoadout;
import com.jax.destiny2mc.subclass.SubclassRegistry;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

/**
 * Persistent & death-copied NeoForge player Attachment storing the player's active Destiny Subclass,
 * unlocked 7th+ subclasses, per-subclass saved loadouts, 4 [A..D] presets, live cooldowns,
 * Super meter (0..1000), and Prismatic Light/Darkness Transcendence meters (0..1000).
 */
public final class PlayerSubclassData {
    public record PresetSlot(ResourceLocation subclassId, SubclassLoadout loadout) {
        public static final Codec<PresetSlot> CODEC = RecordCodecBuilder.create(inst -> inst.group(
                ResourceLocation.CODEC.fieldOf("subclass").forGetter(PresetSlot::subclassId),
                SubclassLoadout.CODEC.fieldOf("loadout").forGetter(PresetSlot::loadout)
        ).apply(inst, PresetSlot::new));

        public static final StreamCodec<ByteBuf, PresetSlot> STREAM_CODEC = StreamCodec.composite(
                ResourceLocation.STREAM_CODEC, PresetSlot::subclassId,
                SubclassLoadout.STREAM_CODEC, PresetSlot::loadout,
                PresetSlot::new
        );
    }

    public record MeterState(
            int grenadeCd,
            int grenadeMaxCd,
            int meleeCd,
            int meleeMaxCd,
            int classCd,
            int classMaxCd,
            int superEnergy,
            int lightTranscendence,
            int darkTranscendence,
            int superActiveTicks,
            int superMaxTicks,
            int transcendenceActiveTicks,
            int transcendenceMaxTicks
    ) {
        public static final MeterState DEFAULT = new MeterState(0, 400, 0, 280, 0, 480, 0, 0, 0, 0, 0, 0, 360);

        public static final Codec<MeterState> CODEC = RecordCodecBuilder.create(inst -> inst.group(
                Codec.INT.optionalFieldOf("grenade_cd", 0).forGetter(MeterState::grenadeCd),
                Codec.INT.optionalFieldOf("grenade_max_cd", 400).forGetter(MeterState::grenadeMaxCd),
                Codec.INT.optionalFieldOf("melee_cd", 0).forGetter(MeterState::meleeCd),
                Codec.INT.optionalFieldOf("melee_max_cd", 280).forGetter(MeterState::meleeMaxCd),
                Codec.INT.optionalFieldOf("class_cd", 0).forGetter(MeterState::classCd),
                Codec.INT.optionalFieldOf("class_max_cd", 480).forGetter(MeterState::classMaxCd),
                Codec.INT.optionalFieldOf("super_energy", 0).forGetter(MeterState::superEnergy),
                Codec.INT.optionalFieldOf("light_transcendence", 0).forGetter(MeterState::lightTranscendence),
                Codec.INT.optionalFieldOf("dark_transcendence", 0).forGetter(MeterState::darkTranscendence),
                Codec.INT.optionalFieldOf("super_active_ticks", 0).forGetter(MeterState::superActiveTicks),
                Codec.INT.optionalFieldOf("super_max_ticks", 0).forGetter(MeterState::superMaxTicks),
                Codec.INT.optionalFieldOf("transcendence_active_ticks", 0).forGetter(MeterState::transcendenceActiveTicks),
                Codec.INT.optionalFieldOf("transcendence_max_ticks", 360).forGetter(MeterState::transcendenceMaxTicks)
        ).apply(inst, MeterState::new));
    }

    public static final Codec<PlayerSubclassData> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            ResourceLocation.CODEC.optionalFieldOf("active_subclass", SubclassRegistry.SOLAR)
                    .forGetter(PlayerSubclassData::activeSubclass),
            ResourceLocation.CODEC.listOf().optionalFieldOf("unlocked_subclasses", List.of())
                    .forGetter(d -> List.copyOf(d.unlockedSubclasses)),
            Codec.unboundedMap(ResourceLocation.CODEC, SubclassLoadout.CODEC)
                    .optionalFieldOf("saved_loadouts", Map.of())
                    .forGetter(d -> d.savedLoadouts),
            PresetSlot.CODEC.listOf().optionalFieldOf("presets", List.of())
                    .forGetter(d -> d.presets),
            Codec.INT.optionalFieldOf("active_preset", 0).forGetter(PlayerSubclassData::activePreset),
            MeterState.CODEC.optionalFieldOf("meters", MeterState.DEFAULT).forGetter(PlayerSubclassData::toMeterState)
    ).apply(inst, (active, unlocked, saved, presets, presetIdx, meters) -> {
        PlayerSubclassData data = new PlayerSubclassData();
        data.activeSubclass = SubclassRegistry.getOrSolar(active).id();
        data.unlockedSubclasses.addAll(unlocked);
        for (SubclassDefinition def : SubclassRegistry.all()) {
            if (def.unlockedByDefault()) {
                data.unlockedSubclasses.add(def.id());
            }
            SubclassLoadout raw = saved.get(def.id());
            data.savedLoadouts.put(def.id(), def.sanitizeOrFallback(raw));
        }
        for (Map.Entry<ResourceLocation, SubclassLoadout> e : saved.entrySet()) {
            data.savedLoadouts.putIfAbsent(e.getKey(), e.getValue());
        }
        for (int i = 0; i < 4; i++) {
            if (i < presets.size() && presets.get(i) != null) {
                PresetSlot ps = presets.get(i);
                SubclassDefinition pDef = SubclassRegistry.getOrSolar(ps.subclassId());
                data.presets.set(i, new PresetSlot(pDef.id(), pDef.sanitizeOrFallback(ps.loadout())));
            }
        }
        data.activePreset = Math.clamp(presetIdx, 0, 3);
        MeterState m = meters != null ? meters : MeterState.DEFAULT;
        data.grenadeCdTicks = Math.max(0, m.grenadeCd());
        data.grenadeMaxCdTicks = Math.max(1, m.grenadeMaxCd());
        data.meleeCdTicks = Math.max(0, m.meleeCd());
        data.meleeMaxCdTicks = Math.max(1, m.meleeMaxCd());
        data.classCdTicks = Math.max(0, m.classCd());
        data.classMaxCdTicks = Math.max(1, m.classMaxCd());
        data.superEnergy = Math.clamp(m.superEnergy(), 0, 1000);
        data.lightTranscendence = Math.clamp(m.lightTranscendence(), 0, 1000);
        data.darkTranscendence = Math.clamp(m.darkTranscendence(), 0, 1000);
        data.superActiveTicks = Math.max(0, m.superActiveTicks());
        data.superMaxTicks = Math.max(0, m.superMaxTicks());
        data.transcendenceActiveTicks = Math.max(0, m.transcendenceActiveTicks());
        data.transcendenceMaxTicks = Math.max(1, m.transcendenceMaxTicks());
        return data;
    }));

    private MeterState toMeterState() {
        return new MeterState(
                grenadeCdTicks,
                grenadeMaxCdTicks,
                meleeCdTicks,
                meleeMaxCdTicks,
                classCdTicks,
                classMaxCdTicks,
                superEnergy,
                lightTranscendence,
                darkTranscendence,
                superActiveTicks,
                superMaxTicks,
                transcendenceActiveTicks,
                transcendenceMaxTicks
        );
    }

    public static final StreamCodec<ByteBuf, PlayerSubclassData> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public PlayerSubclassData decode(ByteBuf buf) {
            PlayerSubclassData d = new PlayerSubclassData();
            d.activeSubclass = ResourceLocation.STREAM_CODEC.decode(buf);
            int uCount = Math.clamp(ByteBufCodecs.VAR_INT.decode(buf), 0, 32);
            d.unlockedSubclasses.clear();
            for (int i = 0; i < uCount; i++) {
                d.unlockedSubclasses.add(ResourceLocation.STREAM_CODEC.decode(buf));
            }
            int lCount = Math.clamp(ByteBufCodecs.VAR_INT.decode(buf), 0, 32);
            for (int i = 0; i < lCount; i++) {
                ResourceLocation k = ResourceLocation.STREAM_CODEC.decode(buf);
                SubclassLoadout v = SubclassLoadout.STREAM_CODEC.decode(buf);
                d.savedLoadouts.put(k, v);
            }
            for (int i = 0; i < 4; i++) {
                d.presets.set(i, PresetSlot.STREAM_CODEC.decode(buf));
            }
            d.activePreset = Math.clamp(ByteBufCodecs.VAR_INT.decode(buf), 0, 3);
            d.grenadeCdTicks = ByteBufCodecs.VAR_INT.decode(buf);
            d.grenadeMaxCdTicks = Math.max(1, ByteBufCodecs.VAR_INT.decode(buf));
            d.meleeCdTicks = ByteBufCodecs.VAR_INT.decode(buf);
            d.meleeMaxCdTicks = Math.max(1, ByteBufCodecs.VAR_INT.decode(buf));
            d.classCdTicks = ByteBufCodecs.VAR_INT.decode(buf);
            d.classMaxCdTicks = Math.max(1, ByteBufCodecs.VAR_INT.decode(buf));
            d.superEnergy = Math.clamp(ByteBufCodecs.VAR_INT.decode(buf), 0, 1000);
            d.lightTranscendence = Math.clamp(ByteBufCodecs.VAR_INT.decode(buf), 0, 1000);
            d.darkTranscendence = Math.clamp(ByteBufCodecs.VAR_INT.decode(buf), 0, 1000);
            d.superActiveTicks = Math.max(0, ByteBufCodecs.VAR_INT.decode(buf));
            d.superMaxTicks = Math.max(0, ByteBufCodecs.VAR_INT.decode(buf));
            d.transcendenceActiveTicks = Math.max(0, ByteBufCodecs.VAR_INT.decode(buf));
            d.transcendenceMaxTicks = Math.max(1, ByteBufCodecs.VAR_INT.decode(buf));
            return d;
        }

        @Override
        public void encode(ByteBuf buf, PlayerSubclassData d) {
            ResourceLocation.STREAM_CODEC.encode(buf, d.activeSubclass);
            ByteBufCodecs.VAR_INT.encode(buf, d.unlockedSubclasses.size());
            for (ResourceLocation rl : d.unlockedSubclasses) {
                ResourceLocation.STREAM_CODEC.encode(buf, rl);
            }
            ByteBufCodecs.VAR_INT.encode(buf, d.savedLoadouts.size());
            for (Map.Entry<ResourceLocation, SubclassLoadout> e : d.savedLoadouts.entrySet()) {
                ResourceLocation.STREAM_CODEC.encode(buf, e.getKey());
                SubclassLoadout.STREAM_CODEC.encode(buf, e.getValue());
            }
            for (int i = 0; i < 4; i++) {
                PresetSlot.STREAM_CODEC.encode(buf, d.presets.get(i));
            }
            ByteBufCodecs.VAR_INT.encode(buf, d.activePreset);
            ByteBufCodecs.VAR_INT.encode(buf, d.grenadeCdTicks);
            ByteBufCodecs.VAR_INT.encode(buf, d.grenadeMaxCdTicks);
            ByteBufCodecs.VAR_INT.encode(buf, d.meleeCdTicks);
            ByteBufCodecs.VAR_INT.encode(buf, d.meleeMaxCdTicks);
            ByteBufCodecs.VAR_INT.encode(buf, d.classCdTicks);
            ByteBufCodecs.VAR_INT.encode(buf, d.classMaxCdTicks);
            ByteBufCodecs.VAR_INT.encode(buf, d.superEnergy);
            ByteBufCodecs.VAR_INT.encode(buf, d.lightTranscendence);
            ByteBufCodecs.VAR_INT.encode(buf, d.darkTranscendence);
            ByteBufCodecs.VAR_INT.encode(buf, d.superActiveTicks);
            ByteBufCodecs.VAR_INT.encode(buf, d.superMaxTicks);
            ByteBufCodecs.VAR_INT.encode(buf, d.transcendenceActiveTicks);
            ByteBufCodecs.VAR_INT.encode(buf, d.transcendenceMaxTicks);
        }
    };

    private ResourceLocation activeSubclass = SubclassRegistry.SOLAR;
    private final Set<ResourceLocation> unlockedSubclasses = new LinkedHashSet<>();
    private final Map<ResourceLocation, SubclassLoadout> savedLoadouts = new LinkedHashMap<>();
    private final List<PresetSlot> presets = new ArrayList<>(4);
    private int activePreset = 0;

    private int grenadeCdTicks = 0;
    private int grenadeMaxCdTicks = 400;
    private int meleeCdTicks = 0;
    private int meleeMaxCdTicks = 280;
    private int classCdTicks = 0;
    private int classMaxCdTicks = 480;

    private int superEnergy = 0;
    private int lightTranscendence = 0;
    private int darkTranscendence = 0;
    private int superActiveTicks = 0;
    private int superMaxTicks = 0;
    private int transcendenceActiveTicks = 0;
    private int transcendenceMaxTicks = 360;

    public PlayerSubclassData() {
        for (SubclassDefinition def : SubclassRegistry.all()) {
            if (def.unlockedByDefault()) {
                unlockedSubclasses.add(def.id());
            }
            savedLoadouts.put(def.id(), def.createDefaultLoadout());
        }
        ResourceLocation[] defaultPresetOrder = {
                SubclassRegistry.SOLAR,
                SubclassRegistry.VOID,
                SubclassRegistry.STRAND,
                SubclassRegistry.PRISMATIC
        };
        for (int i = 0; i < 4; i++) {
            SubclassDefinition d = SubclassRegistry.getOrSolar(defaultPresetOrder[i]);
            presets.add(new PresetSlot(d.id(), d.createDefaultLoadout()));
        }
    }

    public PlayerSubclassData copy() {
        PlayerSubclassData c = new PlayerSubclassData();
        c.activeSubclass = this.activeSubclass;
        c.unlockedSubclasses.clear();
        c.unlockedSubclasses.addAll(this.unlockedSubclasses);
        c.savedLoadouts.clear();
        c.savedLoadouts.putAll(this.savedLoadouts);
        for (int i = 0; i < 4; i++) {
            c.presets.set(i, this.presets.get(i));
        }
        c.activePreset = this.activePreset;
        c.grenadeCdTicks = this.grenadeCdTicks;
        c.grenadeMaxCdTicks = this.grenadeMaxCdTicks;
        c.meleeCdTicks = this.meleeCdTicks;
        c.meleeMaxCdTicks = this.meleeMaxCdTicks;
        c.classCdTicks = this.classCdTicks;
        c.classMaxCdTicks = this.classMaxCdTicks;
        c.superEnergy = this.superEnergy;
        c.lightTranscendence = this.lightTranscendence;
        c.darkTranscendence = this.darkTranscendence;
        c.superActiveTicks = this.superActiveTicks;
        c.superMaxTicks = this.superMaxTicks;
        c.transcendenceActiveTicks = this.transcendenceActiveTicks;
        c.transcendenceMaxTicks = this.transcendenceMaxTicks;
        return c;
    }

    public ResourceLocation activeSubclass() { return activeSubclass; }
    public void setActiveSubclass(ResourceLocation id) { this.activeSubclass = id; }

    public SubclassDefinition activeDefinition() {
        return SubclassRegistry.getOrSolar(activeSubclass);
    }

    public SubclassLoadout activeLoadout() {
        SubclassDefinition def = activeDefinition();
        return savedLoadouts.computeIfAbsent(def.id(), k -> def.createDefaultLoadout());
    }

    public SubclassLoadout loadoutFor(ResourceLocation subclassId) {
        SubclassDefinition def = SubclassRegistry.getOrSolar(subclassId);
        return savedLoadouts.computeIfAbsent(def.id(), k -> def.createDefaultLoadout());
    }

    public void putLoadout(ResourceLocation subclassId, SubclassLoadout loadout) {
        savedLoadouts.put(subclassId, loadout);
    }

    public boolean isSubclassUnlocked(ResourceLocation id) {
        SubclassDefinition def = SubclassRegistry.get(id);
        return (def != null && def.unlockedByDefault()) || unlockedSubclasses.contains(id);
    }

    public void unlockSubclass(ResourceLocation id) {
        unlockedSubclasses.add(id);
    }

    public Set<ResourceLocation> unlockedSubclasses() { return unlockedSubclasses; }
    public List<PresetSlot> presets() { return presets; }
    public int activePreset() { return activePreset; }
    public void setActivePreset(int idx) { this.activePreset = Math.clamp(idx, 0, 3); }

    public void saveToPreset(int idx) {
        int clamped = Math.clamp(idx, 0, 3);
        presets.set(clamped, new PresetSlot(activeSubclass, activeLoadout()));
        this.activePreset = clamped;
    }

    public int grenadeCdTicks() { return grenadeCdTicks; }
    public int grenadeMaxCdTicks() { return grenadeMaxCdTicks; }
    public void setGrenadeCooldown(int ticks, int maxTicks) {
        this.grenadeCdTicks = Math.max(0, ticks);
        this.grenadeMaxCdTicks = Math.max(1, maxTicks);
    }
    public void setGrenadeCdTicks(int ticks) { this.grenadeCdTicks = Math.max(0, ticks); }

    public int meleeCdTicks() { return meleeCdTicks; }
    public int meleeMaxCdTicks() { return meleeMaxCdTicks; }
    public void setMeleeCooldown(int ticks, int maxTicks) {
        this.meleeCdTicks = Math.max(0, ticks);
        this.meleeMaxCdTicks = Math.max(1, maxTicks);
    }
    public void setMeleeCdTicks(int ticks) { this.meleeCdTicks = Math.max(0, ticks); }

    public int classCdTicks() { return classCdTicks; }
    public int classMaxCdTicks() { return classMaxCdTicks; }
    public void setClassCooldown(int ticks, int maxTicks) {
        this.classCdTicks = Math.max(0, ticks);
        this.classMaxCdTicks = Math.max(1, maxTicks);
    }
    public void setClassCdTicks(int ticks) { this.classCdTicks = Math.max(0, ticks); }

    public int superEnergy() { return superEnergy; }
    public void setSuperEnergy(int value) { this.superEnergy = Math.clamp(value, 0, 1000); }

    public int lightTranscendence() { return lightTranscendence; }
    public void setLightTranscendence(int value) { this.lightTranscendence = Math.clamp(value, 0, 1000); }

    public int darkTranscendence() { return darkTranscendence; }
    public void setDarkTranscendence(int value) { this.darkTranscendence = Math.clamp(value, 0, 1000); }

    public int superActiveTicks() { return superActiveTicks; }
    public int superMaxTicks() { return superMaxTicks; }
    public void setSuperActive(int remaining, int max) {
        this.superActiveTicks = Math.max(0, remaining);
        this.superMaxTicks = Math.max(0, max);
    }

    public int transcendenceActiveTicks() { return transcendenceActiveTicks; }
    public int transcendenceMaxTicks() { return transcendenceMaxTicks; }
    public void setTranscendenceActive(int remaining, int max) {
        this.transcendenceActiveTicks = Math.max(0, remaining);
        this.transcendenceMaxTicks = Math.max(1, max);
    }

    public boolean isMidSuper() { return superActiveTicks > 0; }
    public boolean isTranscendent() { return transcendenceActiveTicks > 0; }
    public boolean canActivateTranscendence() {
        return activeDefinition().isSynthesis()
                && !isTranscendent()
                && lightTranscendence >= 1000
                && darkTranscendence >= 1000;
    }
}
