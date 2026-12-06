package com.jax.destiny2mc.progression;

import com.jax.destiny2mc.ModRegistries;
import com.jax.destiny2mc.ageless.materials.BenchAccess;
import com.jax.destiny2mc.ageless.materials.FactionComponents;
import com.jax.destiny2mc.gunsmith.GunsmithRecipes;
import com.jax.destiny2mc.item.DestinyGunItem;
import com.jax.destiny2mc.item.ExoticEngramItem;
import com.jax.destiny2mc.weapon.ServerBallisticsEngine;
import com.jax.destiny2mc.weapon.WeaponPerkRegistry;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Unified Armory Foundry Engine:
 * 1. Engram Synthesis & Focusing (past Uncommon: Rare Engram synthesis, Legendary Engram synthesis,
 *    8-Faction Armory Focusing, SIVA Replication Focusing, Floor & Knockout Exotic Decoding).
 * 2. Single-Column Perk Rerolling (resets ONE whole vertical column `0..5` at a time with 1-2 perks
 *    on lower tiers or 2-4 perks on Legendary/SIVA/Exotic, leaving the other 5 columns untouched!).
 */
public final class FoundryEngine {
    public record FoundryProgram(
            int id,
            String title,
            String subtitle,
            String detail,
            ArsenalRarity rarity,
            int glimmerCost,
            int modCompCost,
            int shardCost,
            String factionSalvage,
            int salvageCount,
            ResourceLocation engramOrPartItem,
            int engramOrPartCount
    ) {}

    public static final String[] FACTIONS = {
            "fallen", "hive", "vex", "cabal", "taken", "scorn", "dread", "corpus"
    };

    public static final String[] FACTION_TITLES = {
            "Eliksni Scavenger Focusing",
            "Hive Brood Focusing",
            "Vex Network Focusing",
            "Imperial Cabal Focusing",
            "Taken Blight Focusing",
            "Scorn Barony Focusing",
            "Dread Pyramid Focusing",
            "Corpus Solaris Focusing"
    };

    private static final List<FoundryProgram> PROGRAMS = buildPrograms();

    private FoundryEngine() {}

    private static List<FoundryProgram> buildPrograms() {
        List<FoundryProgram> list = new ArrayList<>();
        list.add(new FoundryProgram(
                0, "Synthesize Rare Engram", "Foundry Engram Matrix • Rare Tier",
                "Compresses Glimmer, Mod Components, and Faction Salvage into an Encrypted Rare Engram (1-2 perks/col).",
                ArsenalRarity.RARE, 500, 3, 0, "any", 4, null, 0
        ));
        list.add(new FoundryProgram(
                1, "Decode Carried Floor Engram", "Cryptarch Telemetry • Uncommon / Rare / Legendary",
                "Decodes the first Encrypted Floor Engram in your inventory (1-2 perks/col on Uncommon/Rare, 2-4 on Legendary).",
                ArsenalRarity.RARE, 200, 0, 0, "", 0, null, 0
        ));
        list.add(new FoundryProgram(
                2, "Synthesize Legendary Engram", "Foundry Engram Matrix • Legendary Tier",
                "Forges an Encrypted Legendary Engram from Foundry Calibration Data, Mod Components, and Salvage.",
                ArsenalRarity.LEGENDARY, 1250, 5, 0, "any", 6,
                ProgressionItems.FOUNDRY_CALIBRATION_DATA, 1
        ));
        for (int i = 0; i < FACTIONS.length; i++) {
            String f = FACTIONS[i];
            list.add(new FoundryProgram(
                    3 + i, FACTION_TITLES[i], "Focused Legendary/Rare Armory • " + f.toUpperCase(),
                    "Focuses 1 Legendary Engram + " + f.toUpperCase() + " salvage into a faction weapon rolling 2-4 perks per column.",
                    ArsenalRarity.LEGENDARY, 450, 0, 0, f, 6,
                    ProgressionItems.LEGENDARY_ENGRAM, 1
            ));
        }
        list.add(new FoundryProgram(
                11, "SIVA Replication Focusing", "~CONSUME ENHANCE REPLICATE~ • Plaguelands",
                "Splices 1 Legendary Engram + Dormant SIVA Cluster + SIVA Particulate into a SIVA weapon (3-4 trait perks/col).",
                ArsenalRarity.LEGENDARY, 900, 0, 2, "siva", 6,
                ProgressionItems.LEGENDARY_ENGRAM, 1
        ));
        list.add(new FoundryProgram(
                12, "Decode Stabilized Exotic Engram", "100% Knockout Protection • Pinnacle",
                "Decrypts a ritual-stabilized Exotic Engram into a guaranteed unowned Exotic (2-4 perks/col + Signature Node).",
                ArsenalRarity.EXOTIC, 500, 0, 0, "", 0,
                ResourceLocation.fromNamespaceAndPath("destiny2mc", "exotic_engram"), 1
        ));
        return List.copyOf(list);
    }

