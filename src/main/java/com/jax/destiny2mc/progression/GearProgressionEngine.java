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
import com.jax.destiny2mc.vendor.VendorBountyState;
import com.jax.destiny2mc.weapon.ServerBallisticsEngine;
import com.jax.destiny2mc.weapon.WeaponPerkRegistry;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Authoritative Progression Engine:
 * - Destiny Firearms (`DestinyGunItem`): Authentic Destiny 1 Node-by-Node Leveling! Total levels =
 *   exact number of rolled perk nodes on that gun (1-2/col on lower tiers, 2-4/col on Legendary+,
 *   plus Exotic Signature node on Exotics), unlocking row-by-row then column-by-column, with
 *   higher-tier firearms requiring more XP per node.
 * - Warframe / Tenno Weapons (`TennoGunItem`, `TennoMeleeItem`): Classic Rank 0-30 Mod Capacity curve.
 * - Armor Rank 0-20, Mote of Light 15m 2x XP Field Telemetry, Telemetry Cores, Single-Column Reroll,
 *   Polarization, Exotic Signature Awakening, Catalyst Masterwork, and Lock-Safe Dismantling.
 */
@EventBusSubscriber(modid = "destiny2mc")
public final class GearProgressionEngine {
    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    private GearProgressionEngine() {}

