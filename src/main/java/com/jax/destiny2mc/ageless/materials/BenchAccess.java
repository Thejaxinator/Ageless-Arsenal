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
 * Tracks live reach to Armory Foundry, Cryptarch Decoder, and Vanguard Bounty Board workstations.
 */
@EventBusSubscriber(modid = "destiny2mc")
public final class BenchAccess {
    private static final Map<UUID, GlobalPos> OPENED = new HashMap<>();
    private static final ResourceLocation DECODER_ID = ResourceLocation.fromNamespaceAndPath("destiny2mc", "cryptarch_decoder");
    private static final ResourceLocation VENDOR_ID = ResourceLocation.fromNamespaceAndPath("destiny2mc", "vanguard_bounty_board");

    public static boolean isFoundryOrTerminalBlock(Block block) {
        if (block instanceof GunsmithBlock) return true;
        ResourceLocation key = BuiltInRegistries.BLOCK.getKey(block);
        return DECODER_ID.equals(key) || VENDOR_ID.equals(key);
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

    public static boolean permits(ServerPlayer p) {
        GlobalPos bench = OPENED.get(p.getUUID());
        return bench != null && p.isAlive() && !p.isSpectator()
                && p.level().dimension().equals(bench.dimension())
                && p.canInteractWithBlock(bench.pos(), 1.5)
                && isFoundryOrTerminalBlock(p.level().getBlockState(bench.pos()).getBlock());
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
