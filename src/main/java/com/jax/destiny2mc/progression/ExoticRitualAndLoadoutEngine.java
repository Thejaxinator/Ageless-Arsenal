package com.jax.destiny2mc.progression;

import com.jax.destiny2mc.ModRegistries;
import com.jax.destiny2mc.armor.ArmorPiece;
import com.jax.destiny2mc.binder.FactionEnemies;
import com.jax.destiny2mc.item.ExoticEngramItem;
import com.jax.destiny2mc.weapon.ServerBallisticsEngine;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Enforces:
 * 1. Strict 1 Exotic Weapon (active hotbar + offhand) and 1 Exotic Armor (4 armor slots) Equip Cap.
 * 2. Volatile Exotic Engram 3 Survival Stabilization Rituals (Thermal Core 90s, Kinetic Lightning Rod, Deep Resonance 60s).
 * 3. 100% Knockout Duplicate-Protected Cryptarch Decoding + Floor Engram Decoding.
 */
@EventBusSubscriber(modid = "destiny2mc")
public final class ExoticRitualAndLoadoutEngine {
    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };
    public static final int THERMAL_RITUAL_TICKS = 90 * 20; // 90 seconds = 1800 ticks
    public static final int DEEP_RESONANCE_TICKS = 60 * 20; // 60 seconds = 1200 ticks

    private ExoticRitualAndLoadoutEngine() {}

    // =========================================================================
    // 1. STRICT EXOTIC EQUIP CAP (1 Exotic Weapon + 1 Exotic Armor)
    // =========================================================================

    @SubscribeEvent
    public static void onEquipmentChange(LivingEquipmentChangeEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.level().isClientSide()) return;
        EquipmentSlot slot = event.getSlot();
        ItemStack newlyEquipped = event.getTo();
        if (newlyEquipped.isEmpty()) return;

        // Armor Slot Check: at most ONE Exotic Armor piece across HEAD, CHEST, LEGS, FEET
        if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR && WeaponTierClassifier.isTrueExoticArmor(newlyEquipped)) {
            for (EquipmentSlot other : ARMOR_SLOTS) {
                if (other == slot) continue;
                ItemStack existing = player.getItemBySlot(other);
                if (WeaponTierClassifier.isTrueExoticArmor(existing)) {
                    ItemStack rejected = newlyEquipped.copy();
                    player.setItemSlot(slot, ItemStack.EMPTY);
                    if (!player.getInventory().add(rejected)) {
                        player.drop(rejected, false);
                    }
                    ServerBallisticsEngine.playSound(player.level(), player.getX(), player.getY(), player.getZ(),
                            "block.note_block.bass", 0.85f, 0.75f);
                    player.displayClientMessage(Component.literal(
                            "Exotic Cap: Only 1 Exotic Armor piece may be equipped at a time!")
                            .withStyle(ChatFormatting.RED), true);
                    return;
                }
            }

            // Lucky Pants R20 [Illegally Modded Holster] trigger when swapping to full Hand Cannon
        }

        // Mainhand Swap Check for Lucky Pants R20
        if (slot == EquipmentSlot.MAINHAND && "hc".equals(WeaponTierClassifier.archetypeKey(newlyEquipped))
                && com.jax.destiny2mc.armor.ArmorEffects.isWearingAwakenedExotic(player, ArmorPiece.LUCKY_PANTS)) {
            player.getPersistentData().putLong("aa_lucky_pants_until", player.level().getGameTime() + 100L);
            player.getPersistentData().putInt("aa_lucky_pants_stacks", 0);
        }
    }

    @SubscribeEvent
    public static void onPlayerTickLoadoutAndRituals(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.isAlive() || player.isSpectator()) return;

        // Check weapon loadout slots (hotbar 0..8 + offhand 40) every 5 ticks
        if (player.tickCount % 5 == 0) {
            enforceSingleExoticWeaponLoadout(player);
            enforceSingleExoticArmorLoadout(player);
        }

        // Tick Volatile Exotic Engram Survival Rituals once per second (20 ticks)
        if (player.tickCount % 20 == 0) {
            tickEngramStabilizationRituals(player);
        }
    }

    private static void enforceSingleExoticArmorLoadout(ServerPlayer player) {
        boolean foundFirst = false;
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack st = player.getItemBySlot(slot);
            if (!WeaponTierClassifier.isTrueExoticArmor(st)) continue;
            if (!foundFirst) {
                foundFirst = true;
            } else {
                ItemStack extra = st.copy();
                player.setItemSlot(slot, ItemStack.EMPTY);
                if (!player.getInventory().add(extra)) {
                    player.drop(extra, false);
                }
                player.displayClientMessage(Component.literal(
                        "Exotic Cap: Unequipped second Exotic Armor piece.").withStyle(ChatFormatting.RED), true);
            }
        }
    }

    private static void enforceSingleExoticWeaponLoadout(ServerPlayer player) {
        int selected = player.getInventory().selected;
        int primaryExoticSlot = -1;

        // Prioritize the currently held hotbar slot if it holds an Exotic Weapon
        if (selected >= 0 && selected < 9 && WeaponTierClassifier.isTrueExoticWeapon(player.getInventory().getItem(selected))) {
            primaryExoticSlot = selected;
        }

        int[] loadoutSlots = {0, 1, 2, 3, 4, 5, 6, 7, 8, 40};
        for (int slot : loadoutSlots) {
            ItemStack st = player.getInventory().getItem(slot);
            if (!WeaponTierClassifier.isTrueExoticWeapon(st)) continue;
            if (primaryExoticSlot == -1) {
                primaryExoticSlot = slot;
            } else if (slot != primaryExoticSlot) {
                ItemStack extra = st.copy();
                player.getInventory().setItem(slot, ItemStack.EMPTY);
                boolean stowedInBackpack = false;
                for (int bp = 9; bp < 36; bp++) {
                    if (player.getInventory().getItem(bp).isEmpty()) {
                        player.getInventory().setItem(bp, extra);
                        stowedInBackpack = true;
                        break;
                    }
                }
                if (!stowedInBackpack) {
                    player.drop(extra, false);
                }
                player.getInventory().setChanged();
                player.containerMenu.broadcastChanges();
                ServerBallisticsEngine.playSound(player.level(), player.getX(), player.getY(), player.getZ(),
                        "block.note_block.bass", 0.8f, 0.8f);
                player.displayClientMessage(Component.literal(
                        "Exotic Cap: Only 1 Exotic Weapon allowed in active hotbar/offhand loadout (moved to backpack).")
                        .withStyle(ChatFormatting.GOLD), true);
            }
        }
    }

    // =========================================================================
    // 2. VOLATILE EXOTIC ENGRAM SURVIVAL STABILIZATION RITUALS
    // =========================================================================

    public static boolean isEngramStabilized(ItemStack stack) {
        if (stack == null || !(stack.getItem() instanceof ExoticEngramItem)) return false;
        var data = stack.get(ProgressionComponents.ENGRAM_RITUAL.get());
        return data != null && data.stabilized();
    }

    public static ItemStack createVolatileExoticEngram() {
        ItemStack stack = new ItemStack((Item) ModRegistries.EXOTIC_ENGRAM.get(), 1);
        stack.set(ProgressionComponents.ENGRAM_RITUAL.get(), ProgressionComponents.EngramRitualData.VOLATILE);
        return stack;
    }

    private static void tickEngramStabilizationRituals(ServerPlayer player) {
        int volatileSlot = -1;
        ItemStack volatileStack = ItemStack.EMPTY;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack st = player.getInventory().getItem(i);
            if (st.getItem() instanceof ExoticEngramItem && !isEngramStabilized(st)) {
                volatileSlot = i;
                volatileStack = st;
                break;
            }
        }
        if (volatileSlot == -1) return;

        ServerLevel level = player.serverLevel();
        BlockPos ppos = player.blockPosition();
        var cur = volatileStack.getOrDefault(ProgressionComponents.ENGRAM_RITUAL.get(),
                ProgressionComponents.EngramRitualData.VOLATILE);

        // Ritual 3: Deep Resonance (Y < 0, within 16 blocks of Sculk Shrieker for 60s without Warden)
        if (ppos.getY() < 0) {
            boolean wardenNearby = !level.getEntitiesOfClass(Warden.class, player.getBoundingBox().inflate(32.0),
                    LivingEntity::isAlive).isEmpty();
            if (wardenNearby && "deep_resonance".equals(cur.activeRitual()) && cur.progressTicks() > 0) {
                updateEngramSlot(player, volatileSlot, volatileStack,
                        new ProgressionComponents.EngramRitualData(false, "deep_resonance", 0));
                player.displayClientMessage(Component.literal(
                        "WARDEN DETECTED — Deep Resonance Ritual destabilized & reset to 0%!")
                        .withStyle(ChatFormatting.DARK_RED), true);
                return;
            }
            if (!wardenNearby && hasBlockNearby(level, ppos, 16, Blocks.SCULK_SHRIEKER)) {
                int nextTicks = ("deep_resonance".equals(cur.activeRitual()) ? cur.progressTicks() : 0) + 20;
                if (nextTicks >= DEEP_RESONANCE_TICKS) {
                    completeStabilization(player, volatileSlot, volatileStack, "Deep Resonance");
                } else {
                    updateEngramSlot(player, volatileSlot, volatileStack,
                            new ProgressionComponents.EngramRitualData(false, "deep_resonance", nextTicks));
                    int pct = Math.round(100f * nextTicks / DEEP_RESONANCE_TICKS);
                    player.displayClientMessage(Component.literal(
                            "Deep Resonance Ritual: " + pct + "% (Do not awaken a Warden!)")
                            .withStyle(ChatFormatting.DARK_AQUA), true);
                }
                return;
            }
        }

        // Ritual 1: Thermal Core (within 8 blocks of Blaze Spawner or active Magma Chamber for 90s)
        if (isThermalChamber(level, ppos)) {
            int nextTicks = ("thermal_core".equals(cur.activeRitual()) ? cur.progressTicks() : 0) + 20;
            if (nextTicks >= THERMAL_RITUAL_TICKS) {
                completeStabilization(player, volatileSlot, volatileStack, "Thermal Core");
            } else {
                updateEngramSlot(player, volatileSlot, volatileStack,
                        new ProgressionComponents.EngramRitualData(false, "thermal_core", nextTicks));
                int pct = Math.round(100f * nextTicks / THERMAL_RITUAL_TICKS);
                player.displayClientMessage(Component.literal(
                        "Thermal Core Ritual: " + pct + "% (" + ((THERMAL_RITUAL_TICKS - nextTicks) / 20) + "s remaining)")
                        .withStyle(ChatFormatting.GOLD), true);
            }
        }
    }

    /** Ritual 2: Kinetic Lightning Charge — Right-click Volatile Exotic Engram on Copper Lightning Rod in thunderstorm! */
    @SubscribeEvent
    public static void onAnchorEngramToLightningRod(PlayerInteractEvent.RightClickBlock event) {
        ItemStack stack = event.getItemStack();
        if (!(stack.getItem() instanceof ExoticEngramItem) || isEngramStabilized(stack)) return;
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        if (!level.getBlockState(pos).is(Blocks.LIGHTNING_ROD)) return;

        if (!level.isClientSide() && event.getEntity() instanceof ServerPlayer sp && level instanceof ServerLevel sl) {
            if (!sl.isThundering() || !sl.canSeeSky(pos.above())) {
                sp.displayClientMessage(Component.literal(
                        "Kinetic Lightning Ritual requires an elevated sky-exposed Copper Lightning Rod during an active thunderstorm!")
                        .withStyle(ChatFormatting.YELLOW), true);
            } else {
                sp.getPersistentData().putLong("aa_lightning_rod_pos", pos.asLong());
                sp.getPersistentData().putLong("aa_lightning_rod_until", sl.getGameTime() + 1200L);
                // Channel atmospheric strike onto the anchored rod
                LightningBolt bolt = net.minecraft.world.entity.EntityType.LIGHTNING_BOLT.create(sl);
                if (bolt != null) {
                    bolt.moveTo(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5);
                    sl.addFreshEntity(bolt);
                }
            }
        }
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide()));
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onLightningStrike(EntityJoinLevelEvent event) {
        if (!(event.getEntity() instanceof LightningBolt bolt) || !(event.getLevel() instanceof ServerLevel sl)) return;
        for (ServerPlayer sp : sl.getEntitiesOfClass(ServerPlayer.class, new AABB(bolt.blockPosition()).inflate(16.0))) {
            long anchoredUntil = sp.getPersistentData().getLong("aa_lightning_rod_until");
            boolean nearRod = anchoredUntil >= sl.getGameTime()
                    && BlockPos.of(sp.getPersistentData().getLong("aa_lightning_rod_pos")).distSqr(bolt.blockPosition()) <= 25.0;
            boolean holdingNearRod = hasBlockNearby(sl, bolt.blockPosition(), 3, Blocks.LIGHTNING_ROD);
            if (!nearRod && !holdingNearRod) continue;

            for (int i = 0; i < sp.getInventory().getContainerSize(); i++) {
                ItemStack st = sp.getInventory().getItem(i);
                if (st.getItem() instanceof ExoticEngramItem && !isEngramStabilized(st)) {
                    completeStabilization(sp, i, st, "Kinetic Lightning Charge");
                    sp.getPersistentData().remove("aa_lightning_rod_until");
                    break;
                }
            }
        }
    }

    private static boolean isThermalChamber(ServerLevel level, BlockPos center) {
        int magmaOrLava = 0;
        for (BlockPos p : BlockPos.betweenClosed(center.offset(-8, -4, -8), center.offset(8, 4, 8))) {
            BlockState bs = level.getBlockState(p);
            if (bs.is(Blocks.SPAWNER) && level.dimension() == Level.NETHER) return true;
            if (bs.is(Blocks.MAGMA_BLOCK) || (bs.is(Blocks.LAVA) && level.dimension() == Level.NETHER)) {
                if (++magmaOrLava >= 6) return true;
            }
        }
        return false;
    }

    private static boolean hasBlockNearby(ServerLevel level, BlockPos center, int radius, net.minecraft.world.level.block.Block target) {
        int yRad = Math.min(6, radius);
        for (BlockPos p : BlockPos.betweenClosed(center.offset(-radius, -yRad, -radius), center.offset(radius, yRad, radius))) {
            if (level.getBlockState(p).is(target)) return true;
        }
        return false;
    }

    private static void updateEngramSlot(ServerPlayer player, int slot, ItemStack source,
                                         ProgressionComponents.EngramRitualData nextData) {
        ItemStack copy = source.copy();
        copy.set(ProgressionComponents.ENGRAM_RITUAL.get(), nextData);
        player.getInventory().setItem(slot, copy);
    }

    private static void completeStabilization(ServerPlayer player, int slot, ItemStack stack, String ritualName) {
        if (stack.getCount() > 1) {
            stack.shrink(1);
            ItemStack single = new ItemStack((Item) ModRegistries.EXOTIC_ENGRAM.get(), 1);
            single.set(ProgressionComponents.ENGRAM_RITUAL.get(), ProgressionComponents.EngramRitualData.STABILIZED);
            if (!player.getInventory().add(single)) player.drop(single, false);
        } else {
            updateEngramSlot(player, slot, stack, ProgressionComponents.EngramRitualData.STABILIZED);
        }
        player.getInventory().setChanged();
        player.containerMenu.broadcastChanges();
        ServerBallisticsEngine.playSound(player.level(), player.getX(), player.getY(), player.getZ(),
                "ui.toast.challenge_complete", 1.0f, 1.3f);
        player.displayClientMessage(Component.literal(
                ritualName + " Complete! Exotic Engram Stabilized — bring to Cryptarch Decoder or Energy Binder!")
                .withStyle(ChatFormatting.GOLD), true);
    }

    // =========================================================================
    // 3. 100% KNOCKOUT EXOTIC DECODING & FLOOR ENGRAM DECODING
    // =========================================================================

    public static boolean isAnyEngram(ItemStack stack) {
        return stack != null && !stack.isEmpty()
                && (stack.getItem() instanceof ExoticEngramItem
                || stack.getItem() instanceof ProgressionItems.FloorEngramItem);
    }

    public static boolean tryDecodeFirstInventoryEngram(ServerPlayer player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack st = player.getInventory().getItem(i);
            if (st.getItem() instanceof ProgressionItems.FloorEngramItem
                    || (st.getItem() instanceof ExoticEngramItem && isEngramStabilized(st))) {
                return tryDecodeAtStation(player, st);
            }
        }
        return false;
    }

    public static boolean tryDecodeAtStation(ServerPlayer player, ItemStack engramStack) {
        if (engramStack == null || engramStack.isEmpty()) return false;

        if (engramStack.getItem() instanceof ExoticEngramItem) {
            if (!isEngramStabilized(engramStack) && !player.isCreative()) {
                player.displayClientMessage(Component.literal(
                        "Volatile Exotic Engram! Stabilize via Thermal Core (90s Blaze/Magma), Kinetic Lightning Rod, or Deep Resonance (Y<0 Sculk) first!")
                        .withStyle(ChatFormatting.RED), true);
                return false;
            }
            if (!player.isCreative() && !PlayerWallet.spend(player, 500, 0, 0, 0)) {
                player.displayClientMessage(Component.literal("Decoding an Exotic Engram costs 500 Glimmer."), true);
                return false;
            }

            ItemStack reward = rollKnockoutExotic(player);
            if (!player.isCreative()) engramStack.shrink(1);
            if (!player.getInventory().add(reward)) player.drop(reward, false);
            player.getInventory().setChanged();
            player.containerMenu.broadcastChanges();
            ServerBallisticsEngine.playSound(player.level(), player.getX(), player.getY(), player.getZ(),
                    "ui.toast.challenge_complete", 1.0f, 1.25f);
            player.displayClientMessage(Component.literal(
                    "Cryptarch Decoded [100% Knockout]: " + reward.getHoverName().getString() + "!")
                    .withStyle(ChatFormatting.GOLD), true);
            return true;
        }

        if (engramStack.getItem() instanceof ProgressionItems.FloorEngramItem floor) {
            int fee = switch (floor.tier) {
                case UNCOMMON -> 100;
                case RARE -> 250;
                default -> 400;
            };
            if (!player.isCreative() && !PlayerWallet.spend(player, fee, 0, 0, 0)) {
                player.displayClientMessage(Component.literal("Decoding requires " + fee + " Glimmer."), true);
                return false;
            }
            ItemStack reward = rollTierReward(player, floor.tier);
            if (!player.isCreative()) engramStack.shrink(1);
            if (!player.getInventory().add(reward)) player.drop(reward, false);
            player.getInventory().setChanged();
            ServerBallisticsEngine.playSound(player.level(), player.getX(), player.getY(), player.getZ(),
                    "block.amethyst_block.chime", 1.0f, 1.35f);
            player.displayClientMessage(Component.literal(
                    "Decoded " + floor.tier.label + " Engram -> " + reward.getHoverName().getString())
                    .withStyle(floor.tier.color), true);
            return true;
        }
        return false;
    }

    /** Selects uniformly from ALL unowned Exotic Weapons (48) & Exotic Armors (12) first! */
    public static ItemStack rollKnockoutExotic(ServerPlayer player) {
        Set<String> owned = PlayerWallet.unlockedExotics(player);
        List<String> pool = new ArrayList<>();

        for (String wid : WeaponTierClassifier.EXOTIC_SPECS.keySet()) {
            Item item = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("destiny2mc", wid));
            if (item != Items.AIR) {
                pool.add(wid);
            }
        }
        for (ArmorPiece piece : ArmorPiece.values()) {
            if (piece.exotic) {
                pool.add(piece.id);
            }
        }

        List<String> unowned = pool.stream().filter(id -> !owned.contains(id)).toList();
        if (!unowned.isEmpty()) {
            String chosen = unowned.get(player.getRandom().nextInt(unowned.size()));
            PlayerWallet.markExoticUnlocked(player, chosen);
            Item item = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("destiny2mc", chosen));
            ItemStack st = new ItemStack(item, 1);
            com.jax.destiny2mc.weapon.WeaponPerkRegistry.initializeFreshDualRoll(st, player.getRandom());
            return st;
        }

        // All catalog Exotics owned -> fall back to high-stat pre-ranked Exotic Armor roll!
        List<ArmorPiece> exoticArmors = new ArrayList<>();
        for (ArmorPiece p : ArmorPiece.values()) if (p.exotic) exoticArmors.add(p);
        ArmorPiece pick = exoticArmors.get(player.getRandom().nextInt(exoticArmors.size()));
        ItemStack highStat = new ItemStack(BuiltInRegistries.ITEM.get(ArmorPiece.key(pick.id)), 1);
        highStat.set(ProgressionComponents.ARMOR_RANK.get(), 10);
        highStat.set(ProgressionComponents.ARMOR_XP.get(), GearProgressionEngine.armorXpForRank(10));
        return highStat;
    }

    private static ItemStack rollTierReward(ServerPlayer player, ArsenalRarity targetRarity) {
        List<Item> candidates = new ArrayList<>();
        for (Item item : BuiltInRegistries.ITEM) {
            ResourceLocation key = BuiltInRegistries.ITEM.getKey(item);
            if (!"destiny2mc".equals(key.getNamespace())) continue;
            ItemStack probe = new ItemStack(item);
            if (GearProgressionEngine.isProgressableWeapon(probe)
                    && WeaponTierClassifier.rarityOfWeapon(probe) == targetRarity) {
                candidates.add(item);
            } else if (GearProgressionEngine.isProgressableArmor(probe)
                    && WeaponTierClassifier.rarityOfArmor(probe) == targetRarity) {
                candidates.add(item);
            }
        }
        if (candidates.isEmpty()) {
            return new ItemStack(ModRegistries.createWeaponStackByIndex(1).getItem(), 1);
        }
        ItemStack st = new ItemStack(candidates.get(player.getRandom().nextInt(candidates.size())), 1);
        com.jax.destiny2mc.weapon.WeaponPerkRegistry.initializeFreshDualRoll(st, player.getRandom());
        return st;
    }

    /** Pinnacle Bosses drop Volatile Exotic Engrams (NEVER trash mobs!) + SIVA drops on Sepiks Prime. */
    @SubscribeEvent
    public static void onBossPinnacleDrops(LivingDropsEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel sl) || !event.isRecentlyHit()) return;
        if (!FactionEnemies.isBoss(victim)) return;

        String entityId = BuiltInRegistries.ENTITY_TYPE.getKey(victim.getType()).getPath();
        // Pinnacle Bosses have a 45% chance to drop a Volatile Exotic Engram + guaranteed Legendary Engram
        event.getDrops().add(new ItemEntity(sl, victim.getX(), victim.getY() + 0.3, victim.getZ(),
                new ItemStack(ProgressionItems.item(ProgressionItems.LEGENDARY_ENGRAM), 1)));
        if (victim.getRandom().nextFloat() < 0.45f) {
            event.getDrops().add(new ItemEntity(sl, victim.getX(), victim.getY() + 0.35, victim.getZ(),
                    createVolatileExoticEngram()));
        }

        // Sepiks Prime & Fallen Bosses drop SIVA Particulate & Dormant SIVA Cluster
        if ("sepiks_prime".equals(entityId) || "devil_walker".equals(entityId) || "archon_priest".equals(entityId)) {
            event.getDrops().add(new ItemEntity(sl, victim.getX(), victim.getY() + 0.3, victim.getZ(),
                    new ItemStack(ProgressionItems.item(ProgressionItems.SIVA_PARTICULATE), 4 + victim.getRandom().nextInt(5))));
            if ("sepiks_prime".equals(entityId) || victim.getRandom().nextFloat() < 0.5f) {
                event.getDrops().add(new ItemEntity(sl, victim.getX(), victim.getY() + 0.35, victim.getZ(),
                        new ItemStack(ProgressionItems.item(ProgressionItems.DORMANT_SIVA_CLUSTER), 1)));
            }
        }
    }
}
