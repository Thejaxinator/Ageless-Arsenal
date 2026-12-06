package com.jax.destiny2mc.progression;

import com.jax.destiny2mc.ModRegistries;
import com.jax.destiny2mc.binder.BinderState;
import com.jax.destiny2mc.client.ClientScreenHelper;
import com.mojang.serialization.MapCodec;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

/**
 * Registers Ageless Arsenal 8.0 economy, maintenance, munition, SIVA, engram,
 * melee weapons, Cryptarch Decoder, Vanguard Progression Codex (`destiny2mc:arsenal_codex`),
 * and Architect's Perk Forge (`destiny2mc:creative_perk_forge`).
 */
@EventBusSubscriber(modid = "destiny2mc", bus = EventBusSubscriber.Bus.MOD)
public final class ProgressionItems {
    public static final ResourceLocation ARSENAL_CODEX = id("arsenal_codex");
    public static final ResourceLocation FOUNDRY_CALIBRATION_DATA = id("foundry_calibration_data");
    public static final ResourceLocation TELEMETRY_CORE = id("telemetry_core");
    public static final ResourceLocation POLARIZATION_CORE = id("polarization_core");
    public static final ResourceLocation MAINTENANCE_KIT = id("maintenance_kit");
    public static final ResourceLocation VOID_TRACE = id("void_trace");
    public static final ResourceLocation ENERGY_ORB = id("energy_orb");
    public static final ResourceLocation PRIMARY_AMMO = id("primary_ammo");
    public static final ResourceLocation FACTION_BIO_GEL = id("faction_bio_gel");
    public static final ResourceLocation MUNITION_CORE = id("munition_core");
    public static final ResourceLocation UNCOMMON_ENGRAM = id("uncommon_engram");
    public static final ResourceLocation RARE_ENGRAM = id("rare_engram");
    public static final ResourceLocation LEGENDARY_ENGRAM = id("legendary_engram");
    public static final ResourceLocation SIVA_PARTICULATE = id("siva_particulate");
    public static final ResourceLocation DORMANT_SIVA_CLUSTER = id("dormant_siva_cluster");
    public static final ResourceLocation CRYPTARCH_DECODER = id("cryptarch_decoder");
    public static final ResourceLocation CREATIVE_PERK_FORGE = id("creative_perk_forge");

    private static Block cryptarchDecoderBlock;
    private static Block creativePerkForgeBlock;
    public static final Map<DestinyMeleeWeaponItem.Spec, DestinyMeleeWeaponItem> DESTINY_MELEES =
            new EnumMap<>(DestinyMeleeWeaponItem.Spec.class);

