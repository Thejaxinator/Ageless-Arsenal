package com.jax.destiny2mc.binder;

import com.jax.destiny2mc.ageless.materials.FactionComponents;
import com.jax.destiny2mc.binder.progression.CareerProgress;
import com.jax.destiny2mc.gunsmith.GunsmithRecipes;
import com.jax.destiny2mc.progression.PlayerWallet;
import com.jax.destiny2mc.tenno.abilities.WarframeAbilityId;
import com.jax.destiny2mc.tenno.abilities.WarframeAbilityState;
import com.jax.destiny2mc.weapon.ServerBallisticsEngine;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Character ability ledger with Tiered Paracausal Level gating (Tiers 1..5),
 * pure cooldown-based casting (max 80s base cooldown on Supers, no separate Super Energy meter),
 * 4 generic active slots (slot 0..3) + 2 passive Aspect/Glide slots (slot 4..5),
 * Ability Upgrades (Rank I..III), and 4 Swappable Loadout Sets (Set A..D).
 */
@EventBusSubscriber(modid = "destiny2mc")
public final class BinderState {
    public static final int MAX_SUPER_ENERGY = 1000;
    private static final String LEDGER = "AgelessEnergyBinder", OWNED = "Unlocked", CLOCKS = "ReadyAt",
            RANKS = "AbilityRanks", PRESETS = "LoadoutPresets", ACTIVE_PRESET = "ActivePreset",
            CREATIVE_FREE = "CreativeNoCost";
    private static final ResourceLocation BINDER = id("energy_binder");
    private static final ResourceLocation DECODER = id("cryptarch_decoder");
    private static final ResourceLocation FOUNDRY_FUI = id("gunsmith_fui_workbench");
    private static final ResourceLocation FOUNDRY_MC = id("gunsmith_mc_workbench");
    private static final ResourceLocation MOTE = id("mote_of_light");
    private static final Map<UUID, Session> SESSIONS = new HashMap<>();

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("destiny2mc", path);
    }

    private static final class Session {
        GlobalPos station;
        long lastRefresh = -100, window = -1;
        int budget, motes = -1, levels = -1, careerLevel = -1;
        boolean creativeFree = false;
    }

    private static Session session(ServerPlayer p) {
        return SESSIONS.computeIfAbsent(p.getUUID(), key -> new Session());
    }

    private static long now(ServerPlayer p) {
        return p.serverLevel().getServer().overworld().getGameTime();
    }

    private static String key(int slot) {
        return "Slot" + slot;
    }

    private static CompoundTag section(CompoundTag root, String key) {
        if (!root.contains(key, Tag.TAG_COMPOUND)) root.put(key, new CompoundTag());
        return root.getCompound(key);
    }

    private static CompoundTag ledger(Player p) {
        return section(p.getPersistentData(), LEDGER);
    }

    private static boolean owns(CompoundTag ledger, String id) {
        return ledger.getCompound(OWNED).getBoolean(id);
    }

    /** Retained at MAX_SUPER_ENERGY for wire compatibility; Supers use pure cooldowns (<= 80s). */
    public static int getSuperEnergy(Player p) {
        return MAX_SUPER_ENERGY;
    }

    public static void setSuperEnergy(ServerPlayer p, int value) {
        if (p != null && value >= MAX_SUPER_ENERGY) {
            resetAllCooldowns(p);
        }
    }

    /**
     * Converts former Super-energy combat hooks (Orbs of Power, Celestial Nighthawk kills,
     * Knock 'Em Down, Ignitions, Thresh, and final blows) directly into cooldown tick reduction
     * across equipped Supers and active abilities.
     */
    public static void addSuperEnergy(ServerPlayer p, int delta) {
        if (p == null || delta < 20) return;
        CompoundTag d = ledger(p);
        CompoundTag clocks = section(d, CLOCKS);
        long tick = now(p);
        boolean shavedSuper = false;
        boolean changed = false;

        int superTicks = Math.max(8, delta / 2);
        for (int i = 0; i < 4; i++) {
            BinderAbility a = BinderCatalog.get(equipped(d, i));
            if (a != null && AbilityTierSystem.isSuper(a)) {
                long readyAt = clocks.getLong(a.id());
                if (readyAt > tick) {
                    long nextReady = Math.max(tick, readyAt - superTicks);
                    if (nextReady <= tick) clocks.remove(a.id());
                    else clocks.putLong(a.id(), nextReady);
                    shavedSuper = true;
                    changed = true;
                }
            }
        }
        if (!shavedSuper) {
            int abTicks = Math.max(4, delta / 5);
            for (int i = 0; i < 4; i++) {
                BinderAbility a = BinderCatalog.get(equipped(d, i));
                if (a != null) {
                    long readyAt = clocks.getLong(a.id());
                    if (readyAt > tick) {
                        long nextReady = Math.max(tick, readyAt - abTicks);
                        if (nextReady <= tick) clocks.remove(a.id());
                        else clocks.putLong(a.id(), nextReady);
                        changed = true;
                    }
                }
            }
        }
        if (changed) {
            syncPlayer(p);
        }
    }

    public static void resetAllCooldowns(ServerPlayer p) {
        if (p == null) return;
        CompoundTag d = ledger(p);
        d.put(CLOCKS, new CompoundTag());
        WarframeAbilityState wf = WarframeAbilityState.get(p.getUUID());
        for (WarframeAbilityId id : WarframeAbilityId.values()) {
            wf.setCooldown(id, 0);
        }
        wf.addEnergy(1000f);
        syncPlayer(p);
    }

    public static boolean isCreativeFreeCosts(Player p) {
        return p != null && p.isCreative() && ledger(p).getBoolean(CREATIVE_FREE);
    }

    public static String toggleCreativeFree(ServerPlayer p) {
        if (p == null || !p.isCreative()) {
            return "Creative Mode is required to toggle Binder Cost Bypass.";
        }
        CompoundTag d = ledger(p);
        boolean next = !d.getBoolean(CREATIVE_FREE);
        d.putBoolean(CREATIVE_FREE, next);
        ServerBallisticsEngine.playSound(p.level(), p.getX(), p.getY(), p.getZ(),
                "ui.button.click", 0.75f, next ? 1.45f : 0.95f);
        return next
                ? "Free Costs ON: All Unlock, Upgrade & Tier Gates Disabled."
                : "Free Costs OFF: Standard Progression Costs & Tier Gates Active.";
    }

    public static int rankOf(Player p, String id) {
        if (p == null || id == null || id.isEmpty()) return 1;
        CompoundTag d = ledger(p);
        if (!owns(d, id)) return 0;
        return Math.clamp(d.getCompound(RANKS).getInt(id) == 0 ? 1 : d.getCompound(RANKS).getInt(id), 1, AbilityTierSystem.MAX_RANK);
    }

    public static boolean hasPassive(ServerPlayer p, String id) {
        if (id == null || id.isEmpty()) return false;
        var d = ledger(p);
        return owns(d, id) && (id.equals(d.getString(key(4))) || id.equals(d.getString(key(5))));
    }

    public static List<String> passives(ServerPlayer p) {
        var d = ledger(p);
        return List.of(equipped(d, 4), equipped(d, 5));
    }

    private static String equipped(CompoundTag d, int slot) {
        String id = d.getString(key(slot));
        BinderAbility a = BinderCatalog.get(id);
        return a != null && a.isPassive() == (slot >= 4) && owns(d, id) ? id : "";
    }

    private static void ensurePresetsInitialized(CompoundTag d) {
        CompoundTag presets = section(d, PRESETS);
        if (!presets.contains("P0", Tag.TAG_COMPOUND)) {
            CompoundTag p0 = section(presets, "P0");
            for (int i = 0; i < 6; i++) {
                p0.putString(key(i), equipped(d, i));
            }
        }
        for (int p = 0; p < AbilityTierSystem.PRESET_COUNT; p++) {
            section(presets, "P" + p);
        }
    }

    private static void mirrorEquippedIntoPreset(CompoundTag d, int presetIdx) {
        ensurePresetsInitialized(d);
        int idx = Math.clamp(presetIdx, 0, AbilityTierSystem.PRESET_COUNT - 1);
        CompoundTag pTag = section(section(d, PRESETS), "P" + idx);
        for (int i = 0; i < 6; i++) {
            pTag.putString(key(i), equipped(d, i));
        }
    }

    private static List<List<String>> readPresets(CompoundTag d) {
        ensurePresetsInitialized(d);
        CompoundTag presets = section(d, PRESETS);
        List<List<String>> out = new ArrayList<>(AbilityTierSystem.PRESET_COUNT);
        for (int p = 0; p < AbilityTierSystem.PRESET_COUNT; p++) {
            CompoundTag pTag = section(presets, "P" + p);
            List<String> row = new ArrayList<>(6);
            for (int k = 0; k < 6; k++) {
                String aid = pTag.getString(key(k));
                BinderAbility ab = BinderCatalog.get(aid);
                row.add(ab != null && ab.isPassive() == (k >= 4) && owns(d, aid) ? aid : "");
            }
            out.add(List.copyOf(row));
        }
        return List.copyOf(out);
    }

    public static boolean refreshMelee(ServerPlayer p) {
        var d = ledger(p);
        var clocks = section(d, CLOCKS);
        for (int i = 0; i < 4; i++) {
            var a = BinderCatalog.get(equipped(d, i));
            if (a != null && a.category().equalsIgnoreCase("melee") && clocks.getLong(a.id()) > now(p)) {
                clocks.remove(a.id());
                syncPlayer(p);
                return true;
            }
        }
        for (int i = 0; i < 4; i++) {
            var a = BinderCatalog.get(equipped(d, i));
            if (a != null && i == 1 && clocks.getLong(a.id()) > now(p)) {
                clocks.remove(a.id());
                syncPlayer(p);
                return true;
            }
        }
        return false;
    }

    public static boolean refreshMeleeIfChance(ServerPlayer p, float chance) {
        if (p == null || p.getRandom().nextFloat() >= chance) return false;
        return refreshMelee(p);
    }

    public static void syncPlayer(ServerPlayer p) {
        if (p != null) send(p, "", false);
    }

    private static Item mote() {
        return BuiltInRegistries.ITEM.get(MOTE);
    }

    private static int motes(ServerPlayer p) {
        var inventory = p.getInventory();
        Item currency = mote();
        int count = 0;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            var stack = inventory.getItem(i);
            if (stack.is(currency)) count += stack.getCount();
        }
        return count;
    }

    public static BinderSnapshot snapshot(ServerPlayer p) {
        return snapshot(p, "");
    }

    private static BinderSnapshot snapshot(ServerPlayer p, String message) {
        var d = ledger(p);
        ensurePresetsInitialized(d);
        var clocks = d.getCompound(CLOCKS);
        var rankTag = d.getCompound(RANKS);
        var owned = new LinkedHashSet<String>();
        var ready = new LinkedHashMap<String, Long>();
        var ranks = new LinkedHashMap<String, Integer>();
        long current = now(p);
        for (var a : BinderCatalog.all()) {
            if (owns(d, a.id())) {
                owned.add(a.id());
                int r = Math.clamp(rankTag.getInt(a.id()) == 0 ? 1 : rankTag.getInt(a.id()), 1, AbilityTierSystem.MAX_RANK);
                ranks.put(a.id(), r);
            }
            if (clocks.getLong(a.id()) > current) ready.put(a.id(), clocks.getLong(a.id()));
        }
        var active = new ArrayList<String>();
        for (int i = 0; i < 4; i++) active.add(equipped(d, i));
        int activePreset = Math.clamp(d.getInt(ACTIVE_PRESET), 0, AbilityTierSystem.PRESET_COUNT - 1);
        return new BinderSnapshot(
                owned, active, passives(p), ready, ranks,
                activePreset, readPresets(d), CareerProgress.level(p),
                motes(p), p.experienceLevel, isCreativeFreeCosts(p), message
        );
    }

    private static void send(ServerPlayer p, String message, boolean open) {
        if (p instanceof FakePlayer) return;
        var snapshot = snapshot(p, message);
        var session = session(p);
        session.motes = snapshot.motes();
        session.levels = snapshot.levels();
        session.careerLevel = snapshot.careerLevel();
        session.creativeFree = snapshot.creativeNoCost();
        PacketDistributor.sendToPlayer(p, new BinderNetwork.Reply(snapshot, open));
    }

    private static boolean permitted(ServerPlayer p, GlobalPos bench) {
        if (bench != null && p.isAlive() && !p.isSpectator()
                && bench.dimension().equals(p.level().dimension())
                && p.canInteractWithBlock(bench.pos(), 2.5)) {
            ResourceLocation blockKey = BuiltInRegistries.BLOCK.getKey(p.level().getBlockState(bench.pos()).getBlock());
            if (BINDER.equals(blockKey) || DECODER.equals(blockKey) || FOUNDRY_FUI.equals(blockKey) || FOUNDRY_MC.equals(blockKey)) {
                return true;
            }
        }
        BlockPos origin = p.blockPosition();
        for (BlockPos check : BlockPos.betweenClosed(origin.offset(-4, -2, -4), origin.offset(4, 2, 4))) {
            ResourceLocation key = BuiltInRegistries.BLOCK.getKey(p.level().getBlockState(check).getBlock());
            if (BINDER.equals(key) || DECODER.equals(key) || FOUNDRY_FUI.equals(key) || FOUNDRY_MC.equals(key)) {
                return true;
            }
        }
        return false;
    }

    public static void open(ServerPlayer p, BlockPos pos) {
        var bench = GlobalPos.of(p.level().dimension(), pos.immutable());
        if (!permitted(p, bench)) return;
        session(p).station = bench;
        send(p, "Conduit Linked: Bind any unlocked active ability across the 4 Active Sockets.", true);
    }

    public static void openAtAnyStation(ServerPlayer p, BlockPos pos) {
        open(p, pos);
    }

    public static void grantUnlockDirect(ServerPlayer p, String id) {
        CompoundTag d = ledger(p);
        if ("all".equalsIgnoreCase(id)) {
            for (BinderAbility ab : BinderCatalog.all()) {
                section(d, OWNED).putBoolean(ab.id(), true);
                if (section(d, RANKS).getInt(ab.id()) == 0) section(d, RANKS).putInt(ab.id(), 1);
            }
        } else {
            BinderAbility ab = BinderCatalog.get(id);
            if (ab != null) {
                section(d, OWNED).putBoolean(ab.id(), true);
                if (section(d, RANKS).getInt(ab.id()) == 0) section(d, RANKS).putInt(ab.id(), 1);
            }
        }
        syncPlayer(p);
    }

    public static boolean unlockAltarAbilityWithSalvage(ServerPlayer p, String siteId) {
        CompoundTag d = ledger(p);
        int playerCareer = CareerProgress.level(p);
        boolean free = isCreativeFreeCosts(p);
        List<BinderAbility> unowned = new ArrayList<>();
        for (BinderAbility ab : BinderCatalog.all()) {
            if (!owns(d, ab.id()) && (free || playerCareer >= AbilityTierSystem.requiredCareerLevelForUnlock(ab))) {
                unowned.add(ab);
            }
        }
        if (unowned.isEmpty()) {
            p.displayClientMessage(Component.literal(
                    "All Codex abilities for Paracausal Level " + playerCareer + " are unlocked: level up via Combat & Bounties.")
                    .withStyle(ChatFormatting.AQUA), true);
            return false;
        }

        int moteCost = 6;
        int salvageCost = 4;
        Item salvage = FactionComponents.findAnySalvageInInventory(p);
        if (!free) {
            if (motes(p) < moteCost || salvage == null || GunsmithRecipes.countInInventory(p, salvage) < salvageCost) {
                p.displayClientMessage(Component.literal(
                        "Altar Codex Offering requires 6 Motes of Light and 4 Faction Salvage (Sneak + Use without Motes for info).")
                        .withStyle(ChatFormatting.YELLOW), true);
                return false;
            }
            GunsmithRecipes.consumeFromInventory(p, mote(), moteCost);
            GunsmithRecipes.consumeFromInventory(p, salvage, salvageCost);
        }

        BinderAbility unlocked = unowned.get(p.getRandom().nextInt(unowned.size()));
        section(d, OWNED).putBoolean(unlocked.id(), true);
        section(d, RANKS).putInt(unlocked.id(), 1);
        p.getInventory().setChanged();
        p.containerMenu.broadcastChanges();
        send(p, "Codex Unlocked: " + unlocked.name(), false);
        ServerBallisticsEngine.playSound(p.level(), p.getX(), p.getY(), p.getZ(), "ui.toast.challenge_complete", 0.9f, 1.3f);
        p.displayClientMessage(Component.literal(
                "Altar Codex Unlocked [" + unlocked.name() + "] (Tier " + AbilityTierSystem.tierRoman(AbilityTierSystem.tierOf(unlocked)) + ").")
                .withStyle(ChatFormatting.LIGHT_PURPLE), true);
        return true;
    }

    static void handle(ServerPlayer p, BinderNetwork.Request r) {
        var s = session(p);
        long tick = now(p);
        if (s.window != tick) { s.window = tick; s.budget = 0; }
        if (s.budget++ >= 12) return;
        if (r.op() == BinderNetwork.CLOSE) { s.station = null; return; }
        if (r.op() == BinderNetwork.REFRESH) {
            if (tick - s.lastRefresh >= 5) { s.lastRefresh = tick; send(p, "", false); }
            return;
        }
        if (r.op() == BinderNetwork.CAST) {
            String message = cast(p, r.slot());
            if (message != null) send(p, message, false);
            return;
        }
        if (r.op() == BinderNetwork.PURCHASE) { send(p, purchase(p, r.id()), false); return; }
        if (r.op() == BinderNetwork.EQUIP) { send(p, equip(p, r.id(), r.slot()), false); return; }
        if (r.op() == BinderNetwork.UPGRADE) { send(p, upgrade(p, r.id()), false); return; }
        if (r.op() == BinderNetwork.SAVE_PRESET) { send(p, savePreset(p, r.slot()), false); return; }
        if (r.op() == BinderNetwork.LOAD_PRESET) { send(p, loadPresetOnTheFly(p, r.slot()), false); return; }
        if (r.op() == BinderNetwork.CYCLE_PRESET) { send(p, cyclePresetOnTheFly(p), false); return; }
        if (r.op() == BinderNetwork.TOGGLE_CREATIVE_FREE) { send(p, toggleCreativeFree(p), false); }
    }

    public static String purchase(ServerPlayer p, String id) {
        if (!permitted(p, session(p).station) && !p.isCreative()) return "Stand near an Energy Binder or Foundry to unlock abilities.";
        var a = BinderCatalog.get(id);
        var d = ledger(p);
        if (a == null) return "Unknown ability.";
        if (owns(d, id)) return "Already unlocked.";
        boolean free = isCreativeFreeCosts(p);
        int reqCareer = AbilityTierSystem.requiredCareerLevelForUnlock(a);
        if (!free && CareerProgress.level(p) < reqCareer) {
            return "Requires Paracausal Level " + reqCareer + " (Tier " + AbilityTierSystem.tierRoman(AbilityTierSystem.tierOf(a)) + ").";
        }
        if (!free && (motes(p) < a.motes() || p.experienceLevel < a.levels())) {
            return "Requires " + a.motes() + " Motes of Light & " + a.levels() + " XP levels.";
        }
        if (!free) {
            int remaining = a.motes();
            var inventory = p.getInventory();
            Item currency = mote();
            for (int i = 0; i < inventory.getContainerSize() && remaining > 0; i++) {
                ItemStack stack = inventory.getItem(i);
                if (stack.is(currency)) {
                    int amount = Math.min(remaining, stack.getCount());
                    inventory.removeItem(i, amount);
                    remaining -= amount;
                }
            }
            if (remaining != 0) throw new IllegalStateException("Energy Binder currency count mismatch");
            p.giveExperienceLevels(-a.levels());
            inventory.setChanged();
            p.containerMenu.broadcastChanges();
        }
        section(d, OWNED).putBoolean(id, true);
        section(d, RANKS).putInt(id, 1);
        ServerBallisticsEngine.playSound(p.level(), p.getX(), p.getY(), p.getZ(), "block.enchantment_table.use", 0.9f, 1.25f);
        return "Unlocked " + a.name() + " (Tier " + AbilityTierSystem.tierRoman(AbilityTierSystem.tierOf(a)) + ", Rank I).";
    }

    public static String upgrade(ServerPlayer p, String id) {
        if (!permitted(p, session(p).station) && !p.isCreative()) return "Stand near an Energy Binder or Foundry to upgrade abilities.";
        var a = BinderCatalog.get(id);
        var d = ledger(p);
        if (a == null || !owns(d, id)) return "Unlock this ability before upgrading it.";
        int curRank = rankOf(p, id);
        if (curRank >= AbilityTierSystem.MAX_RANK) return a.name() + " is already Mastered (Rank III).";
        int nextRank = curRank + 1;
        boolean free = isCreativeFreeCosts(p);
        int reqCareer = AbilityTierSystem.requiredCareerLevelForUpgrade(a, nextRank);
        if (!free && CareerProgress.level(p) < reqCareer) {
            return "Requires Paracausal Level " + reqCareer + " for Rank " + AbilityTierSystem.rankRoman(nextRank) + ".";
        }
        int moteCost = AbilityTierSystem.upgradeMoteCost(a, nextRank);
        int glimCost = AbilityTierSystem.upgradeGlimmerCost(a, nextRank);
        int mcCost = AbilityTierSystem.upgradeModCompCost(a, nextRank);
        if (!free) {
            if (motes(p) < moteCost || !PlayerWallet.canAfford(p, glimCost, mcCost, 0, 0)) {
                return "Upgrade needs " + moteCost + " Motes, " + glimCost + "G" + (mcCost > 0 ? ", & " + mcCost + " Mod Comp." : ".");
            }
            GunsmithRecipes.consumeFromInventory(p, mote(), moteCost);
            PlayerWallet.spend(p, glimCost, mcCost, 0, 0);
            p.getInventory().setChanged();
            p.containerMenu.broadcastChanges();
        }
        section(d, RANKS).putInt(id, nextRank);
        ServerBallisticsEngine.playSound(p.level(), p.getX(), p.getY(), p.getZ(), "block.beacon.power_select", 0.9f, 1.45f);
        return "Upgraded " + a.name() + " to Rank " + AbilityTierSystem.rankRoman(nextRank)
                + " (-" + Math.round((1f - AbilityTierSystem.cooldownMultiplier(nextRank)) * 100) + "% CD, +"
                + Math.round((AbilityTierSystem.potencyMultiplier(nextRank) - 1f) * 100) + "% Potency).";
    }

    public static String equip(ServerPlayer p, String id, int slot) {
        if (slot < 0 || slot >= 6) return "Invalid slot.";
        var d = ledger(p);
        ensurePresetsInitialized(d);
        int activePreset = Math.clamp(d.getInt(ACTIVE_PRESET), 0, AbilityTierSystem.PRESET_COUNT - 1);
        if (id.isEmpty()) {
            d.remove(key(slot));
            mirrorEquippedIntoPreset(d, activePreset);
            return "Slot cleared (" + AbilityTierSystem.presetName(activePreset) + " updated).";
        }
        var a = BinderCatalog.get(id);
        if (a == null || !owns(d, id)) return "Unlock this ability first.";
        if (a.isPassive() != (slot >= 4)) return "Choose a matching slot.";
        if (a.isPassive()) {
            if (id.equals(d.getString(key(slot == 4 ? 5 : 4)))) d.remove(key(slot == 4 ? 5 : 4));
        } else {
            for (int other = 0; other < 4; other++) {
                if (other != slot && id.equals(d.getString(key(other)))) {
                    d.remove(key(other));
                }
            }
        }
        d.putString(key(slot), id);
        mirrorEquippedIntoPreset(d, activePreset);
        return a.name() + " bound to Socket " + (slot + 1) + " (" + AbilityTierSystem.presetName(activePreset) + ").";
    }

    public static String savePreset(ServerPlayer p, int presetIndex) {
        var d = ledger(p);
        int idx = Math.clamp(presetIndex, 0, AbilityTierSystem.PRESET_COUNT - 1);
        d.putInt(ACTIVE_PRESET, idx);
        mirrorEquippedIntoPreset(d, idx);
        ServerBallisticsEngine.playSound(p.level(), p.getX(), p.getY(), p.getZ(), "ui.button.click", 0.7f, 1.3f);
        return "Saved current abilities to " + AbilityTierSystem.presetName(idx) + ".";
    }

    public static String loadPresetOnTheFly(ServerPlayer p, int presetIndex) {
        if (p == null || !p.isAlive() || p.isSpectator()) return null;
        var d = ledger(p);
        ensurePresetsInitialized(d);
        int idx = Math.clamp(presetIndex, 0, AbilityTierSystem.PRESET_COUNT - 1);
        d.putInt(ACTIVE_PRESET, idx);
        CompoundTag pTag = section(section(d, PRESETS), "P" + idx);
        int equippedCount = 0;
        String firstNamed = "";
        for (int k = 0; k < 6; k++) {
            String aid = pTag.getString(key(k));
            BinderAbility ab = BinderCatalog.get(aid);
            if (ab != null && ab.isPassive() == (k >= 4) && owns(d, aid)) {
                d.putString(key(k), aid);
                equippedCount++;
                if (firstNamed.isEmpty()) firstNamed = ab.name();
            } else {
                d.remove(key(k));
            }
        }
        ServerBallisticsEngine.playSound(p.level(), p.getX(), p.getY(), p.getZ(), "item.armor.equip_diamond", 0.8f, 1.35f);
        String summary = equippedCount == 0 ? "Empty Set" : (equippedCount + " abilities • " + firstNamed);
        return "Swapped Ability Loadout -> " + AbilityTierSystem.presetName(idx) + " (" + summary + ")";
    }

    public static String cyclePresetOnTheFly(ServerPlayer p) {
        if (p == null || !p.isAlive() || p.isSpectator()) return null;
        var d = ledger(p);
        ensurePresetsInitialized(d);
        int cur = Math.clamp(d.getInt(ACTIVE_PRESET), 0, AbilityTierSystem.PRESET_COUNT - 1);
        List<List<String>> all = readPresets(d);
        for (int step = 1; step <= AbilityTierSystem.PRESET_COUNT; step++) {
            int cand = (cur + step) % AbilityTierSystem.PRESET_COUNT;
            boolean hasAny = all.get(cand).stream().anyMatch(s -> !s.isEmpty());
            if (hasAny || step == AbilityTierSystem.PRESET_COUNT) {
                int target = hasAny ? cand : ((cur + 1) % AbilityTierSystem.PRESET_COUNT);
                return loadPresetOnTheFly(p, target);
            }
        }
        return loadPresetOnTheFly(p, (cur + 1) % AbilityTierSystem.PRESET_COUNT);
    }

    public static String cast(ServerPlayer p, int slot) {
        if (slot < 0 || slot >= 4 || !p.isAlive() || p.isSpectator()) return null;
        var d = ledger(p);
        var a = BinderCatalog.get(equipped(d, slot));
        if (a == null) return null;
        var clocks = section(d, CLOCKS);
        long tick = now(p);
        if (clocks.getLong(a.id()) > tick) return null;

        int rank = rankOf(p, a.id());
        p.getPersistentData().putFloat("aa_cast_potency_mult", AbilityTierSystem.potencyMultiplier(rank));
        if (!ActiveAbilities.cast(p, a.id())) return "Cannot cast right now.";
        boolean usedReserve = com.jax.destiny2mc.armor.ArmorEffects.afterCast(p, a);
        if (!usedReserve) {
            int baseCd = AbilityTierSystem.effectiveCooldownTicks(a, rank);
            int cdTicks = Math.round(baseCd * com.jax.destiny2mc.armor.ArmorEffects.abilityCooldownMultiplier(p, slot));
            clocks.putLong(a.id(), tick + Math.max(20, cdTicks));
        }
        return "";
    }

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        if (p.tickCount % 10 != 0) return;
        var s = SESSIONS.get(p.getUUID());
        if (s == null || s.station == null) return;
        if (!permitted(p, s.station)) { s.station = null; return; }
        int cLvl = CareerProgress.level(p);
        boolean free = isCreativeFreeCosts(p);
        if (p.experienceLevel != s.levels || motes(p) != s.motes || cLvl != s.careerLevel || free != s.creativeFree) {
            send(p, "", false);
        }
    }

    @SubscribeEvent
    public static void clone(PlayerEvent.Clone event) {
        var old = event.getOriginal().getPersistentData();
        if (old.contains(LEDGER, Tag.TAG_COMPOUND))
            event.getEntity().getPersistentData().put(LEDGER, old.getCompound(LEDGER).copy());
        SESSIONS.remove(event.getOriginal().getUUID());
    }

    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent e) { if (e.getEntity() instanceof ServerPlayer p) send(p, "", false); }
    @SubscribeEvent public static void respawn(PlayerEvent.PlayerRespawnEvent e) { if (e.getEntity() instanceof ServerPlayer p) send(p, "", false); }
    @SubscribeEvent public static void dimension(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) { session(p).station = null; send(p, "", false); }
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e) { SESSIONS.remove(e.getEntity().getUUID()); }
    @SubscribeEvent public static void stop(ServerStoppedEvent e) { SESSIONS.clear(); }
}