    public static List<FoundryProgram> programs() {
        return PROGRAMS;
    }

    public static FoundryProgram programById(int id) {
        return id >= 0 && id < PROGRAMS.size() ? PROGRAMS.get(id) : PROGRAMS.get(0);
    }

    public static ItemStack previewStack(int programId) {
        FoundryProgram p = programById(programId);
        return switch (p.id()) {
            case 0 -> new ItemStack(ProgressionItems.item(ProgressionItems.RARE_ENGRAM));
            case 1, 2 -> new ItemStack(ProgressionItems.item(ProgressionItems.LEGENDARY_ENGRAM));
            case 11 -> new ItemStack(ProgressionItems.item(ProgressionItems.DORMANT_SIVA_CLUSTER));
            case 12 -> new ItemStack((Item) ModRegistries.EXOTIC_ENGRAM.get());
            default -> new ItemStack(FactionComponents.itemForFaction(p.factionSalvage()));
        };
    }

    public static int countTotalSalvage(Player player) {
        if (player == null) return 0;
        int total = 0;
        for (var part : FactionComponents.ALL) {
            total += GunsmithRecipes.countInInventory(player, part.item());
        }
        return total;
    }

    private static void consumeAnySalvage(Player player, int amount) {
        int rem = amount;
        for (var part : FactionComponents.ALL) {
            if (rem <= 0) break;
            int have = GunsmithRecipes.countInInventory(player, part.item());
            if (have > 0) {
                int take = Math.min(rem, have);
                GunsmithRecipes.consumeFromInventory(player, part.item(), take);
                rem -= take;
            }
        }
    }