    private ProgressionItems() {}

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("destiny2mc", path);
    }

    public static Item item(ResourceLocation key) {
        return BuiltInRegistries.ITEM.get(key);
    }

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.BLOCK, helper -> {
            cryptarchDecoderBlock = new CryptarchDecoderBlock(BlockBehaviour.Properties.of()
                    .strength(3.8f, 12.0f)
                    .sound(SoundType.AMETHYST)
                    .noOcclusion()
                    .lightLevel(s -> 11));
            helper.register(CRYPTARCH_DECODER, cryptarchDecoderBlock);

            creativePerkForgeBlock = new CreativePerkForgeBlock(BlockBehaviour.Properties.of()
                    .strength(-1.0f, 3600000.0f)
                    .sound(SoundType.LODESTONE)
                    .lightLevel(s -> 13));
            helper.register(CREATIVE_PERK_FORGE, creativePerkForgeBlock);
        });

        event.register(Registries.ITEM, helper -> {
            helper.register(ARSENAL_CODEX, new ArsenalCodexItem());
            helper.register(FOUNDRY_CALIBRATION_DATA, new LabeledItem(Rarity.RARE, ChatFormatting.AQUA,
                    "Precision calibration matrix recovered from Mastered Rare armaments & Vanguard Bounties."));
            helper.register(POLARIZATION_CORE, new LabeledItem(Rarity.EPIC, ChatFormatting.LIGHT_PURPLE,
                    "Crystallized alignment core for Max-Node Weapon & Rank 20 Armor Polarization."));
            helper.register(TELEMETRY_CORE, new TelemetryCoreItem());
            helper.register(MAINTENANCE_KIT, new MaintenanceKitItem());
            helper.register(VOID_TRACE, new VoidTraceItem());
            helper.register(ENERGY_ORB, new EnergyOrbItem());
            helper.register(PRIMARY_AMMO, new PrimaryAmmoItem());
            helper.register(FACTION_BIO_GEL, new LabeledItem(Rarity.UNCOMMON, ChatFormatting.GREEN,
                    "Refined Hive & Scorn bio-luminescent gel used in Special Ammo synthesis."));
            helper.register(MUNITION_CORE, new LabeledItem(Rarity.RARE, ChatFormatting.GOLD,
                    "Pressurized Cabal & Corpus ordinance core used in Heavy Ammo synthesis."));
            helper.register(UNCOMMON_ENGRAM, new FloorEngramItem(ArsenalRarity.UNCOMMON, Rarity.UNCOMMON));
            helper.register(RARE_ENGRAM, new FloorEngramItem(ArsenalRarity.RARE, Rarity.RARE));
            helper.register(LEGENDARY_ENGRAM, new FloorEngramItem(ArsenalRarity.LEGENDARY, Rarity.EPIC));
            helper.register(SIVA_PARTICULATE, new LabeledItem(Rarity.RARE, ChatFormatting.RED,
                    "Self-assembling Plaguelands nanite dust (~CONSUME ENHANCE REPLICATE~)."));
            helper.register(DORMANT_SIVA_CLUSTER, new LabeledItem(Rarity.EPIC, ChatFormatting.RED,
                    "Compressed Golden Age replication node extracted from Splicer anomalies."));
            helper.register(CRYPTARCH_DECODER, new BlockItem(cryptarchDecoderBlock, new Item.Properties().rarity(Rarity.RARE)));
            helper.register(CREATIVE_PERK_FORGE, new CreativePerkForgeBlockItem(creativePerkForgeBlock));

            for (DestinyMeleeWeaponItem.Spec spec : DestinyMeleeWeaponItem.Spec.values()) {
                DestinyMeleeWeaponItem melee = new DestinyMeleeWeaponItem(spec);
                DESTINY_MELEES.put(spec, melee);
                helper.register(id(spec.id), melee);
            }
        });
    }

    @SubscribeEvent
    public static void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (!event.getTabKey().equals(ModRegistries.ARSENAL_TAB.getKey())) return;
        event.accept(item(ARSENAL_CODEX));
        event.accept(item(CREATIVE_PERK_FORGE));
        event.accept(item(PRIMARY_AMMO));
        event.accept(item(MAINTENANCE_KIT));
        event.accept(item(POLARIZATION_CORE));
        event.accept(item(TELEMETRY_CORE));
        event.accept(item(FOUNDRY_CALIBRATION_DATA));
        event.accept(item(VOID_TRACE));
        event.accept(item(ENERGY_ORB));
        event.accept(item(FACTION_BIO_GEL));
        event.accept(item(MUNITION_CORE));
        event.accept(item(UNCOMMON_ENGRAM));
        event.accept(item(RARE_ENGRAM));
        event.accept(item(LEGENDARY_ENGRAM));
        event.accept(item(SIVA_PARTICULATE));
        event.accept(item(DORMANT_SIVA_CLUSTER));
        event.accept(item(CRYPTARCH_DECODER));
        for (DestinyMeleeWeaponItem melee : DESTINY_MELEES.values()) {
            event.accept(melee);
        }
    }

    public static final class ArsenalCodexItem extends Item {
        public ArsenalCodexItem() {
            super(new Properties().stacksTo(1).rarity(Rarity.EPIC));
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            if (level.isClientSide()) {
                ClientScreenHelper.openWalkthroughCodex();
            }
            return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide());
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
            lines.add(Component.literal("Right-Click: Open Vanguard Progression Codex.")
                    .withStyle(ChatFormatting.AQUA));
            lines.add(Component.literal("Covers Engrams, Perk Node Leveling, Column Reroll, Subclasses, Bounties & Biomes.")
                    .withStyle(ChatFormatting.GRAY));
        }
    }

    public static final class CreativePerkForgeBlockItem extends BlockItem {
        public CreativePerkForgeBlockItem(Block block) {
            super(block, new Item.Properties().rarity(Rarity.EPIC));
        }

        @Override
        public InteractionResult place(BlockPlaceContext context) {
            Player player = context.getPlayer();
            if (player == null || !player.isCreative()) {
                if (player != null && !context.getLevel().isClientSide()) {
                    player.displayClientMessage(Component.literal(
                            "Architect's Perk Forge can only be placed in Creative Mode.")
                            .withStyle(ChatFormatting.RED), true);
                }
                return InteractionResult.FAIL;
            }
            return super.place(context);
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
            lines.add(Component.literal("Creative Mode Only").withStyle(ChatFormatting.LIGHT_PURPLE));
            lines.add(Component.literal("Socket any of the 83 weapon perks across all 6 columns (1-4 rows).")
                    .withStyle(ChatFormatting.GOLD));
            lines.add(Component.literal("Includes Arsenal Weapon Acquisition, Full Unlock & Node XP Reset.")
                    .withStyle(ChatFormatting.GRAY));
        }
    }

    public static final class CreativePerkForgeBlock extends Block {
        public static final MapCodec<CreativePerkForgeBlock> CODEC = simpleCodec(CreativePerkForgeBlock::new);

        public CreativePerkForgeBlock(Properties properties) {
            super(properties);
        }

        @Override
        protected MapCodec<? extends Block> codec() {
            return CODEC;
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                   Player player, BlockHitResult hit) {
            if (player == null || !player.isCreative()) {
                if (player != null && !level.isClientSide()) {
                    player.displayClientMessage(Component.literal(
                            "Architect's Perk Forge is restricted to Creative Mode.")
                            .withStyle(ChatFormatting.RED), true);
                }
                return InteractionResult.FAIL;
            }
            if (level.isClientSide()) {
                ClientScreenHelper.openCreativePerkForge();
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
    }

    private static final class LabeledItem extends Item {
        private final ChatFormatting color;
        private final String tooltip;

        LabeledItem(Rarity rarity, ChatFormatting color, String tooltip) {
            super(new Properties().rarity(rarity));
            this.color = color;
            this.tooltip = tooltip;
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
            lines.add(Component.literal(tooltip).withStyle(color));
        }
    }

    public static final class TelemetryCoreItem extends Item {
        public TelemetryCoreItem() {
            super(new Properties().stacksTo(16).rarity(Rarity.RARE));
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack coreStack = player.getItemInHand(hand);
            if (!level.isClientSide() && player instanceof ServerPlayer sp) {
                InteractionHand other = hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
                ItemStack targetWeapon = player.getItemInHand(other);
                if (!GearProgressionEngine.isProgressableWeapon(targetWeapon)) {
                    var data = coreStack.getOrDefault(ProgressionComponents.TELEMETRY_CORE_DATA.get(),
                            ProgressionComponents.TelemetryCoreData.EMPTY);
                    for (int i = 0; i < 9; i++) {
                        ItemStack cand = player.getInventory().getItem(i);
                        if (GearProgressionEngine.isProgressableWeapon(cand)
                                && WeaponTierClassifier.archetypeKey(cand).equals(data.archetypeKey())) {
                            targetWeapon = cand;
                            break;
                        }
                    }
                }
                if (GearProgressionEngine.applyTelemetryCore(sp, coreStack, targetWeapon)) {
                    return InteractionResultHolder.success(coreStack);
                }
            }
            return InteractionResultHolder.sidedSuccess(coreStack, level.isClientSide());
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
            var data = stack.getOrDefault(ProgressionComponents.TELEMETRY_CORE_DATA.get(),
                    ProgressionComponents.TelemetryCoreData.EMPTY);
            lines.add(Component.literal("Archetype Lock: " + data.archetypeKey().toUpperCase()).withStyle(ChatFormatting.AQUA));
            lines.add(Component.literal("Stored Combat XP: +" + data.storedXp() + " (" + data.sourceWeaponName() + ")").withStyle(ChatFormatting.GRAY));
            lines.add(Component.literal("Use with a matching-archetype weapon in off-hand or hotbar.").withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    public static final class MaintenanceKitItem extends Item {
        public MaintenanceKitItem() {
            super(new Properties().durability(4).rarity(Rarity.UNCOMMON));
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack kit = player.getItemInHand(hand);
            ItemStack target = findTargetWeapon(player, hand);
            if (target.isEmpty()) {
                if (!level.isClientSide()) {
                    player.displayClientMessage(Component.literal("Hold a firearm in your other hand or hotbar to service it."), true);
                }
                return InteractionResultHolder.fail(kit);
            }
            if (ProgressionComponents.getDurabilityState(target) >= 0.999f && !ProgressionComponents.isJammed(target)) {
                if (!level.isClientSide()) {
                    player.displayClientMessage(Component.literal("Weapon bore is already clean (100%)."), true);
                }
                return InteractionResultHolder.fail(kit);
            }
            player.startUsingItem(hand);
            return InteractionResultHolder.consume(kit);
        }

        @Override
        public UseAnim getUseAnimation(ItemStack stack) {
            return UseAnim.BRUSH;
        }

        @Override
        public int getUseDuration(ItemStack stack, LivingEntity entity) {
            return 60;
        }

        @Override
        public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity living) {
            if (!level.isClientSide() && living instanceof ServerPlayer sp) {
                InteractionHand usedHand = sp.getUsedItemHand();
                ItemStack target = findTargetWeapon(sp, usedHand);
                if (!target.isEmpty()) {
                    FoulingAndAcoustics.applyMaintenanceKit(sp, target);
                    if (!sp.isCreative()) {
                        stack.hurtAndBreak(1, sp, LivingEntity.getSlotForHand(usedHand));
                    }
                }
            }
            return stack;
        }

        private static ItemStack findTargetWeapon(Player player, InteractionHand kitHand) {
            InteractionHand other = kitHand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
            ItemStack opposite = player.getItemInHand(other);
            if (GearProgressionEngine.isProgressableWeapon(opposite)) return opposite;
            for (int i = 0; i < 9; i++) {
                ItemStack hotbar = player.getInventory().getItem(i);
                if (GearProgressionEngine.isProgressableWeapon(hotbar)
                        && (ProgressionComponents.isJammed(hotbar) || ProgressionComponents.getDurabilityState(hotbar) < 0.999f)) {
                    return hotbar;
                }
            }
            return ItemStack.EMPTY;
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
            lines.add(Component.literal("3.0s Field Channel: Restores +50% Cleanliness & clears jams.").withStyle(ChatFormatting.GREEN));
            lines.add(Component.literal("Remaining Uses: " + (stack.getMaxDamage() - stack.getDamageValue()) + "/4").withStyle(ChatFormatting.GRAY));
        }
    }

    public static final class VoidTraceItem extends Item {
        public VoidTraceItem() {
            super(new Properties().stacksTo(64).rarity(Rarity.RARE));
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (!level.isClientSide() && player instanceof ServerPlayer sp) {
                VoidBoundCombatEngine.consumeVoidTraceOrOrb(sp, true);
                if (!sp.isCreative()) stack.shrink(1);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
            lines.add(Component.literal("Siphons -4.0s off active Energy Binder cooldowns & empowers Void/Exotic traits.").withStyle(ChatFormatting.DARK_PURPLE));
        }
    }

    public static final class EnergyOrbItem extends Item {
        public EnergyOrbItem() {
            super(new Properties().stacksTo(64).rarity(Rarity.RARE));
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (!level.isClientSide() && player instanceof ServerPlayer sp) {
                VoidBoundCombatEngine.consumeVoidTraceOrOrb(sp, false);
                if (!sp.isCreative()) stack.shrink(1);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
            lines.add(Component.literal("Restores Super & Energy Binder charge; empowers Master-Polarized & Exotic traits.").withStyle(ChatFormatting.AQUA));
        }
    }

    public static final class PrimaryAmmoItem extends Item {
        public PrimaryAmmoItem() {
            super(new Properties().stacksTo(64).rarity(Rarity.COMMON));
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack brick = player.getItemInHand(hand);
            if (!level.isClientSide() && player instanceof ServerPlayer sp) {
                if (FoulingAndAcoustics.usePrimaryAmmoBrick(sp)) {
                    if (!sp.isCreative()) brick.shrink(1);
                    return InteractionResultHolder.success(brick);
                }
            }
            return InteractionResultHolder.sidedSuccess(brick, level.isClientSide());
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
            lines.add(Component.literal("Primary / Kinetic Munition Pack: instantly tops up Primary magazines.").withStyle(ChatFormatting.WHITE));
        }
    }

    public static final class FloorEngramItem extends Item {
        public final ArsenalRarity tier;

        public FloorEngramItem(ArsenalRarity tier, Rarity vanillaRarity) {
            super(new Properties().stacksTo(16).rarity(vanillaRarity));
            this.tier = tier;
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
            lines.add(Component.literal("Encrypted " + tier.label + " Engram: decode at Cryptarch Decoder or Energy Binder.")
                    .withStyle(tier.color));
        }
    }

    public static final class CryptarchDecoderBlock extends Block {
        public static final MapCodec<CryptarchDecoderBlock> CODEC = simpleCodec(CryptarchDecoderBlock::new);
        private static final VoxelShape SHAPE = Shapes.or(
                box(1, 0, 1, 15, 3, 15),
                box(2, 3, 2, 14, 11, 14),
                box(0, 11, 0, 16, 15, 16)
        );

        public CryptarchDecoderBlock(Properties properties) {
            super(properties);
        }

        @Override
        protected MapCodec<? extends Block> codec() {
            return CODEC;
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return SHAPE;
        }

        @Override
        protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                  Player player, InteractionHand hand, BlockHitResult hit) {
            if (ExoticRitualAndLoadoutEngine.isAnyEngram(stack)) {
                if (!level.isClientSide() && player instanceof ServerPlayer sp) {
                    ExoticRitualAndLoadoutEngine.tryDecodeAtStation(sp, stack);
                }
                return ItemInteractionResult.sidedSuccess(level.isClientSide());
            }
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                   Player player, BlockHitResult hit) {
            if (player.isSpectator()) return InteractionResult.FAIL;
            if (!level.isClientSide() && player instanceof ServerPlayer sp) {
                if (!ExoticRitualAndLoadoutEngine.tryDecodeFirstInventoryEngram(sp)) {
                    BinderState.openAtAnyStation(sp, pos);
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
    }
}
