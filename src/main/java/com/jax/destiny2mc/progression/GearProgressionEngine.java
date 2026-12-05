package com.jax.destiny2mc.progression;

import com.jax.destiny2mc.ModRegistries;
import com.jax.destiny2mc.ageless.materials.BenchAccess;
import com.jax.destiny2mc.ageless.materials.FactionComponents;
import com.jax.destiny2mc.armor.ArsenalArmorItem;
import com.jax.destiny2mc.binder.BinderContent;
import com.jax.destiny2mc.binder.FactionEnemies;
import com.jax.destiny2mc.gunsmith.GunsmithRecipes;
import com.jax.destiny2mc.item.DestinyGunItem;
import com.jax.destiny2mc.tenno.TennoGunItem;
import com.jax.destiny2mc.tenno.melee.TennoMeleeItem;
import com.jax.destiny2mc.tenno.mods.WeaponMod;
import com.jax.destiny2mc.tenno.mods.WeaponMods;
import com.jax.destiny2mc.weapon.ServerBallisticsEngine;
import com.jax.destiny2mc.weapon.WeaponPerkRegistry;
import com.jax.destiny2mc.weapon.WeaponSpec;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Authoritative Rank 0-30 Weapon XP, Rank 0-20 Armor XP, Combat-First XP awards,
 * Mote of Light 15m 2x XP Field Telemetry, Telemetry Cores (50% XP same-archetype transfer),
 * Destiny 1-3x Polarization, Warframe Forma 8-Slot Polarity & Gunsmith Rank 1-5 Capacity Floor,
 * Exotic Rank 20 Awakening & Rank 30 Catalyst Masterwork, and Gear Dismantling.
 */
@EventBusSubscriber(modid = "destiny2mc")
public final class GearProgressionEngine {
    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    private GearProgressionEngine() {}

    public static boolean isProgressableWeapon(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        Item item = stack.getItem();
        return item instanceof DestinyGunItem
                || item instanceof TennoGunItem
                || item instanceof TennoMeleeItem
                || item instanceof DestinyMeleeWeaponItem;
    }

    public static boolean isProgressableArmor(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ArsenalArmorItem;
    }

    /** Cumulative XP threshold for Weapon Rank r (0..30). */
    public static long weaponXpForRank(int rank) {
        int r = Math.clamp(rank, 0, 30);
        if (r <= 0) return 0L;
        return 80L * r + 18L * r * (r - 1);
    }

    /** Cumulative XP threshold for Armor Rank r (0..20). */
    public static long armorXpForRank(int rank) {
        int r = Math.clamp(rank, 0, 20);
        if (r <= 0) return 0L;
        return 90L * r + 22L * r * (r - 1);
    }

    public static int computeWeaponRank(long xp, int maxRank) {
        int r = 0;
        int cap = Math.clamp(maxRank, 1, 30);
        while (r < cap && xp >= weaponXpForRank(r + 1)) {
            r++;
        }
        return r;
    }

    public static int computeArmorRank(long xp, int maxRank) {
        int r = 0;
        int cap = Math.clamp(maxRank, 1, 20);
        while (r < cap && xp >= armorXpForRank(r + 1)) {
            r++;
        }
        return r;
    }

    /** Effective Warframe Mod Capacity: max(WeaponRank, GunsmithFloor) * (hasCatalyst ? 2 : 1), capped by tier. */
    public static int effectiveWarframeModCapacity(Player player, ItemStack stack) {
        ArsenalRarity rarity = WeaponTierClassifier.rarityOfWeapon(stack);
        int rank = ProgressionComponents.getWeaponRank(stack);
        int gsRank = (player instanceof ServerPlayer sp)
                ? PlayerWallet.accountGunsmithRank(sp)
                : PlayerWallet.clientGunsmithRank();
        int floor = Math.min(rarity.maxWeaponRank, PlayerWallet.gunsmithCapacityFloor(gsRank));
        boolean catalyzed = ProgressionComponents.getCatalyst(stack).installed()
                && (rarity.ordinal() >= ArsenalRarity.RARE.ordinal());
        int raw = Math.max(rank, floor) * (catalyzed ? 2 : 1);
        return Math.min(catalyzed ? rarity.catalyzedModCapacity : rarity.baseModCapacity, raw);
    }

    /** Computes Warframe mod card drain on a specific socket index (0..7), halving rounded up if polarity matches. */
    public static int computeModDrainForSlot(Player player, ItemStack stack, WeaponMod mod, int slotIndex) {
        int modRank = Math.max(0, com.jax.destiny2mc.tenno.mods.ModCollection.rank(player, mod.id()));
        int baseDrain = 4 + modRank; // 4..9 drain per card
        ProgressionComponents.SlotPolarity slotPol = ProgressionComponents.getSlotPolarity(stack, slotIndex);
        if (slotPol == ProgressionComponents.SlotPolarity.NONE) return baseDrain;
        ProgressionComponents.SlotPolarity cardPol = preferredPolarityForMod(mod);
        if (slotPol == cardPol) {
            return (baseDrain + 1) / 2; // Halve matching mod card drain, rounding up!
        }
        return baseDrain;
    }

    public static ProgressionComponents.SlotPolarity preferredPolarityForMod(WeaponMod mod) {
        return switch (mod) {
            case SERRATION, POINT_BLANK, HORNET_STRIKE, PRESSURE_POINT, LETHAL_TORRENT,
                 SPEED_TRIGGER, SHOTGUN_BARRAGE, FURY, KILLING_BLOW, VIGILANTE_ARMAMENTS ->
                    ProgressionComponents.SlotPolarity.MADURAI;
            case CRYO_ROUNDS, CHILLING_GRASP, DEEP_FREEZE, NORTH_WIND, PARRY,
                 MAGAZINE_WARP, AMMO_STOCK, SLIP_MAGAZINE ->
                    ProgressionComponents.SlotPolarity.VAZARIN;
            default -> ProgressionComponents.SlotPolarity.NARAMON;
        };
    }

