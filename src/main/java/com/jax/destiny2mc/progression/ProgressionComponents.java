package com.jax.destiny2mc.progression;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.Optional;
import java.util.function.UnaryOperator;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Typed NeoForge 1.21.1 DataComponentType registrations for Weapon Rank 0-30, Polarization,
 * PolarityMask, PinnedNodes, GildedMasterworkStat, CatalystState, DurabilityState (Fouling),
 * Armor Rank 0-20, Volatile Exotic Engram Rituals, and Telemetry Cores.
 * All mutations operate via stack.copy() before applying component patches.
 */
public final class ProgressionComponents {
    public static final String MOD_ID = "destiny2mc";

    public static final DeferredRegister.DataComponents DATA_COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, MOD_ID);

    public enum SlotPolarity {
        NONE(0, "None"),
        VAZARIN(1, "Vazarin"),
        MADURAI(2, "Madurai"),
        NARAMON(3, "Naramon");

        public final int code;
        public final String label;

        SlotPolarity(int code, String label) {
            this.code = code;
            this.label = label;
        }

        public static SlotPolarity byCode(int code) {
            return switch (code & 3) {
                case 1 -> VAZARIN;
                case 2 -> MADURAI;
                case 3 -> NARAMON;
                default -> NONE;
            };
        }
    }

    public record CatalystData(boolean installed, boolean unlocked, int masteryKills) {
        public static final CatalystData NONE = new CatalystData(false, false, 0);

        public static final Codec<CatalystData> CODEC = RecordCodecBuilder.create(inst -> inst.group(
                Codec.BOOL.optionalFieldOf("installed", false).forGetter(CatalystData::installed),
                Codec.BOOL.optionalFieldOf("unlocked", false).forGetter(CatalystData::unlocked),
                Codec.INT.optionalFieldOf("kills", 0).forGetter(CatalystData::masteryKills)
        ).apply(inst, CatalystData::new));

        public static final StreamCodec<ByteBuf, CatalystData> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.BOOL, CatalystData::installed,
                ByteBufCodecs.BOOL, CatalystData::unlocked,
                ByteBufCodecs.VAR_INT, CatalystData::masteryKills,
                CatalystData::new
        );
    }

    public record EngramRitualData(boolean stabilized, String activeRitual, int progressTicks) {
        public static final EngramRitualData VOLATILE = new EngramRitualData(false, "", 0);
        public static final EngramRitualData STABILIZED = new EngramRitualData(true, "complete", 0);

        public static final Codec<EngramRitualData> CODEC = RecordCodecBuilder.create(inst -> inst.group(
                Codec.BOOL.optionalFieldOf("stabilized", false).forGetter(EngramRitualData::stabilized),
                Codec.STRING.optionalFieldOf("ritual", "").forGetter(EngramRitualData::activeRitual),
                Codec.INT.optionalFieldOf("ticks", 0).forGetter(EngramRitualData::progressTicks)
        ).apply(inst, EngramRitualData::new));

        public static final StreamCodec<ByteBuf, EngramRitualData> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.BOOL, EngramRitualData::stabilized,
                ByteBufCodecs.STRING_UTF8, EngramRitualData::activeRitual,
                ByteBufCodecs.VAR_INT, EngramRitualData::progressTicks,
                EngramRitualData::new
        );
    }

    public record TelemetryCoreData(String archetypeKey, String sourceWeaponName, long storedXp) {
        public static final TelemetryCoreData EMPTY = new TelemetryCoreData("auto", "Calibrated Frame", 250L);

        public static final Codec<TelemetryCoreData> CODEC = RecordCodecBuilder.create(inst -> inst.group(
                Codec.STRING.fieldOf("archetype").forGetter(TelemetryCoreData::archetypeKey),
                Codec.STRING.optionalFieldOf("source", "Weapon").forGetter(TelemetryCoreData::sourceWeaponName),
                Codec.LONG.fieldOf("xp").forGetter(TelemetryCoreData::storedXp)
        ).apply(inst, TelemetryCoreData::new));

        public static final StreamCodec<ByteBuf, TelemetryCoreData> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, TelemetryCoreData::archetypeKey,
                ByteBufCodecs.STRING_UTF8, TelemetryCoreData::sourceWeaponName,
                ByteBufCodecs.VAR_LONG, TelemetryCoreData::storedXp,
                TelemetryCoreData::new
        );
    }

    // --- Weapon Progression & Maintenance DataComponents ---
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> WEAPON_RANK =
            DATA_COMPONENTS.registerComponentType("weapon_rank", b -> b
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.VAR_INT));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Long>> CURRENT_XP =
            DATA_COMPONENTS.registerComponentType("current_xp", b -> b
                    .persistent(Codec.LONG)
                    .networkSynchronized(ByteBufCodecs.VAR_LONG));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> POLARIZATION_COUNT =
            DATA_COMPONENTS.registerComponentType("polarization_count", b -> b
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.VAR_INT));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> POLARITY_MASK =
            DATA_COMPONENTS.registerComponentType("polarity_mask", b -> b
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.VAR_INT));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<List<String>>> PINNED_NODES =
            DATA_COMPONENTS.registerComponentType("pinned_nodes", b -> b
                    .persistent(Codec.STRING.listOf())
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list())));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Optional<String>>> GILDED_MASTERWORK_STAT =
            DATA_COMPONENTS.registerComponentType("gilded_masterwork_stat", b -> b
                    .persistent(Codec.STRING.optionalFieldOf("stat").codec())
                    .networkSynchronized(ByteBufCodecs.optional(ByteBufCodecs.STRING_UTF8)));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<CatalystData>> CATALYST_STATE =
            DATA_COMPONENTS.registerComponentType("catalyst_state", b -> b
                    .persistent(CatalystData.CODEC)
                    .networkSynchronized(CatalystData.STREAM_CODEC));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Float>> DURABILITY_STATE =
            DATA_COMPONENTS.registerComponentType("durability_state", b -> b
                    .persistent(Codec.FLOAT)
                    .networkSynchronized(ByteBufCodecs.FLOAT));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> JAMMED_STATE =
            DATA_COMPONENTS.registerComponentType("jammed_state", b -> b
                    .persistent(Codec.BOOL)
                    .networkSynchronized(ByteBufCodecs.BOOL));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> EXOTIC_AWAKENED =
            DATA_COMPONENTS.registerComponentType("exotic_awakened", b -> b
                    .persistent(Codec.BOOL)
                    .networkSynchronized(ByteBufCodecs.BOOL));

    // --- Armor Progression DataComponents ---
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> ARMOR_RANK =
            DATA_COMPONENTS.registerComponentType("armor_rank", b -> b
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.VAR_INT));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Long>> ARMOR_XP =
            DATA_COMPONENTS.registerComponentType("armor_xp", b -> b
                    .persistent(Codec.LONG)
                    .networkSynchronized(ByteBufCodecs.VAR_LONG));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> ARMOR_POLARIZATIONS =
            DATA_COMPONENTS.registerComponentType("armor_polarizations", b -> b
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.VAR_INT));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<List<String>>> ARMOR_TUNING_NODES =
            DATA_COMPONENTS.registerComponentType("armor_tuning_nodes", b -> b
                    .persistent(Codec.STRING.listOf())
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list())));

    // --- Engram & Telemetry DataComponents ---
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<EngramRitualData>> ENGRAM_RITUAL =
            DATA_COMPONENTS.registerComponentType("engram_ritual", b -> b
                    .persistent(EngramRitualData.CODEC)
                    .networkSynchronized(EngramRitualData.STREAM_CODEC));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<TelemetryCoreData>> TELEMETRY_CORE_DATA =
            DATA_COMPONENTS.registerComponentType("telemetry_core_data", b -> b
                    .persistent(TelemetryCoreData.CODEC)
                    .networkSynchronized(TelemetryCoreData.STREAM_CODEC));

    private ProgressionComponents() {}

    public static void register(IEventBus modEventBus) {
        DATA_COMPONENTS.register(modEventBus);
    }

    /** Safely mutates a stack via .copy() and applies the resulting component patch in place. */
    public static <T> void mutateCopy(ItemStack liveStack, DataComponentType<T> type, T newValue) {
        if (liveStack == null || liveStack.isEmpty()) return;
        ItemStack copy = liveStack.copy();
        copy.set(type, newValue);
        liveStack.applyComponents(copy.getComponentsPatch());
    }

    public static <T> ItemStack copiedWith(ItemStack source, DataComponentType<T> type, T newValue) {
        if (source == null || source.isEmpty()) return ItemStack.EMPTY;
        ItemStack copy = source.copy();
        copy.set(type, newValue);
        return copy;
    }

    public static <T> void updateCopy(ItemStack liveStack, DataComponentType<T> type, T defaultVal, UnaryOperator<T> updater) {
        if (liveStack == null || liveStack.isEmpty()) return;
        T current = liveStack.getOrDefault(type, defaultVal);
        mutateCopy(liveStack, type, updater.apply(current));
    }

    public static int getWeaponRank(ItemStack stack) {
        return stack == null || stack.isEmpty() ? 0 : Math.clamp(stack.getOrDefault(WEAPON_RANK.get(), 0), 0, 30);
    }

    public static long getWeaponXp(ItemStack stack) {
        return stack == null || stack.isEmpty() ? 0L : Math.max(0L, stack.getOrDefault(CURRENT_XP.get(), 0L));
    }

    public static int getPolarizationCount(ItemStack stack) {
        return stack == null || stack.isEmpty() ? 0 : Math.max(0, stack.getOrDefault(POLARIZATION_COUNT.get(), 0));
    }

    public static int getPolarityMask(ItemStack stack) {
        return stack == null || stack.isEmpty() ? 0 : stack.getOrDefault(POLARITY_MASK.get(), 0);
    }

    public static SlotPolarity getSlotPolarity(ItemStack stack, int slotIndex) {
        if (slotIndex < 0 || slotIndex >= 8) return SlotPolarity.NONE;
        int mask = getPolarityMask(stack);
        return SlotPolarity.byCode((mask >>> (slotIndex * 2)) & 3);
    }

    public static int setSlotPolarityInMask(int mask, int slotIndex, SlotPolarity polarity) {
        if (slotIndex < 0 || slotIndex >= 8) return mask;
        int shift = slotIndex * 2;
        int cleared = mask & ~(3 << shift);
        return cleared | ((polarity.code & 3) << shift);
    }

    public static List<String> getPinnedNodes(ItemStack stack) {
        return stack == null || stack.isEmpty() ? List.of() : stack.getOrDefault(PINNED_NODES.get(), List.of());
    }

    public static Optional<String> getGildedStat(ItemStack stack) {
        return stack == null || stack.isEmpty() ? Optional.empty() : stack.getOrDefault(GILDED_MASTERWORK_STAT.get(), Optional.empty());
    }

    public static CatalystData getCatalyst(ItemStack stack) {
        return stack == null || stack.isEmpty() ? CatalystData.NONE : stack.getOrDefault(CATALYST_STATE.get(), CatalystData.NONE);
    }

    public static float getDurabilityState(ItemStack stack) {
        return stack == null || stack.isEmpty() ? 1.0f : Math.clamp(stack.getOrDefault(DURABILITY_STATE.get(), 1.0f), 0.0f, 1.0f);
    }

    public static boolean isJammed(ItemStack stack) {
        return stack != null && !stack.isEmpty() && Boolean.TRUE.equals(stack.get(JAMMED_STATE.get()));
    }

    public static boolean isExoticAwakened(ItemStack stack) {
        return stack != null && !stack.isEmpty() && Boolean.TRUE.equals(stack.get(EXOTIC_AWAKENED.get()));
    }

    public static int getArmorRank(ItemStack stack) {
        return stack == null || stack.isEmpty() ? 0 : Math.clamp(stack.getOrDefault(ARMOR_RANK.get(), 0), 0, 20);
    }

    public static long getArmorXp(ItemStack stack) {
        return stack == null || stack.isEmpty() ? 0L : Math.max(0L, stack.getOrDefault(ARMOR_XP.get(), 0L));
    }

    public static int getArmorPolarizations(ItemStack stack) {
        return stack == null || stack.isEmpty() ? 0 : Math.max(0, stack.getOrDefault(ARMOR_POLARIZATIONS.get(), 0));
    }

    public static List<String> getArmorTuningNodes(ItemStack stack) {
        return stack == null || stack.isEmpty() ? List.of() : stack.getOrDefault(ARMOR_TUNING_NODES.get(), List.of());
    }
}
