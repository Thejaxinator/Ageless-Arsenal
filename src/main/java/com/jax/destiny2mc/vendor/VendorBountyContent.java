package com.jax.destiny2mc.vendor;

import com.jax.destiny2mc.ModRegistries;
import com.jax.destiny2mc.ageless.materials.BenchAccess;
import com.jax.destiny2mc.client.ClientScreenHelper;
import com.jax.destiny2mc.progression.PlayerWallet;
import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

/**
 * Registers destiny2mc:vanguard_bounty_board terminal block & BlockItem.
 */
@EventBusSubscriber(modid = "destiny2mc", bus = EventBusSubscriber.Bus.MOD)
public final class VendorBountyContent {
    public static final ResourceLocation VANGUARD_BOUNTY_BOARD =
            ResourceLocation.fromNamespaceAndPath("destiny2mc", "vanguard_bounty_board");
    private static Block bountyBoardBlock;

    private VendorBountyContent() {}

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.BLOCK, helper -> {
            bountyBoardBlock = new VanguardBountyBoardBlock(BlockBehaviour.Properties.of()
                    .strength(3.5f, 10.0f)
                    .sound(SoundType.METAL)
                    .lightLevel(s -> 10));
            helper.register(VANGUARD_BOUNTY_BOARD, bountyBoardBlock);
        });
        event.register(Registries.ITEM, helper -> helper.register(VANGUARD_BOUNTY_BOARD,
                new BlockItem(bountyBoardBlock, new Item.Properties().rarity(Rarity.RARE)) {
                    @Override
                    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
                        lines.add(Component.literal("Vanguard Bounty & Quartermaster Terminal: claim Bounties, earn Paracausal XP, and requisition Foundry supplies.")
                                .withStyle(ChatFormatting.AQUA));
                    }
                }));
    }

    @SubscribeEvent
    public static void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(ModRegistries.ARSENAL_TAB.getKey())) {
            event.accept(BuiltInRegistries.ITEM.get(VANGUARD_BOUNTY_BOARD));
        }
    }

    public static final class VanguardBountyBoardBlock extends HorizontalDirectionalBlock {
        public static final MapCodec<VanguardBountyBoardBlock> CODEC = simpleCodec(VanguardBountyBoardBlock::new);

        public VanguardBountyBoardBlock(Properties properties) {
            super(properties);
            this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
        }

        @Override
        protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
            return CODEC;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return this.defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                   Player player, BlockHitResult hit) {
            if (player.isSpectator()) return InteractionResult.FAIL;
            if (!level.isClientSide() && player instanceof ServerPlayer sp) {
                BenchAccess.markOpened(sp, pos);
                PlayerWallet.sync(sp);
                VendorBountyState.sync(sp);
            } else if (level.isClientSide()) {
                ClientScreenHelper.openVendorTerminal();
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
    }
}