    public static int currentTotalModDrain(Player player, ItemStack stack) {
        List<WeaponMod> installed = WeaponMods.installed(stack);
        int sum = 0;
        for (int i = 0; i < installed.size() && i < 8; i++) {
            sum += computeModDrainForSlot(player, stack, installed.get(i), i);
        }
        return sum;
    }

    public static boolean canFitWarframeMod(Player player, ItemStack stack, WeaponMod candidate) {
        List<WeaponMod> installed = WeaponMods.installed(stack);
        if (installed.size() >= 8) return false;
        int nextSlot = installed.size();
        int nextDrain = currentTotalModDrain(player, stack) + computeModDrainForSlot(player, stack, candidate, nextSlot);
        return nextDrain <= effectiveWarframeModCapacity(player, stack);
    }

    /** Awards active combat XP to the held weapon and worn Arsenal armor pieces. */
    public static void awardCombatXp(ServerPlayer player, ItemStack weapon, LivingEntity victim,
                                     boolean precision, boolean killed) {
        if (player == null || player.isSpectator() || victim == null) return;

        boolean faction = FactionEnemies.isEnemy(victim);
        boolean boss = faction && FactionEnemies.isBoss(victim);
        boolean elite = faction && !boss && victim.getMaxHealth() >= 45.0f;
        long now = player.level().getGameTime();
        boolean binderDebuffed = victim.getPersistentData().getLong("aa_binder_last_tick") + 160L >= now
                || ElementalPrimerEngine.countActiveStatuses(victim, now) > 0;

        long baseXp = killed
                ? (boss ? 360L : elite ? 115L : faction ? 38L : 22L)
                : (precision ? 8L : 4L);

        double mult = 1.0;
        if (precision) mult *= 1.5; // Precision Kills & Weakpoint Hits: 1.5x base combat XP
        if (binderDebuffed && killed) {
            mult *= 1.35; // Void-Bound Ability Combo bonus XP + energy siphon
            VoidBoundCombatEngine.siphonBinderCooldowns(player, 30);
        }
        if (PlayerWallet.hasFieldTelemetry(player)) {
            mult *= 2.0; // Mote of Light 15m 2x Weapon XP Field Telemetry buff
        }

        long finalWeaponXp = Math.max(1L, Math.round(baseXp * mult));
        if (isProgressableWeapon(weapon)) {
            grantWeaponXp(player, weapon, finalWeaponXp);
            if (killed) {
                PlayerWallet.addGlimmer(player, boss ? 250 : elite ? 45 : 12);
                if (elite && player.getRandom().nextFloat() < 0.14f) {
                    PlayerWallet.addEnhancementCores(player, 1);
                }
                checkMasterPolarizedOrCatalystMultikill(player, weapon, victim, now);
            }
        }

        if (killed) {
            long armorPacket = Math.max(4L, finalWeaponXp / 2L);
            for (EquipmentSlot slot : ARMOR_SLOTS) {
                ItemStack piece = player.getItemBySlot(slot);
                if (isProgressableArmor(piece)) {
                    grantArmorXp(player, piece, armorPacket);
                }
            }
        }
    }

    public static void grantWeaponXp(ServerPlayer player, ItemStack weapon, long deltaXp) {
        if (!isProgressableWeapon(weapon) || deltaXp <= 0L) return;
        ArsenalRarity rarity = WeaponTierClassifier.rarityOfWeapon(weapon);
        int maxRank = rarity.maxWeaponRank;
        int prevRank = ProgressionComponents.getWeaponRank(weapon);
        long prevXp = ProgressionComponents.getWeaponXp(weapon);
        long capXp = weaponXpForRank(maxRank);
        long nextXp = Math.min(capXp, prevXp + deltaXp);
        int nextRank = computeWeaponRank(nextXp, maxRank);

        ItemStack copy = weapon.copy();
        copy.set(ProgressionComponents.CURRENT_XP.get(), nextXp);
        copy.set(ProgressionComponents.WEAPON_RANK.get(), nextRank);

        // Auto-unlock Rank 30 Exotic Catalyst Mastery progress tracking
        if (rarity == ArsenalRarity.EXOTIC) {
            var cat = ProgressionComponents.getCatalyst(copy);
            int kills = cat.masteryKills() + 1;
            boolean autoMaster = nextRank >= 30 && cat.installed() && kills >= 50;
            copy.set(ProgressionComponents.CATALYST_STATE.get(),
                    new ProgressionComponents.CatalystData(cat.installed() || nextRank >= 30,
                            cat.unlocked() || autoMaster || nextRank >= 30, kills));
        }

        weapon.applyComponents(copy.getComponentsPatch());

        if (nextRank > prevRank && player != null) {
            ServerBallisticsEngine.playSound(player.level(), player.getX(), player.getY(), player.getZ(),
                    "entity.player.levelup", 0.65f, 1.45f);
            player.displayClientMessage(Component.literal(
                    weapon.getHoverName().getString() + " reached Weapon Rank " + nextRank + "/" + maxRank + "!")
                    .withStyle(rarity.color), true);
        }
    }

    public static void grantArmorXp(ServerPlayer player, ItemStack armor, long deltaXp) {
        if (!isProgressableArmor(armor) || deltaXp <= 0L) return;
        ArsenalRarity rarity = WeaponTierClassifier.rarityOfArmor(armor);
        int maxRank = rarity.maxArmorRank;
        int prevRank = ProgressionComponents.getArmorRank(armor);
        long prevXp = ProgressionComponents.getArmorXp(armor);
        long nextXp = Math.min(armorXpForRank(maxRank), prevXp + deltaXp);
        int nextRank = computeArmorRank(nextXp, maxRank);

        ItemStack copy = armor.copy();
        copy.set(ProgressionComponents.ARMOR_XP.get(), nextXp);
        copy.set(ProgressionComponents.ARMOR_RANK.get(), nextRank);
        armor.applyComponents(copy.getComponentsPatch());

        if (nextRank > prevRank && player != null) {
            player.displayClientMessage(Component.literal(
                    armor.getHoverName().getString() + " reached Armor Rank " + nextRank + "/" + maxRank)
                    .withStyle(rarity.color), true);
        }
    }

