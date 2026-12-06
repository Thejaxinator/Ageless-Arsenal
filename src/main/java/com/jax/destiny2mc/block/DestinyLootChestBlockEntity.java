package com.jax.destiny2mc.block;

import com.jax.destiny2mc.ModRegistries;
import com.jax.destiny2mc.ageless.materials.FactionComponents;
import com.jax.destiny2mc.binder.BinderContent;
import com.jax.destiny2mc.progression.ExoticRitualAndLoadoutEngine;
import com.jax.destiny2mc.progression.ProgressionItems;
import com.jax.destiny2mc.weapon.ServerBallisticsEngine;
import com.jax.destiny2mc.world.FactionBiomes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Animated Destiny Reward Cache BlockEntity.
 * Normalized in 8.0 so chests award Primary/Special Ammo, Canonical Faction Salvage,
 * Foundry Calibration Data, Motes of Light, and Encrypted Floor/Volatile Engrams
 * (never bypassing Foundry progression with raw Legendary/Exotic guns).
 */
public class DestinyLootChestBlockEntity extends BlockEntity {
    public boolean opened = false;
    public long openStartTick = -1L;

    public DestinyLootChestBlockEntity(BlockPos pos, BlockState state) {
        super((BlockEntityType) ModRegistries.LOOT_CHEST_BE.get(), pos, state);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, Provider registries) {
        super.loadAdditional(tag, registries);
        this.opened = tag.getBoolean("d2_opened");
    }

    @Override
    protected void saveAdditional(CompoundTag tag, Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putBoolean("d2_opened", this.opened);
    }

    @Override
    public CompoundTag getUpdateTag(Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        tag.putBoolean("d2_opened", this.opened);
        return tag;
    }

    @Override
    public Packet getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public boolean triggerEvent(int id, int type) {
        if (id == 1) {
            this.opened = true;
            Level lvl = this.getLevel();
            if (lvl != null) {
                this.openStartTick = lvl.getGameTime();
            }
            return true;
        }
        return super.triggerEvent(id, type);
    }

    public float getOpenProgress(float partialTick) {
        if (!this.opened) return 0.0F;
        long start = this.openStartTick;
        if (start >= 0L) {
            Level lvl = this.getLevel();
            if (lvl != null) {
                float p = ((float) (lvl.getGameTime() - start) + partialTick) / 18.0F;
                if (p <= 0.0F) return 0.0F;
                if (p < 1.0F) {
                    float inv = 1.0F - p;
                    return 1.0F - inv * inv * inv;
                }
            }
        }
        return 1.0F;
    }

    private static void launchFountainStack(ServerLevel level, double x, double y, double z, ItemStack stack, double angle) {
        if (!stack.isEmpty()) {
            ItemEntity entity = new ItemEntity(level, x, y, z, stack);
            entity.setDeltaMovement(Math.cos(angle) * 0.11, 0.32, Math.sin(angle) * 0.11);
            level.addFreshEntity(entity);
        }
    }

    public void claimRewardsAndFountain(ServerLevel level, BlockPos pos, int chestTier, boolean bonusRoll) {
        this.opened = true;
        this.setChanged();
        level.blockEvent(pos, this.getBlockState().getBlock(), 1, 1);
        double cx = pos.getX() + 0.5;
        double cy = pos.getY() + 0.85;
        double cz = pos.getZ() + 0.5;
        ServerBallisticsEngine.playSound(level, cx, cy, cz, "block.ender_chest.open", 0.95F, 1.18F);
        ServerBallisticsEngine.playSound(level, cx, cy, cz, "block.beacon.power_select", 0.85F, 1.42F);
        level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, cx, cy, cz, 36, 0.35, 0.45, 0.35, 0.16);
        level.sendParticles(ParticleTypes.END_ROD, cx, cy, cz, 24, 0.3, 0.4, 0.3, 0.1);

        launchFountainStack(level, cx, cy, cz, new ItemStack(ProgressionItems.item(ProgressionItems.PRIMARY_AMMO), 6), 0.0);
        launchFountainStack(level, cx, cy, cz, new ItemStack((ItemLike) ModRegistries.SPECIAL_AMMO.get(), 6), 1.25);

        var biome = level.getBiome(pos);
        String biomeFaction = biome.is(FactionBiomes.VEX_EXPANSE) ? "vex"
                : biome.is(FactionBiomes.HIVE_CRAGS) ? "hive"
                : biome.is(FactionBiomes.CABAL_BARRENS) ? "cabal"
                : "fallen";

