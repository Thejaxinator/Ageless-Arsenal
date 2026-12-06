package com.jax.destiny2mc.progression;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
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
 * Typed NeoForge 1.21.1 DataComponentType registrations for Destiny D1 Node-by-Node Leveling,
 * Variable 1-4 Per-Column Randomized Perks, Warframe Rank 0-30 Mod Capacity, Item Lock protection,
 * Polarization, PolarityMask, PinnedNodes, GildedMasterworkStat, CatalystState,
 * DurabilityState (Fouling), Armor Rank 0-20, Volatile Exotic Engram Rituals, and Telemetry Cores.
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

    /**
     * Per-weapon variable-depth randomized perk matrix across 6 columns (`0..5`):
     * - Lower tiers (Common/Uncommon/Rare) roll `1-2` distinct perks per column.
     * - Legendary, SIVA & Exotic tiers roll `2-4` distinct perks per column.
     * - `selectedRowsPacked` packs 3 bits per column (`(selectedRowsPacked >>> (slot * 3)) & 7`) for row `0..3`.
     * - Seamlessly migrates any legacy `up`/`down` saves on load.
     */
    public record WeaponPerkRollData(List<List<Integer>> columns, int selectedRowsPacked) {
        public WeaponPerkRollData {
            List<List<Integer>> clean = new ArrayList<>(6);
            for (int i = 0; i < 6; i++) {
                List<Integer> src = (columns != null && i < columns.size() && columns.get(i) != null && !columns.get(i).isEmpty())
                        ? columns.get(i)
                        : List.of(i == 4 ? 501 : (i == 5 ? 601 : (101 + i * 100)));
                int lim = Math.min(4, src.size());
                clean.add(List.copyOf(src.subList(0, lim)));
            }
            columns = List.copyOf(clean);
        }

        private static WeaponPerkRollData fromDecoded(List<List<Integer>> cols, List<Integer> legacyUp,
                                                      List<Integer> legacyDown, int sel) {
            if (cols != null && cols.size() == 6) {
                return new WeaponPerkRollData(cols, sel);
            }
            List<List<Integer>> migrated = new ArrayList<>(6);
            int packed = 0;
            for (int s = 0; s < 6; s++) {
                int u = (legacyUp != null && s < legacyUp.size()) ? legacyUp.get(s) : (101 + s * 100);
                int d = (legacyDown != null && s < legacyDown.size()) ? legacyDown.get(s) : (102 + s * 100);
                migrated.add(u == d ? List.of(u) : List.of(u, d));
                int legacyBit = (sel >>> s) & 1;
                packed |= (legacyBit << (s * 3));
            }
            return new WeaponPerkRollData(migrated, packed);
        }

        public static final Codec<WeaponPerkRollData> CODEC = RecordCodecBuilder.create(inst -> inst.group(
                Codec.INT.listOf().listOf().optionalFieldOf("cols", List.of()).forGetter(WeaponPerkRollData::columns),
                Codec.INT.listOf().optionalFieldOf("up", List.of()).forGetter(d -> List.of()),
                Codec.INT.listOf().optionalFieldOf("down", List.of()).forGetter(d -> List.of()),
                Codec.INT.optionalFieldOf("sel", 0).forGetter(WeaponPerkRollData::selectedRowsPacked)
        ).apply(inst, WeaponPerkRollData::fromDecoded));

        public static final StreamCodec<ByteBuf, WeaponPerkRollData> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()).apply(ByteBufCodecs.list()), WeaponPerkRollData::columns,
                ByteBufCodecs.VAR_INT, WeaponPerkRollData::selectedRowsPacked,
                WeaponPerkRollData::new
        );

        public List<Integer> column(int slot) {
            if (slot < 0 || slot >= columns.size()) return List.of(0);
            return columns.get(slot);
        }

        public int columnSize(int slot) {
            return column(slot).size();
        }

        public int maxColumnDepth() {
            int max = 1;
            for (List<Integer> col : columns) {
                if (col.size() > max) max = col.size();
            }
            return max;
        }

        public int totalPerkNodes() {
            int sum = 0;
            for (List<Integer> col : columns) sum += col.size();
            return sum;
        }

        public int perkAt(int slot, int row) {
            List<Integer> col = column(slot);
            if (col.isEmpty()) return 0;
            return col.get(Math.clamp(row, 0, col.size() - 1));
        }

        public int selectedRow(int slot) {
            if (slot < 0 || slot >= 6) return 0;
            int raw = (selectedRowsPacked >>> (slot * 3)) & 7;
            return Math.clamp(raw, 0, Math.max(0, columnSize(slot) - 1));
        }

        public int activeChoice(int slot) {
            return perkAt(slot, selectedRow(slot));
        }

        public WeaponPerkRollData withSelectedRow(int slot, int row) {
            if (slot < 0 || slot >= 6) return this;
            int clamped = Math.clamp(row, 0, Math.max(0, columnSize(slot) - 1));
            int shift = slot * 3;
            int nextPacked = (selectedRowsPacked & ~(7 << shift)) | ((clamped & 7) << shift);
            return new WeaponPerkRollData(columns, nextPacked);
        }

        public WeaponPerkRollData withColumn(int slot, List<Integer> newOptions, int newSelectedRow) {
            if (slot < 0 || slot >= 6 || newOptions == null || newOptions.isEmpty()) return this;
            List<List<Integer>> nextCols = new ArrayList<>(columns);
            nextCols.set(slot, List.copyOf(newOptions.subList(0, Math.min(4, newOptions.size()))));
            int clamped = Math.clamp(newSelectedRow, 0, Math.max(0, nextCols.get(slot).size() - 1));
            int shift = slot * 3;
            int nextPacked = (selectedRowsPacked & ~(7 << shift)) | ((clamped & 7) << shift);
            return new WeaponPerkRollData(nextCols, nextPacked);
        }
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

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<WeaponPerkRollData>> WEAPON_PERK_ROLL =
            DATA_COMPONENTS.registerComponentType("weapon_perk_roll", b -> b
                    .persistent(WeaponPerkRollData.CODEC)
                    .networkSynchronized(WeaponPerkRollData.STREAM_CODEC));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> ITEM_LOCKED =
            DATA_COMPONENTS.registerComponentType("item_locked", b -> b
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
        return stack == null || stack.isEmpty() ? 0 : Math.clamp(stack.getOrDefault(WEAPON_RANK.get(), 0), 0, 64);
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

    public static boolean isItemLocked(ItemStack stack) {
        return stack != null && !stack.isEmpty() && Boolean.TRUE.equals(stack.get(ITEM_LOCKED.get()));
    }

    public static Optional<WeaponPerkRollData> getWeaponPerkRoll(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return Optional.empty();
        return Optional.ofNullable(stack.get(WEAPON_PERK_ROLL.get()));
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