    /** Rapid multikill on 3rd-Polarization Master-Polarized or Rank 30 Catalyst weapon spawns Energy Orb / Void Trace. */
    private static void checkMasterPolarizedOrCatalystMultikill(ServerPlayer player, ItemStack weapon,
                                                                LivingEntity victim, long now) {
        int pols = ProgressionComponents.getPolarizationCount(weapon);
        boolean masterPol = pols >= 3;
        boolean catActive = WeaponTierClassifier.isTrueExoticWeapon(weapon)
                && ProgressionComponents.getWeaponRank(weapon) >= 30
                && ProgressionComponents.getCatalyst(weapon).unlocked();
        if (!masterPol && !catActive) return;

        long lastKill = player.getPersistentData().getLong("aa_mp_kill_t");
        int streak = (now - lastKill <= 80L) ? player.getPersistentData().getInt("aa_mp_kill_n") + 1 : 1;
        player.getPersistentData().putLong("aa_mp_kill_t", now);
        if (streak >= 2 && player.level() instanceof ServerLevel sl) {
            player.getPersistentData().putInt("aa_mp_kill_n", 0);
            Item orbItem = player.getRandom().nextBoolean()
                    ? ProgressionItems.item(ProgressionItems.ENERGY_ORB)
                    : ProgressionItems.item(ProgressionItems.VOID_TRACE);
            ItemEntity drop = new ItemEntity(sl, victim.getX(), victim.getY() + 0.35, victim.getZ(), new ItemStack(orbItem, 1));
            sl.addFreshEntity(drop);
        } else {
            player.getPersistentData().putInt("aa_mp_kill_n", streak);
        }
    }

    // --- Mote of Light Use Hook: 15-minute 2x Weapon XP Field Telemetry Buff ---
    @SubscribeEvent
    public static void onRightClickMoteOfLight(PlayerInteractEvent.RightClickItem event) {
        ItemStack stack = event.getItemStack();
        Item moteItem = BuiltInRegistries.ITEM.get(BinderContent.MOTE);
        if (!stack.is(moteItem)) return;
        Player player = event.getEntity();
        if (!player.level().isClientSide() && player instanceof ServerPlayer sp) {
            PlayerWallet.activateFieldTelemetry(sp);
            if (!sp.isCreative()) {
                stack.shrink(1);
            }
            ServerBallisticsEngine.playSound(sp.level(), sp.getX(), sp.getY(), sp.getZ(),
                    "block.beacon.power_select", 0.85f, 1.55f);
            sp.displayClientMessage(Component.literal(
                    "Field Telemetry Active: 2.0x Combat Weapon XP for 15:00!")
                    .withStyle(ChatFormatting.AQUA), true);
        }
        event.setCancellationResult(InteractionResult.sidedSuccess(player.level().isClientSide()));
        event.setCanceled(true);
    }

    // --- Telemetry Core Transfer (50% XP, strictly same weapon archetype) ---
    public static boolean applyTelemetryCore(ServerPlayer player, ItemStack coreStack, ItemStack targetWeapon) {
        if (!isProgressableWeapon(targetWeapon)) {
            player.displayClientMessage(Component.literal("Hold a compatible weapon in your off-hand or hotbar."), true);
            return false;
        }
        var data = coreStack.getOrDefault(ProgressionComponents.TELEMETRY_CORE_DATA.get(),
                ProgressionComponents.TelemetryCoreData.EMPTY);
        String targetArch = WeaponTierClassifier.archetypeKey(targetWeapon);
        if (!targetArch.equals(data.archetypeKey())) {
            player.displayClientMessage(Component.literal(
                    "Archetype Mismatch: Core requires [" + data.archetypeKey().toUpperCase()
                            + "], held is [" + targetArch.toUpperCase() + "].").withStyle(ChatFormatting.RED), true);
            return false;
        }
        ArsenalRarity rarity = WeaponTierClassifier.rarityOfWeapon(targetWeapon);
        if (ProgressionComponents.getWeaponRank(targetWeapon) >= rarity.maxWeaponRank) {
            player.displayClientMessage(Component.literal("Target weapon is already at Max Rank."), true);
            return false;
        }
        grantWeaponXp(player, targetWeapon, Math.max(50L, data.storedXp()));
        if (!player.isCreative()) {
            coreStack.shrink(1);
        }
        ServerBallisticsEngine.playSound(player.level(), player.getX(), player.getY(), player.getZ(),
                "block.enchantment_table.use", 0.9f, 1.35f);
        return true;
    }

