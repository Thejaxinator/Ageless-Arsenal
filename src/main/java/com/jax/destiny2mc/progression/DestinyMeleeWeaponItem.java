package com.jax.destiny2mc.progression;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;

/**
 * Destiny 2 Heavy/Special Melee Armament (Polearm, Taken Sword, Chainsaw Sword, SIVA Greatsword).
 * Uses DurabilityState fouling instead of item destruction, supports Rank 0-30 progression,
 * and handles guard/revving (The Lament) and heavy slam attacks (Etheric Arc Spear / Young Wolf's Howl).
 */
public final class DestinyMeleeWeaponItem extends SwordItem {
    public enum Spec {
        ETHERIC_ARC_SPEAR("etheric_arc_spear", "Etheric Arc Spear", "Fallen Legendary Arc Polearm",
                ArsenalRarity.LEGENDARY, 2, false, 7.2, 1.9, 4.2, "fallen",
                "Jolting Thrust & Aerial Slam",
                "Extended Arc polearm reach; crouch or airborne strikes unleash a Jolting shockwave slam."),
        DREADFANG("dreadfang", "Dreadfang", "Taken Legendary Void Sword",
                ArsenalRarity.LEGENDARY, 3, true, 7.6, 1.6, 3.3, "taken",
                "Blight-Cleaver",
                "Deals +35% bonus Void cleave damage against Taken, Dread, and Darkness entities."),
        THE_LAMENT("the_lament", "The Lament", "Exotic Solar Heavy Chainsaw Sword",
                ArsenalRarity.EXOTIC, 1, true, 8.2, 1.65, 3.4, "corpus",
                "Banshee's Wail",
                "Hold Block to rev chainsaw teeth. Revved R20 strikes pierce barriers, stack up to 9x cleave damage, and heal on hit."),
        YOUNG_WOLFS_HOWL("young_wolfs_howl", "Young Wolf's Howl [SIVA-Spliced]", "Exotic Solar-SIVA Heavy Greatsword",
                ArsenalRarity.EXOTIC, 1, true, 8.1, 1.45, 3.6, "fallen",
                "Howling Flames",
                "Heavy crouch/air slam erupts a lingering Solar-SIVA thermite wake; R20 weakens boss armor by 25% for 8s.");

        public final String id;
        public final String displayName;
        public final String frameLabel;
        public final ArsenalRarity rarity;
        public final int element; // 1=Solar, 2=Arc, 3=Void
        public final boolean heavyAmmo;
        public final double baseDamage;
        public final double attackSpeed;
        public final double reach;
        public final String faction;
        public final String traitTitle;
        public final String traitDesc;

        Spec(String id, String displayName, String frameLabel, ArsenalRarity rarity,
             int element, boolean heavyAmmo, double baseDamage, double attackSpeed, double reach,
             String faction, String traitTitle, String traitDesc) {
            this.id = id;
            this.displayName = displayName;
            this.frameLabel = frameLabel;
            this.rarity = rarity;
            this.element = element;
            this.heavyAmmo = heavyAmmo;
            this.baseDamage = baseDamage;
            this.attackSpeed = attackSpeed;
            this.reach = reach;
            this.faction = faction;
            this.traitTitle = traitTitle;
            this.traitDesc = traitDesc;
        }
    }

    public final Spec meleeSpec;

    public DestinyMeleeWeaponItem(Spec spec) {
        super(Tiers.DIAMOND, new Properties()
                .stacksTo(1)
                .rarity(spec.rarity == ArsenalRarity.EXOTIC ? Rarity.EPIC : Rarity.RARE)
                .attributes(buildAttributes(spec)));
        this.meleeSpec = spec;
    }

    private static ItemAttributeModifiers buildAttributes(Spec spec) {
        var builder = ItemAttributeModifiers.builder();
        builder.add(Attributes.ATTACK_DAMAGE,
                new AttributeModifier(BASE_ATTACK_DAMAGE_ID, spec.baseDamage - 1.0, AttributeModifier.Operation.ADD_VALUE),
                EquipmentSlotGroup.MAINHAND);
        builder.add(Attributes.ATTACK_SPEED,
                new AttributeModifier(BASE_ATTACK_SPEED_ID, spec.attackSpeed - 4.0, AttributeModifier.Operation.ADD_VALUE),
                EquipmentSlotGroup.MAINHAND);
        builder.add(Attributes.ENTITY_INTERACTION_RANGE,
                new AttributeModifier(ResourceLocation.fromNamespaceAndPath("destiny2mc", "melee_reach_" + spec.id),
                        spec.reach - 3.0, AttributeModifier.Operation.ADD_VALUE),
                EquipmentSlotGroup.MAINHAND);
        return builder.build();
    }

    @Override
    public boolean isDamageable(ItemStack stack) {
        return false; // Weapons never break or vanish at 0 durability
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        player.startUsingItem(hand);
        if (!level.isClientSide() && meleeSpec == Spec.THE_LAMENT) {
            player.getPersistentData().putLong("aa_lament_rev_until", level.getGameTime() + 50L);
            com.jax.destiny2mc.weapon.ServerBallisticsEngine.playSound(
                    level, player.getX(), player.getY(), player.getZ(), "block.grindstone.use", 0.75f, 1.55f);
        }
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void onUseTick(Level level, LivingEntity living, ItemStack stack, int remainingUseDuration) {
        if (!level.isClientSide() && living instanceof Player player && meleeSpec == Spec.THE_LAMENT) {
            player.getPersistentData().putLong("aa_lament_rev_until", level.getGameTime() + 45L);
            if (remainingUseDuration % 8 == 0) {
                com.jax.destiny2mc.weapon.ServerBallisticsEngine.playSound(
                        level, player.getX(), player.getY(), player.getZ(), "block.grindstone.use", 0.55f, 1.75f);
            }
        }
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BLOCK;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 72000;
    }

    @Override
    public boolean canPerformAction(ItemStack stack, ItemAbility itemAbility) {
        return itemAbility == ItemAbilities.SHIELD_BLOCK || super.canPerformAction(stack, itemAbility);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        if (!level.isClientSide() && stack.getDamageValue() != 0) {
            stack.setDamageValue(0);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.literal(meleeSpec.frameLabel).withStyle(meleeSpec.rarity.color));
        lines.add(Component.literal(meleeSpec.traitTitle).withStyle(ChatFormatting.AQUA));
        lines.add(Component.literal(meleeSpec.traitDesc).withStyle(ChatFormatting.GRAY));
        GearProgressionEngine.appendWeaponProgressionTooltip(stack, lines);
    }
}