    @SubscribeEvent
    public static void onPlayerFirstJoinGrantCodex(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer sp)) return;
        if (sp.getPersistentData().getBoolean("aa_codex_80_granted")) return;
        sp.getPersistentData().putBoolean("aa_codex_80_granted", true);
        Item codex = ProgressionItems.item(ProgressionItems.ARSENAL_CODEX);
        if (codex != null && GunsmithRecipes.countInInventory(sp, codex) == 0) {
            ItemStack guide = new ItemStack(codex, 1);
            if (!sp.getInventory().add(guide)) {
                sp.drop(guide, false);
            }
        }
    }

    public static boolean isProgressableWeapon(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        Item item = stack.getItem();
        return item instanceof DestinyGunItem
                || item instanceof TennoGunItem
                || item instanceof TennoMeleeItem
                || item instanceof DestinyMeleeWeaponItem;
    }

    public static boolean isDestinyNodeWeapon(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof DestinyGunItem;
    }

    public static boolean isProgressableArmor(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ArsenalArmorItem;
    }

    /** XP cost for a single Destiny perk node `nodeOneBased` (`1..N`); higher-rarity firearms take longer per node! */
    public static long destinyXpStepForNode(ArsenalRarity rarity, int nodeOneBased) {
        int k = Math.max(1, nodeOneBased);
        return switch (rarity) {
            case COMMON -> 65L + 12L * (k - 1);
            case UNCOMMON -> 115L + 18L * (k - 1);
            case RARE -> 185L + 28L * (k - 1);
            case LEGENDARY -> 290L + 44L * (k - 1);
            case EXOTIC -> 420L + 62L * (k - 1);
        };
    }

    /** Cumulative XP required to unlock `nodeCount` nodes on a Destiny firearm of `rarity`. */
    public static long destinyCumulativeXpForNodes(ArsenalRarity rarity, int nodeCount) {
        int n = Math.clamp(nodeCount, 0, 40);
        long sum = 0L;
        for (int k = 1; k <= n; k++) {
            sum += destinyXpStepForNode(rarity, k);
        }
        return sum;
    }

    public static int computeDestinyUnlockedNodes(long xp, ArsenalRarity rarity, int maxNodes) {
        int n = 0;
        int cap = Math.clamp(maxNodes, 1, 40);
        while (n < cap && xp >= destinyCumulativeXpForNodes(rarity, n + 1)) {
            n++;
        }
        return n;
    }

    /** Cumulative XP threshold for Warframe/Tenno Weapon Rank r (0..30). */
    public static long weaponXpForRank(int rank) {
        int r = Math.clamp(rank, 0, 30);
        if (r <= 0) return 0L;
        return 80L * r + 18L * r * (r - 1);
    }

    /** Unified max steps: total perk nodes (`7..23`) for Destiny firearms, or `maxWeaponRank` (`5..30`) for Tenno/Melee. */
    public static int maxRankOrNodes(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return 1;
        if (stack.getItem() instanceof DestinyGunItem dg) {
            return WeaponPerkRegistry.getTotalUnlockableNodes(stack, dg.spec);
        }
        return WeaponTierClassifier.rarityOfWeapon(stack).maxWeaponRank;
    }

    /** Unified cumulative XP threshold for step `step` (node count on Destiny guns, rank on Tenno/Melee). */
    public static long xpThresholdForStep(ItemStack stack, int step) {
        if (stack != null && stack.getItem() instanceof DestinyGunItem) {
            return destinyCumulativeXpForNodes(WeaponTierClassifier.rarityOfWeapon(stack), step);
        }
        return weaponXpForRank(step);
    }

    public static boolean isWeaponMaxed(ItemStack stack) {
        return stack != null && !stack.isEmpty() && ProgressionComponents.getWeaponRank(stack) >= maxRankOrNodes(stack);
    }

    public static float masteryFraction(ItemStack stack) {
        int max = Math.max(1, maxRankOrNodes(stack));
        return Math.clamp(ProgressionComponents.getWeaponRank(stack) / (float) max, 0.0f, 1.0f);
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

    public static int computeModDrainForSlot(Player player, ItemStack stack, WeaponMod mod, int slotIndex) {
        int modRank = Math.max(0, com.jax.destiny2mc.tenno.mods.ModCollection.rank(player, mod.id()));
        int baseDrain = 4 + modRank;
        ProgressionComponents.SlotPolarity slotPol = ProgressionComponents.getSlotPolarity(stack, slotIndex);
        if (slotPol == ProgressionComponents.SlotPolarity.NONE) return baseDrain;
        ProgressionComponents.SlotPolarity cardPol = preferredPolarityForMod(mod);
        if (slotPol == cardPol) {
            return (baseDrain + 1) / 2;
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

    /** Awards active combat XP to the held weapon, worn Arsenal armor pieces, and active Vanguard Bounties. */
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
        if (precision) mult *= 1.5;
        if (binderDebuffed && killed) {
            mult *= 1.35;
            VoidBoundCombatEngine.siphonBinderCooldowns(player, 30);
        }
        if (PlayerWallet.hasFieldTelemetry(player)) {
            mult *= 2.0;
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

        VendorBountyState.recordCombatEvent(player, weapon, victim, precision, killed, false);
    }

    public static void grantWeaponXp(ServerPlayer player, ItemStack weapon, long deltaXp) {
        if (!isProgressableWeapon(weapon) || deltaXp <= 0L) return;
        ArsenalRarity rarity = WeaponTierClassifier.rarityOfWeapon(weapon);

        if (weapon.getItem() instanceof DestinyGunItem dg) {
            if (player != null) {
                WeaponPerkRegistry.ensureDualRollInitialized(weapon, dg.spec, player.getRandom());
            }
            int maxNodes = WeaponPerkRegistry.getTotalUnlockableNodes(weapon, dg.spec);
            int prevNodes = ProgressionComponents.getWeaponRank(weapon);
            long prevXp = ProgressionComponents.getWeaponXp(weapon);
            long capXp = destinyCumulativeXpForNodes(rarity, maxNodes);
            long nextXp = Math.min(capXp, prevXp + deltaXp);
            int nextNodes = computeDestinyUnlockedNodes(nextXp, rarity, maxNodes);

            ItemStack copy = weapon.copy();
            copy.set(ProgressionComponents.CURRENT_XP.get(), nextXp);
            copy.set(ProgressionComponents.WEAPON_RANK.get(), nextNodes);

            if (rarity == ArsenalRarity.EXOTIC) {
                var cat = ProgressionComponents.getCatalyst(copy);
                int kills = cat.masteryKills() + 1;
                boolean fullNodes = nextNodes >= maxNodes;
                copy.set(ProgressionComponents.CATALYST_STATE.get(),
                        new ProgressionComponents.CatalystData(cat.installed() || fullNodes,
                                cat.unlocked() || (fullNodes && (cat.installed() || kills >= 50)), kills));
            }
            WeaponPerkRegistry.syncStoredPerksToRoll(copy, dg.spec, WeaponPerkRegistry.resolveRoll(copy, dg.spec));
            weapon.applyComponents(copy.getComponentsPatch());

            if (nextNodes > prevNodes && player != null) {
                String nodeLabel = WeaponPerkRegistry.describeNodeOneBased(weapon, dg.spec, nextNodes);
                ServerBallisticsEngine.playSound(player.level(), player.getX(), player.getY(), player.getZ(),
                        "entity.player.levelup", 0.65f, 1.45f);
                player.displayClientMessage(Component.literal(
                        weapon.getHoverName().getString() + " unlocked Node " + nextNodes + "/" + maxNodes
                                + " [" + nodeLabel + "] — Press [I] to inspect!")
                        .withStyle(rarity.color), true);
            }
            return;
        }

        // Tenno / Melee Rank 0-30 Mod Capacity curve
        int maxRank = rarity.maxWeaponRank;
        int prevRank = ProgressionComponents.getWeaponRank(weapon);
        long prevXp = ProgressionComponents.getWeaponXp(weapon);
        long capXp = weaponXpForRank(maxRank);
        long nextXp = Math.min(capXp, prevXp + deltaXp);
        int nextRank = computeWeaponRank(nextXp, maxRank);

        ItemStack copy = weapon.copy();
        copy.set(ProgressionComponents.CURRENT_XP.get(), nextXp);
        copy.set(ProgressionComponents.WEAPON_RANK.get(), nextRank);
        weapon.applyComponents(copy.getComponentsPatch());

        if (nextRank > prevRank && player != null) {
            ServerBallisticsEngine.playSound(player.level(), player.getX(), player.getY(), player.getZ(),
                    "entity.player.levelup", 0.65f, 1.45f);
            player.displayClientMessage(Component.literal(
                    weapon.getHoverName().getString() + " reached Tenno Rank " + nextRank + "/" + maxRank + "!")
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

    private static void checkMasterPolarizedOrCatalystMultikill(ServerPlayer player, ItemStack weapon,
                                                                LivingEntity victim, long now) {
        int pols = ProgressionComponents.getPolarizationCount(weapon);
        boolean masterPol = pols >= 3;
        boolean catActive = WeaponTierClassifier.isTrueExoticWeapon(weapon)
                && isWeaponMaxed(weapon)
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
        if (isWeaponMaxed(targetWeapon)) {
            player.displayClientMessage(Component.literal("Target weapon is already Fully Upgraded."), true);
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

    public static void toggleItemLock(ServerPlayer player, int slotIndex) {
        if (slotIndex < 0 || slotIndex >= player.getInventory().getContainerSize()) return;
        ItemStack stack = player.getInventory().getItem(slotIndex);
        if (stack.isEmpty() || (!isProgressableWeapon(stack) && !isProgressableArmor(stack))) return;
        boolean nextLocked = !ProgressionComponents.isItemLocked(stack);
        ItemStack copy = stack.copy();
        copy.set(ProgressionComponents.ITEM_LOCKED.get(), nextLocked);
        player.getInventory().setItem(slotIndex, copy);
        player.getInventory().setChanged();
        player.containerMenu.broadcastChanges();
        ServerBallisticsEngine.playSound(player.level(), player.getX(), player.getY(), player.getZ(),
                "ui.button.click", 0.65f, nextLocked ? 0.9f : 1.3f);
        player.displayClientMessage(Component.literal(
                stack.getHoverName().getString() + (nextLocked ? " [LOCKED]" : " [UNLOCKED]"))
                .withStyle(nextLocked ? ChatFormatting.GOLD : ChatFormatting.GRAY), true);
    }

    public static void dismantleItemInSlot(ServerPlayer player, int slotIndex) {
        if (slotIndex < 0 || slotIndex >= player.getInventory().getContainerSize()) return;
        ItemStack stack = player.getInventory().getItem(slotIndex);
        if (stack.isEmpty() || (!isProgressableWeapon(stack) && !isProgressableArmor(stack))) return;
        if (ProgressionComponents.isItemLocked(stack)) {
            player.displayClientMessage(Component.literal(
                    "Item is Locked! Press [L] in Examine to unlock before dismantling.")
                    .withStyle(ChatFormatting.GOLD), true);
            return;
        }

        boolean weapon = isProgressableWeapon(stack);
        ArsenalRarity rarity = weapon ? WeaponTierClassifier.rarityOfWeapon(stack) : WeaponTierClassifier.rarityOfArmor(stack);
        int rank = weapon ? ProgressionComponents.getWeaponRank(stack) : ProgressionComponents.getArmorRank(stack);
        float frac = weapon ? masteryFraction(stack) : (rank / (float) Math.max(1, rarity.maxArmorRank));
        long lifetimeXp = weapon ? ProgressionComponents.getWeaponXp(stack) : ProgressionComponents.getArmorXp(stack);
        String sourceName = stack.getHoverName().getString();
        String arch = weapon ? WeaponTierClassifier.archetypeKey(stack) : "armor";

        player.getInventory().setItem(slotIndex, ItemStack.EMPTY);

        switch (rarity) {
            case COMMON -> PlayerWallet.addGlimmer(player, 150 + rank * 25);
            case UNCOMMON -> {
                int glimmer = 300 + rank * 40;
                if (frac >= 0.95f) {
                    PlayerWallet.addGlimmer(player, glimmer * 2);
                    PlayerWallet.addModComponents(player, 4);
                } else {
                    PlayerWallet.addGlimmer(player, glimmer);
                    if (frac >= 0.45f) PlayerWallet.addModComponents(player, 1);
                }
            }
            case RARE -> {
                PlayerWallet.addGlimmer(player, 600 + rank * 35);
                if (frac >= 0.50f) PlayerWallet.addModComponents(player, 5);
                if (frac >= 0.95f || (!weapon && rank >= 15)) {
                    ItemStack calib = new ItemStack(ProgressionItems.item(ProgressionItems.FOUNDRY_CALIBRATION_DATA), 1);
                    if (!player.addItem(calib)) player.drop(calib, false);
                }
            }
            case LEGENDARY -> {
                PlayerWallet.addGlimmer(player, 1000 + rank * 45);
                PlayerWallet.addLegendaryShards(player, 4 + (frac >= 0.75f ? 3 : 0));
                if (frac >= 0.40f) PlayerWallet.addModComponents(player, 6);
            }
            case EXOTIC -> {
                PlayerWallet.addGlimmer(player, 2000);
                PlayerWallet.addLegendaryShards(player, 10);
                PlayerWallet.addEnhancementCores(player, 1);
            }
        }

        if (weapon && frac >= 0.40f && lifetimeXp >= 100L) {
            ItemStack core = new ItemStack(ProgressionItems.item(ProgressionItems.TELEMETRY_CORE), 1);
            core.set(ProgressionComponents.TELEMETRY_CORE_DATA.get(),
                    new ProgressionComponents.TelemetryCoreData(arch, sourceName, Math.max(50L, lifetimeXp / 2L)));
            if (!player.addItem(core)) player.drop(core, false);
        }

        player.getInventory().setChanged();
        player.containerMenu.broadcastChanges();
        ServerBallisticsEngine.playSound(player.level(), player.getX(), player.getY(), player.getZ(),
                "block.anvil.destroy", 0.7f, 1.35f);
        player.displayClientMessage(Component.literal("Dismantled " + sourceName + ".")
                .withStyle(ChatFormatting.YELLOW), true);
    }

    // --- Destiny Weapon Polarization (Armory Foundry when All Perk Nodes are Unlocked!) ---
    public static void tryDestinyPolarize(ServerPlayer player, int slotIndex, String requestedGildedStat) {
        if (!BenchAccess.permits(player) && !player.isCreative()) {
            player.displayClientMessage(Component.literal("Requires Armory Foundry Workbench."), true);
            return;
        }
        if (slotIndex < 0 || slotIndex >= player.getInventory().getContainerSize()) return;
        ItemStack stack = player.getInventory().getItem(slotIndex);
        if (!(stack.getItem() instanceof DestinyGunItem dg)) return;

        WeaponPerkRegistry.ensureDualRollInitialized(stack, dg.spec, player.getRandom());
        ArsenalRarity rarity = WeaponTierClassifier.rarityOfWeapon(stack);
        int maxPol = rarity.maxDestinyWeaponPolarizations;
        int curPol = ProgressionComponents.getPolarizationCount(stack);
        int maxNodes = WeaponPerkRegistry.getTotalUnlockableNodes(stack, dg.spec);
        int curNodes = ProgressionComponents.getWeaponRank(stack);
        if (maxPol <= 0 || curPol >= maxPol) {
            player.displayClientMessage(Component.literal("Weapon is already at maximum Polarization."), true);
            return;
        }
        if (curNodes < maxNodes && !player.isCreative()) {
            player.displayClientMessage(Component.literal("Unlock all " + maxNodes + " Perk Nodes (" + curNodes + "/" + maxNodes + ") to Polarize."), true);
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
        for (int socket = 0; socket < 4 && currentPins.size() < maxPinCount; socket++) {
            String pinToken = socket + ":" + WeaponPerkRegistry.getStoredPerk(stack, dg.spec, socket);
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

        ItemStack copy = stack.copy();
        WeaponPerkRegistry.rerollUnpinnedColumns(copy, dg.spec, player.getRandom(), pinnedSockets);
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
                "Polarization " + nextPol + " Complete! ★ Pinned columns stay unlocked at 0 XP; unpinned columns rolled fresh options.")
                .withStyle(ChatFormatting.LIGHT_PURPLE), true);
    }

    public static void tryWarframeForma(ServerPlayer player, int slotIndex, int modSlotIndex, int polarityCode) {
        if (!BenchAccess.permits(player) && !player.isCreative()) {
            player.displayClientMessage(Component.literal("Requires Armory Foundry Workbench."), true);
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
            player.displayClientMessage(Component.literal("Must reach Tenno Rank " + rarity.maxWeaponRank + " before applying Forma."), true);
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
                "Embedded " + pol.label + " Polarity on Slot " + (modSlotIndex + 1) + "! (Foundry Floor retained)")
                .withStyle(ChatFormatting.AQUA), true);
    }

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
        int reqNodes = maxRankOrNodes(stack);
        if (ProgressionComponents.getWeaponRank(stack) < reqNodes && !player.isCreative()) {
            player.displayClientMessage(Component.literal("Unlock all " + reqNodes + " Weapon Nodes to awaken [" + spec.r20Title() + "]."), true);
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
                "Awakened Exotic Signature Node: [" + spec.r20Title() + "]!").withStyle(ChatFormatting.GOLD), true);
    }

    public static boolean isRank20Awakened(Player player, ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        if (ProgressionComponents.isExoticAwakened(stack)) return true;
        return player != null && player.isCreative() && isWeaponMaxed(stack);
    }

    public static boolean isArmorRank20Awakened(Player player, ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        if (ProgressionComponents.isExoticAwakened(stack)) return true;
        return player != null && player.isCreative() && ProgressionComponents.getArmorRank(stack) >= 20;
    }

    public static void tryEvolveKhvostov(ServerPlayer player, int slotIndex) {
        if (slotIndex < 0 || slotIndex >= player.getInventory().getContainerSize()) return;
        ItemStack stack = player.getInventory().getItem(slotIndex);
        if (!"khvostov_7g_02".equals(WeaponTierClassifier.itemId(stack))) return;
        if (!isWeaponMaxed(stack) && !player.isCreative()) {
            player.displayClientMessage(Component.literal("Unlock all perk nodes on Khvostov 7G-02 before restoring Exotic 7G-0X."), true);
            return;
        }
        Item coil = FactionComponents.itemForFaction("fallen");
        Item calib = ProgressionItems.item(ProgressionItems.FOUNDRY_CALIBRATION_DATA);
        if (!player.isCreative()) {
            if (GunsmithRecipes.countInInventory(player, coil) < 8
                    || GunsmithRecipes.countInInventory(player, calib) < 1
                    || !PlayerWallet.canAfford(player, 2500, 0, 0, 1)) {
                player.displayClientMessage(Component.literal(
                        "Requires Fully Upgraded Khvostov 7G-02, 1 Foundry Calibration Data, 8 Ether Induction Coils, 2,500 Glimmer & 1 Enhancement Core."), true);
                return;
            }
            GunsmithRecipes.consumeFromInventory(player, coil, 8);
            GunsmithRecipes.consumeFromInventory(player, calib, 1);
            PlayerWallet.spend(player, 2500, 0, 0, 1);
        }
        ItemStack exoticKhvostov = ModRegistries.createWeaponStackByIndex(0);
        WeaponPerkRegistry.initializeFreshDualRoll(exoticKhvostov, player.getRandom());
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
            case ProgressionPayloads.ACTION_SELECT_PERK_ROW ->
                    WeaponPerkRegistry.serverSelectPerkRow(player, payload.inventorySlot(), payload.paramA(), payload.paramB());
            case ProgressionPayloads.ACTION_TOGGLE_LOCK -> toggleItemLock(player, payload.inventorySlot());
            case ProgressionPayloads.ACTION_FOUNDRY_REFACTOR -> FoundryEngine.tryRerollWeaponColumn(player, payload.inventorySlot(), payload.paramA());
            case ProgressionPayloads.ACTION_FOUNDRY_ENGRAM_CRAFT -> FoundryEngine.executeProgramOnServer(player, payload.paramA());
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
        boolean maxed = isWeaponMaxed(stack);
        ItemStack copy = stack.copy();
        copy.set(ProgressionComponents.CATALYST_STATE.get(),
                new ProgressionComponents.CatalystData(true, cat.unlocked() || maxed, cat.masteryKills()));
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
        if (!(stack.getItem() instanceof DestinyGunItem dg)) return;
        int pols = ProgressionComponents.getPolarizationCount(stack);
        int limit = pols >= 3 ? 4 : (pols == 2 ? 3 : (pols == 1 ? 2 : 1));
        int colon = pinSpec.indexOf(':');
        if (colon <= 0) return;
        String sockPrefix = pinSpec.substring(0, colon + 1);
        List<String> pins = new ArrayList<>(ProgressionComponents.getPinnedNodes(stack));
        boolean removed = pins.removeIf(s -> s.startsWith(sockPrefix));
        if (!removed) {
            if (pins.size() >= limit) {
                player.displayClientMessage(Component.literal("Pin limit reached (" + limit + " pinned column(s) at Polarization ★x" + pols + ").")
                        .withStyle(ChatFormatting.RED), true);
                return;
            }
            int sock = Integer.parseInt(pinSpec.substring(0, colon));
            pins.add(sock + ":" + WeaponPerkRegistry.getStoredPerk(stack, dg.spec, sock));
        }
        ItemStack copy = stack.copy();
        copy.set(ProgressionComponents.PINNED_NODES.get(), List.copyOf(pins));
        player.getInventory().setItem(slotIndex, copy);
        player.getInventory().setChanged();
        player.containerMenu.broadcastChanges();
        player.displayClientMessage(Component.literal(
                (removed ? "Unpinned " : "Pinned ") + WeaponPerkRegistry.getSlotTitle(Integer.parseInt(pinSpec.substring(0, colon)))
                        + " (" + pins.size() + "/" + limit + ")").withStyle(ChatFormatting.LIGHT_PURPLE), true);
    }

    public static void appendWeaponProgressionTooltip(ItemStack stack, List<Component> lines) {
        ArsenalRarity rarity = WeaponTierClassifier.rarityOfWeapon(stack);
        int rank = ProgressionComponents.getWeaponRank(stack);
        int maxSteps = maxRankOrNodes(stack);
        long xp = ProgressionComponents.getWeaponXp(stack);
        long nextXp = rank < maxSteps ? xpThresholdForStep(stack, rank + 1) : xp;
        int pols = ProgressionComponents.getPolarizationCount(stack);
        float clean = ProgressionComponents.getDurabilityState(stack);
        boolean jammed = ProgressionComponents.isJammed(stack);

        String polText = pols > 0 ? "  ★x" + pols : "";
        String stepNoun = isDestinyNodeWeapon(stack) ? "Nodes " : "Rank ";
        lines.add(Component.literal(rarity.label + " • " + stepNoun + Math.min(rank, maxSteps) + "/" + maxSteps
                + (rank < maxSteps ? " (" + xp + "/" + nextXp + " XP)" : " [MASTERED]") + polText)
                .withStyle(rarity.color));

        if (rarity == ArsenalRarity.EXOTIC) {
            WeaponTierClassifier.ExoticAwakeningSpec ex = WeaponTierClassifier.EXOTIC_SPECS.get(WeaponTierClassifier.itemId(stack));
            if (ex != null) {
                boolean awakened = ProgressionComponents.isExoticAwakened(stack);
                lines.add(Component.literal("[INTRINSIC] " + ex.r0Title() + ": " + ex.r0Summary()).withStyle(ChatFormatting.YELLOW));
                lines.add(Component.literal((awakened ? "[AWAKENED] " : "[FINAL NODE] ") + ex.r20Title() + ": " + ex.r20Summary())
                        .withStyle(awakened ? ChatFormatting.GOLD : ChatFormatting.DARK_GRAY));
                var cat = ProgressionComponents.getCatalyst(stack);
                if (cat.unlocked()) {
                    lines.add(Component.literal("[CATALYST MASTERWORK ACTIVE]").withStyle(ChatFormatting.AQUA));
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
        if (!isProgressableArmor(stack)) return;
        ArsenalRarity rarity = WeaponTierClassifier.rarityOfArmor(stack);
        int rank = ProgressionComponents.getArmorRank(stack);
        long xp = ProgressionComponents.getArmorXp(stack);
        long nextXp = rank < rarity.maxArmorRank ? armorXpForRank(rank + 1) : xp;
        int pols = ProgressionComponents.getArmorPolarizations(stack);
        String polStr = pols > 0 ? "  ★x" + pols : "";
        lines.add(Component.literal(rarity.label + " Armor • Rank " + rank + "/" + rarity.maxArmorRank
                + (rank < rarity.maxArmorRank ? " (" + xp + "/" + nextXp + " XP)" : " [MAX]") + polStr)
                .withStyle(rarity.color));
        if (ProgressionComponents.isItemLocked(stack)) {
            lines.add(Component.literal("[LOCKED]").withStyle(ChatFormatting.GOLD));
        }
        if (WeaponTierClassifier.isTrueExoticArmor(stack)) {
            boolean awakened = ProgressionComponents.isExoticAwakened(stack);
            lines.add(Component.literal(awakened ? "[R20 SIGNATURE AWAKENED]" : "[Reach Rank 20 to Awaken Signature Exotic Perk]")
                    .withStyle(awakened ? ChatFormatting.GOLD : ChatFormatting.DARK_GRAY));
        }
    }
}