    // --- Dismantling System ---
    public static void dismantleItemInSlot(ServerPlayer player, int slotIndex) {
        if (slotIndex < 0 || slotIndex >= player.getInventory().getContainerSize()) return;
        ItemStack stack = player.getInventory().getItem(slotIndex);
        if (stack.isEmpty() || (!isProgressableWeapon(stack) && !isProgressableArmor(stack))) return;

        boolean weapon = isProgressableWeapon(stack);
        ArsenalRarity rarity = weapon ? WeaponTierClassifier.rarityOfWeapon(stack) : WeaponTierClassifier.rarityOfArmor(stack);
        int rank = weapon ? ProgressionComponents.getWeaponRank(stack) : ProgressionComponents.getArmorRank(stack);
        long lifetimeXp = weapon ? ProgressionComponents.getWeaponXp(stack) : ProgressionComponents.getArmorXp(stack);
        String sourceName = stack.getHoverName().getString();
        String arch = weapon ? WeaponTierClassifier.archetypeKey(stack) : "armor";

        // Remove item
        player.getInventory().setItem(slotIndex, ItemStack.EMPTY);

        // Award currencies & guaranteed milestone items
        switch (rarity) {
            case COMMON -> PlayerWallet.addGlimmer(player, 150 + rank * 25);
            case UNCOMMON -> {
                int glimmer = 300 + rank * 40;
                if (rank >= 10) {
                    // Dismantling Uncommon at Rank 10 awards 2x Glimmer + Mod Components
                    PlayerWallet.addGlimmer(player, glimmer * 2);
                    PlayerWallet.addModComponents(player, 4);
                } else {
                    PlayerWallet.addGlimmer(player, glimmer);
                    if (rank >= 5) PlayerWallet.addModComponents(player, 1);
                }
            }
            case RARE -> {
                PlayerWallet.addGlimmer(player, 600 + rank * 35);
                if (rank >= 10) PlayerWallet.addModComponents(player, 5);
                if (rank >= 20 || (!weapon && rank >= 15)) {
                    // Dismantling Rare at Max Rank guarantees Foundry Calibration Data
                    ItemStack calib = new ItemStack(ProgressionItems.item(ProgressionItems.FOUNDRY_CALIBRATION_DATA), 1);
                    if (!player.addItem(calib)) player.drop(calib, false);
                }
            }
            case LEGENDARY -> {
                PlayerWallet.addGlimmer(player, 1000 + rank * 40);
                PlayerWallet.addLegendaryShards(player, 4 + (rank >= 20 ? 3 : 0));
                if (rank >= 10) PlayerWallet.addModComponents(player, 6);
            }
            case EXOTIC -> {
                PlayerWallet.addGlimmer(player, 2000);
                PlayerWallet.addLegendaryShards(player, 10);
                PlayerWallet.addEnhancementCores(player, 1);
            }
        }

        // Dismantling ANY leveled weapon at Rank 10+ outputs a Telemetry Core storing 50% lifetime XP
        if (weapon && rank >= 10 && lifetimeXp >= 100L) {
            ItemStack core = new ItemStack(ProgressionItems.item(ProgressionItems.TELEMETRY_CORE), 1);
            core.set(ProgressionComponents.TELEMETRY_CORE_DATA.get(),
                    new ProgressionComponents.TelemetryCoreData(arch, sourceName, Math.max(50L, lifetimeXp / 2L)));
            if (!player.addItem(core)) player.drop(core, false);
        }

        player.getInventory().setChanged();
        player.containerMenu.broadcastChanges();
        ServerBallisticsEngine.playSound(player.level(), player.getX(), player.getY(), player.getZ(),
                "block.anvil.destroy", 0.7f, 1.35f);
        player.displayClientMessage(Component.literal("Dismantled " + sourceName + " (Rank " + rank + ").")
                .withStyle(ChatFormatting.YELLOW), true);
    }

    // --- Destiny Weapon Polarization (Gunsmith Workbench at Rank 30) ---
    public static void tryDestinyPolarize(ServerPlayer player, int slotIndex, String requestedGildedStat) {
        if (!BenchAccess.permits(player) && !player.isCreative()) {
            player.displayClientMessage(Component.literal("Requires Gunsmith Workbench."), true);
            return;
        }
        if (slotIndex < 0 || slotIndex >= player.getInventory().getContainerSize()) return;
        ItemStack stack = player.getInventory().getItem(slotIndex);
        if (!(stack.getItem() instanceof DestinyGunItem dg)) return;

        ArsenalRarity rarity = WeaponTierClassifier.rarityOfWeapon(stack);
        int maxPol = rarity.maxDestinyWeaponPolarizations;
        int curPol = ProgressionComponents.getPolarizationCount(stack);
        int curRank = ProgressionComponents.getWeaponRank(stack);
        if (maxPol <= 0 || curPol >= maxPol) {
            player.displayClientMessage(Component.literal("Weapon is already at maximum Polarization."), true);
            return;
        }
        if (curRank < rarity.maxWeaponRank && !player.isCreative()) {
            player.displayClientMessage(Component.literal("Weapon must reach Max Rank (" + rarity.maxWeaponRank + ") to Polarize."), true);
            return;
        }

        Item polCore = ProgressionItems.item(ProgressionItems.POLARIZATION_CORE);
        Item salvage = FactionComponents.itemForFaction(WeaponTierClassifier.factionForWeapon(stack));
        if (!player.isCreative()) {
            if (GunsmithRecipes.countInInventory(player, polCore) < 1
                    || GunsmithRecipes.countInInventory(player, salvage) < 12
                    || !PlayerWallet.canAfford(player, 2500, 0, 0, 0)) {
                player.displayClientMessage(Component.literal(
                        "Requires 1 Polarization Core, 2,500 Glimmer, and 12 " + salvage.getDescription().getString() + "."), true);
                return;
            }
            GunsmithRecipes.consumeFromInventory(player, polCore, 1);
            GunsmithRecipes.consumeFromInventory(player, salvage, 12);
            PlayerWallet.spend(player, 2500, 0, 0, 0);
        }

        int nextPol = curPol + 1;
        int maxPinCount = rarity == ArsenalRarity.RARE ? 2 : (nextPol == 1 ? 2 : (nextPol == 2 ? 3 : 4));
        List<String> currentPins = new ArrayList<>(ProgressionComponents.getPinnedNodes(stack));
        // Auto-pin active traits up to maxPinCount if player hasn't manually pinned all slots yet
        for (int socket = 0; socket < 4 && currentPins.size() < maxPinCount; socket++) {
            String pinToken = socket + ":" + WeaponPerkRegistry.getActivePerk(stack, dg.spec, socket);
            final String sockPrefix = socket + ":";
            boolean socketPinned = currentPins.stream().anyMatch(s -> s.startsWith(sockPrefix));
            if (!socketPinned) currentPins.add(pinToken);
        }
        Set<Integer> pinnedSockets = new LinkedHashSet<>();
        for (String p : currentPins) {
            int colon = p.indexOf(':');
            if (colon > 0) {
                try { pinnedSockets.add(Integer.parseInt(p.substring(0, colon))); } catch (NumberFormatException ignored) {}
            }
        }

        // Re-roll unpinned sockets from valid archetype perk pool while keeping pinned nodes active at Rank 0!
        ItemStack copy = stack.copy();
        for (int socket = 0; socket < 4; socket++) {
            if (!pinnedSockets.contains(socket)) {
                int optCount = WeaponPerkRegistry.optionCount(socket);
                if (optCount > 0) {
                    int rolledPerk = WeaponPerkRegistry.getPoolOption(dg.spec.index, socket, player.getRandom().nextInt(optCount));
                    WeaponPerkRegistry.setActivePerk(copy, dg.spec, socket, rolledPerk);
                }
            }
        }
        copy.set(ProgressionComponents.WEAPON_RANK.get(), 0);
        copy.set(ProgressionComponents.CURRENT_XP.get(), 0L);
        copy.set(ProgressionComponents.POLARIZATION_COUNT.get(), nextPol);
        copy.set(ProgressionComponents.PINNED_NODES.get(), List.copyOf(currentPins));

        if (nextPol >= 3) {
            String gilded = ("STABILITY".equalsIgnoreCase(requestedGildedStat) || "HANDLING".equalsIgnoreCase(requestedGildedStat))
                    ? requestedGildedStat.toUpperCase() : "RANGE";
            copy.set(ProgressionComponents.GILDED_MASTERWORK_STAT.get(), Optional.of(gilded));
        }

        player.getInventory().setItem(slotIndex, copy);
        player.getInventory().setChanged();
        player.containerMenu.broadcastChanges();
        ServerBallisticsEngine.playSound(player.level(), player.getX(), player.getY(), player.getZ(),
                "block.beacon.activate", 0.9f, 1.4f);
        player.displayClientMessage(Component.literal(
                "Polarization " + nextPol + " Complete! Pinned nodes remain active at Rank 0.")
                .withStyle(ChatFormatting.LIGHT_PURPLE), true);
    }

