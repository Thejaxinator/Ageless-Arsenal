package com.jax.destiny2mc.ageless.materials;

import com.jax.destiny2mc.block.GunsmithBlock;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/**
 * Tracks live server reach to Armory Foundry workbenches and Vanguard Bounty Boards separately,
 * preventing cross-station packet access between Foundry and Bounty Board blocks.
 */
@EventBusSubscriber(modid = "destiny2mc")
public final class BenchAccess {
    private static final Map<UUID, GlobalPos> OPENED = new HashMap<>();
    private static final ResourceLocation VENDOR_ID = ResourceLocation.fromNamespaceAndPath("destiny2mc", "vanguard_bounty_board");

    public static boolean isFoundryBlock(Block block) {
        return block instanceof GunsmithBlock;
    }

    public static boolean isBountyBoardBlock(Block block) {
        ResourceLocation key = BuiltInRegistries.BLOCK.getKey(block);
        return VENDOR_ID.equals(key);
    }

    public static boolean isFoundryOrTerminalBlock(Block block) {
        return isFoundryBlock(block) || isBountyBoardBlock(block);
    }

    public static void markOpened(ServerPlayer p, BlockPos pos) {
        if (p != null && pos != null) {
            OPENED.put(p.getUUID(), GlobalPos.of(p.level().dimension(), pos.immutable()));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void opened(PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntity() instanceof ServerPlayer p
                && isFoundryOrTerminalBlock(event.getLevel().getBlockState(event.getPos()).getBlock())) {
            markOpened(p, event.getPos());
        }
    }

    /** Permits Armory Foundry, Perk Reroll, Tenno Foundry, and Weapon Mod Bench operations only at a GunsmithBlock. */
    public static boolean permitsFoundry(ServerPlayer p) {
        GlobalPos bench = OPENED.get(p.getUUID());
        return bench != null && p.isAlive() && !p.isSpectator()
                && p.level().dimension().equals(bench.dimension())
                && p.canInteractWithBlock(bench.pos(), 1.5)
                && isFoundryBlock(p.level().getBlockState(bench.pos()).getBlock());
    }

    /** Permits Vanguard Bounty Board and Quartermaster Requisition operations only at a Vanguard Bounty Board block. */
    public static boolean permitsBountyBoard(ServerPlayer p) {
        GlobalPos bench = OPENED.get(p.getUUID());
        return bench != null && p.isAlive() && !p.isSpectator()
                && p.level().dimension().equals(bench.dimension())
                && p.canInteractWithBlock(bench.pos(), 1.5)
                && isBountyBoardBlock(p.level().getBlockState(bench.pos()).getBlock());
    }

    /** Legacy Foundry alias kept strictly scoped to Armory Foundry workbenches. */
    public static boolean permits(ServerPlayer p) {
        return permitsFoundry(p);
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        OPENED.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void stopped(ServerStoppedEvent event) {
        OPENED.clear();
    }
}