        var rng = level.getRandom();
        Item mote = BuiltInRegistries.ITEM.get(BinderContent.MOTE);

        if (chestTier == 0) {
            // Cosmodrome Cache: Regional Salvage + Uncommon/Rare Engram + Motes
            Item salvage = FactionComponents.itemForFaction(biomeFaction);
            launchFountainStack(level, cx, cy, cz, new ItemStack(salvage, 4 + rng.nextInt(3)), 2.5);
            launchFountainStack(level, cx, cy, cz, new ItemStack(mote, 2 + rng.nextInt(2)), 3.75);
            Item engram = rng.nextFloat() < 0.45f
                    ? ProgressionItems.item(ProgressionItems.RARE_ENGRAM)
                    : ProgressionItems.item(ProgressionItems.UNCOMMON_ENGRAM);
            launchFountainStack(level, cx, cy, cz, new ItemStack(engram, 1), 5.0);
        } else if (chestTier == 1) {
            // Eliksni Plunder Cache: Fallen Salvage + Rare Engram (+25% Legendary Engram) + SIVA Particulate chance
            Item salvage = FactionComponents.itemForFaction("fallen");
            launchFountainStack(level, cx, cy, cz, new ItemStack(salvage, 5 + rng.nextInt(4)), 2.5);
            Item engram = rng.nextFloat() < 0.25f
                    ? ProgressionItems.item(ProgressionItems.LEGENDARY_ENGRAM)
                    : ProgressionItems.item(ProgressionItems.RARE_ENGRAM);
            launchFountainStack(level, cx, cy, cz, new ItemStack(engram, 1), 3.75);
            if (rng.nextFloat() < 0.35f) {
                launchFountainStack(level, cx, cy, cz,
                        new ItemStack(ProgressionItems.item(ProgressionItems.SIVA_PARTICULATE), 2 + rng.nextInt(3)), 5.0);
            } else {
                launchFountainStack(level, cx, cy, cz, new ItemStack(mote, 3), 5.0);
            }
        } else if (chestTier == 2) {
            // Awoken / Dreaming Cache: Hive/Taken Salvage + Guaranteed Rare/Legendary Engram + Calibration Data
            Item salvage = FactionComponents.itemForFaction(biome.is(FactionBiomes.HIVE_CRAGS) ? "hive" : "taken");
            launchFountainStack(level, cx, cy, cz, new ItemStack(salvage, 6 + rng.nextInt(3)), 2.5);
            Item engram = rng.nextFloat() < 0.65f
                    ? ProgressionItems.item(ProgressionItems.LEGENDARY_ENGRAM)
                    : ProgressionItems.item(ProgressionItems.RARE_ENGRAM);
            launchFountainStack(level, cx, cy, cz, new ItemStack(engram, 1), 3.75);
            launchFountainStack(level, cx, cy, cz,
                    new ItemStack(ProgressionItems.item(ProgressionItems.FOUNDRY_CALIBRATION_DATA), 1), 5.0);
        } else {
            // Leviathan / Imperial Cache: Cabal Salvage + Guaranteed Legendary Engram + Calibration Data + 25% Volatile Exotic Engram
            Item salvage = FactionComponents.itemForFaction("cabal");
            launchFountainStack(level, cx, cy, cz, new ItemStack(salvage, 6 + rng.nextInt(4)), 2.5);
            launchFountainStack(level, cx, cy, cz,
                    new ItemStack(ProgressionItems.item(ProgressionItems.LEGENDARY_ENGRAM), 1), 3.75);
            launchFountainStack(level, cx, cy, cz,
                    new ItemStack(ProgressionItems.item(ProgressionItems.FOUNDRY_CALIBRATION_DATA), 1 + rng.nextInt(2)), 5.0);
            if (rng.nextFloat() < 0.25f) {
                launchFountainStack(level, cx, cy, cz, ExoticRitualAndLoadoutEngine.createVolatileExoticEngram(), 5.8);
            }
        }

        if (bonusRoll) {
            Item bonusEngram = chestTier >= 2
                    ? ProgressionItems.item(ProgressionItems.LEGENDARY_ENGRAM)
                    : ProgressionItems.item(ProgressionItems.RARE_ENGRAM);
            launchFountainStack(level, cx, cy, cz, new ItemStack(bonusEngram, 1), 0.6);
        }
    }
}