    // --- Warframe Forma Polarization (Gunsmith Workbench at Max Rank) ---
    public static void tryWarframeForma(ServerPlayer player, int slotIndex, int modSlotIndex, int polarityCode) {
        if (!BenchAccess.permits(player) && !player.isCreative()) {
            player.displayClientMessage(Component.literal("Requires Gunsmith Workbench."), true);
            return;
        }
        if (slotIndex < 0 || slotIndex >= player.getInventory().getContainerSize()) return;
        ItemStack stack = player.getInventory().getItem(slotIndex);
        if (!(stack.getItem() instanceof TennoGunItem || stack.getItem() instanceof TennoMeleeItem)) return;
        if (modSlotIndex < 0 || modSlotIndex >= 8) return;

        ArsenalRarity rarity = WeaponTierClassifier.rarityOfWeapon(stack);
        if (rarity.ordinal() < ArsenalRarity.RARE.ordinal()) {
            player.displayClientMessage(Component.literal("Common/Uncommon frames cannot accept Forma Polarizations."), true);
            return;
        }
        int curPol = ProgressionComponents.getPolarizationCount(stack);
        if (rarity == ArsenalRarity.RARE && curPol >= 1) {
            player.displayClientMessage(Component.literal("Rare Warframe weapons support at most 1 Forma Polarization."), true);
            return;
        }
        if (ProgressionComponents.getWeaponRank(stack) < rarity.maxWeaponRank && !player.isCreative()) {
            player.displayClientMessage(Component.literal("Must reach Rank " + rarity.maxWeaponRank + " before applying Forma."), true);
            return;
        }

        Item polCore = ProgressionItems.item(ProgressionItems.POLARIZATION_CORE);
        if (!player.isCreative()) {
            if (GunsmithRecipes.countInInventory(player, polCore) < 1 || !PlayerWallet.canAfford(player, 1500, 0, 0, 0)) {
                player.displayClientMessage(Component.literal("Requires 1 Polarization Core (Forma) and 1,500 Glimmer."), true);
                return;
            }
            GunsmithRecipes.consumeFromInventory(player, polCore, 1);
            PlayerWallet.spend(player, 1500, 0, 0, 0);
        }

        ProgressionComponents.SlotPolarity pol = ProgressionComponents.SlotPolarity.byCode(polarityCode == 0 ? 2 : polarityCode);
        int nextMask = ProgressionComponents.setSlotPolarityInMask(
                ProgressionComponents.getPolarityMask(stack), modSlotIndex, pol);

        ItemStack copy = stack.copy();
        copy.set(ProgressionComponents.WEAPON_RANK.get(), 0);
        copy.set(ProgressionComponents.CURRENT_XP.get(), 0L);
        copy.set(ProgressionComponents.POLARIZATION_COUNT.get(), curPol + 1);
        copy.set(ProgressionComponents.POLARITY_MASK.get(), nextMask);
        player.getInventory().setItem(slotIndex, copy);
        player.getInventory().setChanged();
        player.containerMenu.broadcastChanges();

        ServerBallisticsEngine.playSound(player.level(), player.getX(), player.getY(), player.getZ(),
                "block.amethyst_block.chime", 1.0f, 1.5f);
        player.displayClientMessage(Component.literal(
                "Embedded " + pol.label + " Polarity on Slot " + (modSlotIndex + 1) + "! (Gunsmith Floor retained)")
                .withStyle(ChatFormatting.AQUA), true);
    }