    public static int countCarryFloorEngrams(Player p) {
        if (p == null) return 0;
        int c = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            if (p.getInventory().getItem(i).getItem() instanceof ProgressionItems.FloorEngramItem) {
                c += p.getInventory().getItem(i).getCount();
            }
        }
        return c;
    }

    public static int countStabilizedExoticEngrams(Player p) {
        if (p == null) return 0;
        int c = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack st = p.getInventory().getItem(i);
            if (st.getItem() instanceof ExoticEngramItem && (p.isCreative() || ExoticRitualAndLoadoutEngine.isEngramStabilized(st))) {
                c += st.getCount();
            }
        }
        return c;
    }

    public static boolean canExecuteProgram(Player p, int programId) {
        if (p == null || p.isSpectator()) return false;
        if (p.isCreative()) return true;
        FoundryProgram prog = programById(programId);
        if (PlayerWallet.glimmer(p) < prog.glimmerCost()
                || PlayerWallet.modComponents(p) < prog.modCompCost()
                || PlayerWallet.legendaryShards(p) < prog.shardCost()) {
            return false;
        }
        if (prog.id() == 1) return countCarryFloorEngrams(p) > 0;
        if (prog.id() == 12) return countStabilizedExoticEngrams(p) > 0;
        if (prog.engramOrPartItem() != null && prog.engramOrPartCount() > 0) {
            Item req = BuiltInRegistries.ITEM.get(prog.engramOrPartItem());
            if (GunsmithRecipes.countInInventory(p, req) < prog.engramOrPartCount()) return false;
        }
        if ("any".equals(prog.factionSalvage())) return countTotalSalvage(p) >= prog.salvageCount();
        if ("siva".equals(prog.factionSalvage())) {
            Item part = ProgressionItems.item(ProgressionItems.SIVA_PARTICULATE);
            Item cluster = ProgressionItems.item(ProgressionItems.DORMANT_SIVA_CLUSTER);
            return GunsmithRecipes.countInInventory(p, part) >= prog.salvageCount()
                    && GunsmithRecipes.countInInventory(p, cluster) >= 1;
        }
        if (!prog.factionSalvage().isEmpty()) {
            Item salv = FactionComponents.itemForFaction(prog.factionSalvage());
            return GunsmithRecipes.countInInventory(p, salv) >= prog.salvageCount();
        }
        return true;
    }

    public static void executeProgramOnServer(ServerPlayer player, int programId) {
        if (player == null || player.isSpectator()) return;
        if (!BenchAccess.permits(player) && !player.isCreative()) {
            player.displayClientMessage(Component.literal("Requires Armory Foundry or Cryptarch Decoder.").withStyle(ChatFormatting.RED), true);
            return;
        }
        FoundryProgram prog = programById(programId);
        if (!canExecuteProgram(player, programId)) {
            player.displayClientMessage(Component.literal("Insufficient Engrams, Salvage, or Wallet Currency for " + prog.title() + ".")
                    .withStyle(ChatFormatting.RED), true);
            return;
        }

        if (prog.id() == 1) {
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                ItemStack st = player.getInventory().getItem(i);
                if (st.getItem() instanceof ProgressionItems.FloorEngramItem floor) {
                    if (!player.isCreative() && !PlayerWallet.spend(player, prog.glimmerCost(), 0, 0, 0)) return;
                    ItemStack reward = rollFocusedOrTierWeapon(player, floor.tier, null, false);
                    if (!player.isCreative()) st.shrink(1);
                    grantStack(player, reward);
                    ServerBallisticsEngine.playSound(player.level(), player.getX(), player.getY(), player.getZ(),
                            "block.amethyst_block.chime", 1.0f, 1.35f);
                    player.displayClientMessage(Component.literal("Foundry Decoded [" + floor.tier.label + "] -> "
                            + reward.getHoverName().getString()).withStyle(floor.tier.color), true);
                    return;
                }
            }
            return;
        }

        if (prog.id() == 12) {
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                ItemStack st = player.getInventory().getItem(i);
                if (st.getItem() instanceof ExoticEngramItem && (player.isCreative() || ExoticRitualAndLoadoutEngine.isEngramStabilized(st))) {
                    ExoticRitualAndLoadoutEngine.tryDecodeAtStation(player, st);
                    return;
                }
            }
            return;
        }

        if (!player.isCreative()) {
            if (!PlayerWallet.spend(player, prog.glimmerCost(), prog.modCompCost(), prog.shardCost(), 0)) return;
            if (prog.engramOrPartItem() != null && prog.engramOrPartCount() > 0) {
                GunsmithRecipes.consumeFromInventory(player, BuiltInRegistries.ITEM.get(prog.engramOrPartItem()), prog.engramOrPartCount());
            }
            if ("any".equals(prog.factionSalvage())) {
                consumeAnySalvage(player, prog.salvageCount());
            } else if ("siva".equals(prog.factionSalvage())) {
                GunsmithRecipes.consumeFromInventory(player, ProgressionItems.item(ProgressionItems.SIVA_PARTICULATE), prog.salvageCount());
                GunsmithRecipes.consumeFromInventory(player, ProgressionItems.item(ProgressionItems.DORMANT_SIVA_CLUSTER), 1);
            } else if (!prog.factionSalvage().isEmpty()) {
                GunsmithRecipes.consumeFromInventory(player, FactionComponents.itemForFaction(prog.factionSalvage()), prog.salvageCount());
            }
        }

        ItemStack out;
        if (prog.id() == 0) {
            out = new ItemStack(ProgressionItems.item(ProgressionItems.RARE_ENGRAM), 1);
        } else if (prog.id() == 2) {
            out = new ItemStack(ProgressionItems.item(ProgressionItems.LEGENDARY_ENGRAM), 1);
        } else if (prog.id() == 11) {
            out = rollFocusedOrTierWeapon(player, ArsenalRarity.LEGENDARY, null, true);
        } else {
            out = rollFocusedOrTierWeapon(player, ArsenalRarity.LEGENDARY, prog.factionSalvage(), false);
        }

        grantStack(player, out);
        ServerBallisticsEngine.playSound(player.level(), player.getX(), player.getY(), player.getZ(),
                "block.smithing_table.use", 0.95f, 1.3f);
        player.displayClientMessage(Component.literal("Foundry Forged: " + out.getHoverName().getString() + "!")
                .withStyle(prog.rarity().color), true);
    }

    public static ItemStack rollFocusedOrTierWeapon(ServerPlayer player, ArsenalRarity minRarity,
                                                    String targetFaction, boolean sivaOnly) {
        List<Item> pool = new ArrayList<>();
        for (Item item : BuiltInRegistries.ITEM) {
            ResourceLocation key = BuiltInRegistries.ITEM.getKey(item);
            if (!"destiny2mc".equals(key.getNamespace())) continue;
            ItemStack probe = new ItemStack(item);
            if (!GearProgressionEngine.isProgressableWeapon(probe)) continue;
            ArsenalRarity r = WeaponTierClassifier.rarityOfWeapon(probe);
            if (r == ArsenalRarity.EXOTIC) continue;

            if (sivaOnly) {
                if (WeaponTierClassifier.isSivaWeapon(probe)) pool.add(item);
                continue;
            }
            if (targetFaction != null && !targetFaction.isEmpty()) {
                if ((r == ArsenalRarity.LEGENDARY || r == ArsenalRarity.RARE)
                        && targetFaction.equals(WeaponTierClassifier.factionForWeapon(probe))) {
                    pool.add(item);
                    if (r == ArsenalRarity.LEGENDARY) pool.add(item);
                }
                continue;
            }
            if (r == minRarity) {
                pool.add(item);
            }
        }

        if (pool.isEmpty()) {
            pool.add(ModRegistries.createWeaponStackByIndex(1).getItem());
        }
        Item chosen = pool.get(player.getRandom().nextInt(pool.size()));
        ItemStack stack = new ItemStack(chosen, 1);
        WeaponPerkRegistry.initializeFreshDualRoll(stack, player.getRandom());
        return stack;
    }

    /**
     * Foundry Single-Column Perk Reroll:
     * Re-rolls ONE WHOLE VERTICAL COLUMN (`targetSocket` in `0..5`: Barrel, Magazine, Trait 1, Trait 2,
     * Masterwork, or Mod) with `1-2` options (Common/Uncommon/Rare) or `2-4` options (Legendary/SIVA/Exotic),
     * leaving the other 5 columns 100% untouched! Respects ★ Pinning and [L] Item Lock.
     */
    public static void tryRerollWeaponColumn(ServerPlayer player, int slotIndex, int targetSocket) {
        if (!BenchAccess.permits(player) && !player.isCreative()) {
            player.displayClientMessage(Component.literal("Requires Armory Foundry Workbench.").withStyle(ChatFormatting.RED), true);
            return;
        }
        if (slotIndex < 0 || slotIndex >= player.getInventory().getContainerSize()) return;
        ItemStack stack = player.getInventory().getItem(slotIndex);
        if (stack.isEmpty() || !(stack.getItem() instanceof DestinyGunItem dg)) {
            player.displayClientMessage(Component.literal("Select a Destiny firearm to Reroll a Perk Column."), true);
            return;
        }
        if (ProgressionComponents.isItemLocked(stack)) {
            player.displayClientMessage(Component.literal(
                    "Weapon is Locked! Press [L] in Examine or Foundry to unlock before Rerolling a Column.")
                    .withStyle(ChatFormatting.GOLD), true);
            return;
        }
        int sock = Math.clamp(targetSocket, 0, WeaponPerkRegistry.SLOT_COUNT - 1);
        String colTitle = WeaponPerkRegistry.getSlotTitle(sock);
        if (WeaponPerkRegistry.isSlotPinned(stack, sock)) {
            player.displayClientMessage(Component.literal(
                    "Column [" + colTitle + "] is ★ Pinned! Press [F] to unpin this column before Rerolling it.")
                    .withStyle(ChatFormatting.GOLD), true);
            return;
        }

        ArsenalRarity rarity = WeaponTierClassifier.rarityOfWeapon(stack);
        int glimmerCost = switch (rarity) {
            case COMMON, UNCOMMON -> 250;
            case RARE -> 450;
            case LEGENDARY -> 750;
            case EXOTIC -> 1000;
        };
        int shardCost = rarity == ArsenalRarity.LEGENDARY ? 2 : (rarity == ArsenalRarity.EXOTIC ? 3 : 0);
        int calibCost = rarity.ordinal() >= ArsenalRarity.RARE.ordinal() ? 1 : 0;
        int salvageCost = rarity.ordinal() >= ArsenalRarity.LEGENDARY.ordinal() ? 4 : (rarity == ArsenalRarity.RARE ? 3 : 2);

        Item salvage = FactionComponents.itemForFaction(WeaponTierClassifier.factionForWeapon(stack));
        Item calib = ProgressionItems.item(ProgressionItems.FOUNDRY_CALIBRATION_DATA);

        if (!player.isCreative()) {
            if (!PlayerWallet.canAfford(player, glimmerCost, 0, shardCost, 0)
                    || GunsmithRecipes.countInInventory(player, salvage) < salvageCost
                    || (calibCost > 0 && GunsmithRecipes.countInInventory(player, calib) < calibCost)) {
                player.displayClientMessage(Component.literal(
                        "Column Reroll [" + colTitle + "] requires " + glimmerCost + " Glimmer"
                                + (shardCost > 0 ? ", " + shardCost + " Shards" : "")
                                + (calibCost > 0 ? ", 1 Foundry Calibration Data" : "")
                                + ", and " + salvageCost + " " + salvage.getDescription().getString() + ".")
                        .withStyle(ChatFormatting.RED), true);
                return;
            }
            PlayerWallet.spend(player, glimmerCost, 0, shardCost, 0);
            GunsmithRecipes.consumeFromInventory(player, salvage, salvageCost);
            if (calibCost > 0) GunsmithRecipes.consumeFromInventory(player, calib, calibCost);
        }

        ItemStack copy = stack.copy();
        WeaponPerkRegistry.rerollSingleColumn(copy, dg.spec, sock, player.getRandom());
        int rolledCount = WeaponPerkRegistry.resolveRoll(copy, dg.spec).columnSize(sock);
        player.getInventory().setItem(slotIndex, copy);
        player.getInventory().setChanged();
        player.containerMenu.broadcastChanges();

        ServerBallisticsEngine.playSound(player.level(), player.getX(), player.getY(), player.getZ(),
                "block.anvil.use", 0.75f, 1.35f);
        player.displayClientMessage(Component.literal(
                "Rerolled Column [" + colTitle + "] on " + stack.getHoverName().getString()
                        + " (" + rolledCount + " option" + (rolledCount == 1 ? "" : "s")
                        + " rolled; other 5 columns untouched)!")
                .withStyle(ChatFormatting.AQUA), true);
    }

    public static void tryRefactorWeapon(ServerPlayer player, int slotIndex) {
        tryRerollWeaponColumn(player, slotIndex, 0);
    }

    private static void grantStack(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
        player.getInventory().setChanged();
        player.containerMenu.broadcastChanges();
    }
}