    // --- Exotic Rank 20 Signature Awakening ---
    public static void tryAwakenExotic(ServerPlayer player, int slotIndex) {
        if (slotIndex < 0 || slotIndex >= player.getInventory().getContainerSize()) return;
        ItemStack stack = player.getInventory().getItem(slotIndex);
        if (stack.isEmpty()) return;

        if (isProgressableArmor(stack) && WeaponTierClassifier.isTrueExoticArmor(stack)) {
            ArsenalArmorItem armor = (ArsenalArmorItem) stack.getItem();
            if (ProgressionComponents.isExoticAwakened(stack)) return;
            if (ProgressionComponents.getArmorRank(stack) < 20 && !player.isCreative()) {
                player.displayClientMessage(Component.literal("Exotic Armor must reach Rank 20 to unlock Signature Awakening."), true);
                return;
            }
            Item salvage = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("destiny2mc", armor.piece.suit.repairItem));
            if (!player.isCreative()) {
                if (!PlayerWallet.canAfford(player, 5000, 0, 0, 1)
                        || GunsmithRecipes.countInInventory(player, salvage) < 16) {
                    player.displayClientMessage(Component.literal(
                            "Requires 5,000 Glimmer, 1 Enhancement Core, and 16 " + salvage.getDescription().getString() + "."), true);
                    return;
                }
                PlayerWallet.spend(player, 5000, 0, 0, 1);
                GunsmithRecipes.consumeFromInventory(player, salvage, 16);
            }
            ItemStack copy = stack.copy();
            copy.set(ProgressionComponents.EXOTIC_AWAKENED.get(), true);
            player.getInventory().setItem(slotIndex, copy);
            player.getInventory().setChanged();
            ServerBallisticsEngine.playSound(player.level(), player.getX(), player.getY(), player.getZ(),
                    "ui.toast.challenge_complete", 0.85f, 1.25f);
            player.displayClientMessage(Component.literal(
                    "Exotic Armor Awakened: " + armor.piece.displayName + "!").withStyle(ChatFormatting.GOLD), true);
            return;
        }

        String id = WeaponTierClassifier.itemId(stack);
        WeaponTierClassifier.ExoticAwakeningSpec spec = WeaponTierClassifier.EXOTIC_SPECS.get(id);
        if (spec == null || ProgressionComponents.isExoticAwakened(stack)) return;
        if (ProgressionComponents.getWeaponRank(stack) < 20 && !player.isCreative()) {
            player.displayClientMessage(Component.literal("Exotic Weapon must reach Rank 20 to unlock [" + spec.r20Title() + "]."), true);
            return;
        }
        Item salvage = spec.salvageItem();
        if (!player.isCreative()) {
            if (!PlayerWallet.canAfford(player, 5000, 0, 0, 1)
                    || GunsmithRecipes.countInInventory(player, salvage) < 16
                    || GunsmithRecipes.countInInventory(player, spec.vanillaCatalystMaterial()) < spec.vanillaCount()) {
                player.displayClientMessage(Component.literal(
                        "Requires 5,000 Glimmer, 1 Enhancement Core, 16 " + salvage.getDescription().getString()
                                + ", and " + spec.vanillaCount() + " " + spec.vanillaCatalystMaterial().getDescription().getString() + "."), true);
                return;
            }
            PlayerWallet.spend(player, 5000, 0, 0, 1);
            GunsmithRecipes.consumeFromInventory(player, salvage, 16);
            GunsmithRecipes.consumeFromInventory(player, spec.vanillaCatalystMaterial(), spec.vanillaCount());
        }

        ItemStack copy = stack.copy();
        copy.set(ProgressionComponents.EXOTIC_AWAKENED.get(), true);
        player.getInventory().setItem(slotIndex, copy);
        player.getInventory().setChanged();
        player.containerMenu.broadcastChanges();
        ServerBallisticsEngine.playSound(player.level(), player.getX(), player.getY(), player.getZ(),
                "ui.toast.challenge_complete", 0.9f, 1.2f);
        player.displayClientMessage(Component.literal(
                "Awakened Rank 20 Signature Node: [" + spec.r20Title() + "]!").withStyle(ChatFormatting.GOLD), true);
    }

    /** Returns true if an Exotic Weapon has unlocked its Rank 20 Signature Awakening (or is Rank 20+ in Creative). */
    public static boolean isRank20Awakened(Player player, ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        if (ProgressionComponents.isExoticAwakened(stack)) return true;
        return player != null && player.isCreative() && ProgressionComponents.getWeaponRank(stack) >= 20;
    }

    public static boolean isArmorRank20Awakened(Player player, ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        if (ProgressionComponents.isExoticAwakened(stack)) return true;
        return player != null && player.isCreative() && ProgressionComponents.getArmorRank(stack) >= 20;
    }

    // --- Khvostov 7G-02 -> Exotic Khvostov 7G-0X Evolution Ritual ---
    public static void tryEvolveKhvostov(ServerPlayer player, int slotIndex) {
        if (slotIndex < 0 || slotIndex >= player.getInventory().getContainerSize()) return;
        ItemStack stack = player.getInventory().getItem(slotIndex);
        if (!"khvostov_7g_02".equals(WeaponTierClassifier.itemId(stack))) return;
        if (ProgressionComponents.getWeaponRank(stack) < 5 && !player.isCreative()) {
            player.displayClientMessage(Component.literal("Reach Rank 5 on Khvostov 7G-02 before restoring it to Exotic 7G-0X."), true);
            return;
        }
        Item coil = FactionComponents.itemForFaction("fallen");
        Item calib = ProgressionItems.item(ProgressionItems.FOUNDRY_CALIBRATION_DATA);
        if (!player.isCreative()) {
            if (GunsmithRecipes.countInInventory(player, coil) < 8
                    || GunsmithRecipes.countInInventory(player, calib) < 1
                    || !PlayerWallet.canAfford(player, 2500, 0, 0, 1)) {
                player.displayClientMessage(Component.literal(
                        "Requires Rank 5 Khvostov 7G-02, 1 Foundry Calibration Data, 8 Ether Induction Coils, 2,500 Glimmer & 1 Enhancement Core."), true);
                return;
            }
            GunsmithRecipes.consumeFromInventory(player, coil, 8);
            GunsmithRecipes.consumeFromInventory(player, calib, 1);
            PlayerWallet.spend(player, 2500, 0, 0, 1);
        }
        ItemStack exoticKhvostov = ModRegistries.createWeaponStackByIndex(0);
        PlayerWallet.markExoticUnlocked(player, "khvostov_7g_0x");
        player.getInventory().setItem(slotIndex, exoticKhvostov);
        player.getInventory().setChanged();
        player.containerMenu.broadcastChanges();
        ServerBallisticsEngine.playSound(player.level(), player.getX(), player.getY(), player.getZ(),
                "ui.toast.challenge_complete", 1.0f, 1.15f);
        player.displayClientMessage(Component.literal("Eyes Up, Guardian — Khvostov 7G-0X Restored!").withStyle(ChatFormatting.GOLD), true);
    }

    public static void handleServerAction(ServerPlayer player, ProgressionPayloads.ProgressionActionPayload payload) {
        switch (payload.action()) {
            case ProgressionPayloads.ACTION_CLEAR_JAM -> FoulingAndAcoustics.handleReloadRackTap(player);
            case ProgressionPayloads.ACTION_DISMANTLE_SLOT -> dismantleItemInSlot(player, payload.inventorySlot());
            case ProgressionPayloads.ACTION_DESTINY_POLARIZE -> tryDestinyPolarize(player, payload.inventorySlot(), payload.nodeOrStat());
            case ProgressionPayloads.ACTION_WARFRAME_FORMA ->
                    tryWarframeForma(player, payload.inventorySlot(), payload.paramA(), payload.paramB());
            case ProgressionPayloads.ACTION_EXOTIC_AWAKEN -> tryAwakenExotic(player, payload.inventorySlot());
            case ProgressionPayloads.ACTION_INSTALL_CATALYST -> tryInstallCatalyst(player, payload.inventorySlot());
            case ProgressionPayloads.ACTION_ARMOR_POLARIZE -> tryArmorPolarize(player, payload.inventorySlot(), payload.nodeOrStat());
            case ProgressionPayloads.ACTION_EVOLVE_KHVOSTOV -> tryEvolveKhvostov(player, payload.inventorySlot());
            case ProgressionPayloads.ACTION_PIN_NODE -> tryPinDestinyNode(player, payload.inventorySlot(), payload.nodeOrStat());
            default -> {}
        }
    }

    private static void tryInstallCatalyst(ServerPlayer player, int slotIndex) {
        if (slotIndex < 0 || slotIndex >= player.getInventory().getContainerSize()) return;
        ItemStack stack = player.getInventory().getItem(slotIndex);
        if (!isProgressableWeapon(stack)) return;
        ArsenalRarity rarity = WeaponTierClassifier.rarityOfWeapon(stack);
        if (rarity.ordinal() < ArsenalRarity.RARE.ordinal()) return;
        var cat = ProgressionComponents.getCatalyst(stack);
        if (cat.installed() && cat.unlocked()) return;
        if (!player.isCreative()) {
            if (!PlayerWallet.spend(player, 3000, 4, 0, 1)) {
                player.displayClientMessage(Component.literal("Catalyst/Reactor requires 3,000 Glimmer, 4 Mod Components & 1 Enhancement Core."), true);
                return;
            }
        }
        boolean maxRank = ProgressionComponents.getWeaponRank(stack) >= 30;
        ItemStack copy = stack.copy();
        copy.set(ProgressionComponents.CATALYST_STATE.get(),
                new ProgressionComponents.CatalystData(true, cat.unlocked() || maxRank, cat.masteryKills()));
        player.getInventory().setItem(slotIndex, copy);
        player.getInventory().setChanged();
        ServerBallisticsEngine.playSound(player.level(), player.getX(), player.getY(), player.getZ(),
                "block.beacon.power_select", 0.9f, 1.4f);
        player.displayClientMessage(Component.literal("Catalyst / Orokin Reactor Installed!").withStyle(ChatFormatting.GOLD), true);
    }

    private static void tryArmorPolarize(ServerPlayer player, int slotIndex, String tuningNode) {
        if (slotIndex < 0 || slotIndex >= player.getInventory().getContainerSize()) return;
        ItemStack stack = player.getInventory().getItem(slotIndex);
        if (!isProgressableArmor(stack)) return;
        ArsenalRarity rarity = WeaponTierClassifier.rarityOfArmor(stack);
        int curPol = ProgressionComponents.getArmorPolarizations(stack);
        if (curPol >= rarity.maxArmorPolarizations) return;
        if (ProgressionComponents.getArmorRank(stack) < rarity.maxArmorRank && !player.isCreative()) {
            player.displayClientMessage(Component.literal("Armor must reach Max Rank (" + rarity.maxArmorRank + ") to Polarize."), true);
            return;
        }
        Item polCore = ProgressionItems.item(ProgressionItems.POLARIZATION_CORE);
        ArsenalArmorItem armor = (ArsenalArmorItem) stack.getItem();
        Item salvage = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("destiny2mc", armor.piece.suit.repairItem));
        if (!player.isCreative()) {
            if (GunsmithRecipes.countInInventory(player, polCore) < 1
                    || GunsmithRecipes.countInInventory(player, salvage) < 8
                    || !PlayerWallet.spend(player, 2000, 0, 0, 0)) {
                player.displayClientMessage(Component.literal("Requires 1 Polarization Core, 8 Faction Salvage & 2,000 Glimmer."), true);
                return;
            }
            GunsmithRecipes.consumeFromInventory(player, polCore, 1);
            GunsmithRecipes.consumeFromInventory(player, salvage, 8);
        }
        List<String> nodes = new ArrayList<>(ProgressionComponents.getArmorTuningNodes(stack));
        nodes.add((tuningNode == null || tuningNode.isBlank()) ? "cdr_slot_" + (curPol + 1) : tuningNode);
        ItemStack copy = stack.copy();
        copy.set(ProgressionComponents.ARMOR_RANK.get(), 0);
        copy.set(ProgressionComponents.ARMOR_XP.get(), 0L);
        copy.set(ProgressionComponents.ARMOR_POLARIZATIONS.get(), curPol + 1);
        copy.set(ProgressionComponents.ARMOR_TUNING_NODES.get(), List.copyOf(nodes));
        player.getInventory().setItem(slotIndex, copy);
        player.getInventory().setChanged();
        player.displayClientMessage(Component.literal("Armor Polarized (" + (curPol + 1) + "/" + rarity.maxArmorPolarizations + ")!").withStyle(ChatFormatting.LIGHT_PURPLE), true);
    }

    private static void tryPinDestinyNode(ServerPlayer player, int slotIndex, String pinSpec) {
        if (slotIndex < 0 || slotIndex >= player.getInventory().getContainerSize() || pinSpec == null) return;
        ItemStack stack = player.getInventory().getItem(slotIndex);
        if (!(stack.getItem() instanceof DestinyGunItem)) return;
        int pols = ProgressionComponents.getPolarizationCount(stack);
        int limit = pols >= 3 ? 4 : (pols == 2 ? 3 : (pols == 1 ? 2 : 1));
        List<String> pins = new ArrayList<>(ProgressionComponents.getPinnedNodes(stack));
        if (pins.contains(pinSpec)) {
            pins.remove(pinSpec);
        } else if (pins.size() < limit) {
            pins.add(pinSpec);
        }
        ItemStack copy = stack.copy();
        copy.set(ProgressionComponents.PINNED_NODES.get(), List.copyOf(pins));
        player.getInventory().setItem(slotIndex, copy);
    }

    public static void appendWeaponProgressionTooltip(ItemStack stack, List<Component> lines) {
        ArsenalRarity rarity = WeaponTierClassifier.rarityOfWeapon(stack);
        int rank = ProgressionComponents.getWeaponRank(stack);
        long xp = ProgressionComponents.getWeaponXp(stack);
        long nextXp = rank < rarity.maxWeaponRank ? weaponXpForRank(rank + 1) : xp;
        int pols = ProgressionComponents.getPolarizationCount(stack);
        float clean = ProgressionComponents.getDurabilityState(stack);
        boolean jammed = ProgressionComponents.isJammed(stack);

        String polText = pols > 0 ? "  ★x" + pols : "";
        lines.add(Component.literal(rarity.label + " • Rank " + rank + "/" + rarity.maxWeaponRank
                + (rank < rarity.maxWeaponRank ? " (" + xp + "/" + nextXp + " XP)" : " [MAX]") + polText)
                .withStyle(rarity.color));

        if (rarity == ArsenalRarity.EXOTIC) {
            WeaponTierClassifier.ExoticAwakeningSpec ex = WeaponTierClassifier.EXOTIC_SPECS.get(WeaponTierClassifier.itemId(stack));
            if (ex != null) {
                boolean awakened = ProgressionComponents.isExoticAwakened(stack);
                lines.add(Component.literal("[R0] " + ex.r0Title() + ": " + ex.r0Summary()).withStyle(ChatFormatting.YELLOW));
                lines.add(Component.literal((awakened ? "[R20 AWAKENED] " : "[R20 LOCKED] ") + ex.r20Title() + ": " + ex.r20Summary())
                        .withStyle(awakened ? ChatFormatting.GOLD : ChatFormatting.DARK_GRAY));
                var cat = ProgressionComponents.getCatalyst(stack);
                if (cat.unlocked()) {
                    lines.add(Component.literal("[R30 CATALYST MASTERWORK ACTIVE]").withStyle(ChatFormatting.AQUA));
                }
            }
        }

        Optional<String> gilded = ProgressionComponents.getGildedStat(stack);
        gilded.ifPresent(s -> lines.add(Component.literal("Master-Polarized Gilded +10 " + s).withStyle(ChatFormatting.GOLD)));

        if (WeaponTierClassifier.isSivaWeapon(stack)) {
            lines.add(Component.literal("~SIVA Nanite Replication~: Rapid crits/kills deploy 3 armor-sundering nanites.")
                    .withStyle(ChatFormatting.RED));
        }

        int pct = Math.round(clean * 100.0f);
        ChatFormatting cleanColor = jammed ? ChatFormatting.DARK_RED
                : (clean >= 0.75f ? ChatFormatting.GREEN : (clean >= 0.25f ? ChatFormatting.YELLOW : ChatFormatting.RED));
        lines.add(Component.literal(jammed ? "BORE STATUS: JAMMED — Double-tap [R] Reload to Rack!" : ("Bore Cleanliness: " + pct + "%"))
                .withStyle(cleanColor));
    }

    public static void appendArmorProgressionTooltip(ItemStack stack, List<Component> lines) {
        ArsenalRarity rarity = WeaponTierClassifier.rarityOfArmor(stack);
        int rank = ProgressionComponents.getArmorRank(stack);
        long xp = ProgressionComponents.getArmorXp(stack);
        long nextXp = rank < rarity.maxArmorRank ? armorXpForRank(rank + 1) : xp;
        int pols = ProgressionComponents.getArmorPolarizations(stack);
        lines.add(Component.literal(rarity.label + " • Armor Rank " + rank + "/" + rarity.maxArmorRank
                + (rank < rarity.maxArmorRank ? " (" + xp + "/" + nextXp + " XP)" : " [MAX]")
                + (pols > 0 ? "  ★x" + pols : ""))
                .withStyle(rarity.color));
        if (rarity == ArsenalRarity.EXOTIC) {
            boolean awakened = ProgressionComponents.isExoticAwakened(stack);
            lines.add(Component.literal(awakened ? "[R20 SIGNATURE AWAKENED]" : "[R20 Signature Node — Reach Rank 20 to Awaken]")
                    .withStyle(awakened ? ChatFormatting.GOLD : ChatFormatting.DARK_GRAY));
        }
    }
}
