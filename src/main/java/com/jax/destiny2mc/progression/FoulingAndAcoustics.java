package com.jax.destiny2mc.progression;

import com.jax.destiny2mc.armor.ArmorEffects;
import com.jax.destiny2mc.armor.ArmorPiece;
import com.jax.destiny2mc.binder.FactionEnemies;
import com.jax.destiny2mc.cleanroom.ammo.AmmoTier;
import com.jax.destiny2mc.cleanroom.ammo.AmmoTierResolver;
import com.jax.destiny2mc.cleanroom.ammo.HeavyAmmoItem;
import com.jax.destiny2mc.cleanroom.component.GunStateAccess;
import com.jax.destiny2mc.cleanroom.spec.CleanroomGunProfile;
import com.jax.destiny2mc.cleanroom.spec.CleanroomProfileResolver;
import com.jax.destiny2mc.item.SpecialAmmoItem;
import com.jax.destiny2mc.weapon.GunDataHelper;
import com.jax.destiny2mc.weapon.ServerBallisticsEngine;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Weapon Fouling (DurabilityState 0.0f..1.0f), Stovepipe Jamming + Double-Tap [R] Rack Clear,
 * Field Maintenance Kit restoration, Ammo Brick auto-reload hooks, and Acoustic Aggro Broadcast Bus.
 */
@EventBusSubscriber(modid = "destiny2mc")
public final class FoulingAndAcoustics {
    private FoulingAndAcoustics() {}

    public static float hipSpreadMultiplier(ItemStack stack) {
        float clean = ProgressionComponents.getDurabilityState(stack);
        if (clean >= 0.75f) return 1.0f;
        if (clean >= 0.25f) return 1.10f; // Minor fouling: +10% bloom expansion
        return 1.30f; // Severe fouling: +30% hip-fire spread
    }

    public static float reloadDurationMultiplier(ItemStack stack) {
        float clean = ProgressionComponents.getDurabilityState(stack);
        return clean < 0.25f ? 1.25f : 1.0f; // Severe fouling: +25% reload duration
    }

    public static boolean isAimAssistDisabled(ItemStack stack) {
        return ProgressionComponents.isJammed(stack) || ProgressionComponents.getDurabilityState(stack) <= 0.0f;
    }

    public static boolean checkAndDegradeOnShot(ServerPlayer shooter, ItemStack stack) {
        if (shooter == null || stack == null || stack.isEmpty()) return true;
        if (shooter.isCreative()) {
            broadcastAcoustics(shooter, stack);
            return true;
        }

        if (ProgressionComponents.isJammed(stack)) {
            emitJamFeedback(shooter);
            return false;
        }

        float clean = ProgressionComponents.getDurabilityState(stack);
        boolean cosmoclastJamImmunity = ArmorEffects.hasSetPieces(shooter, ArmorPiece.Suit.COSMOCLAST, 2) && clean > 0.10f;

        if (clean <= 0.0001f && !cosmoclastJamImmunity) {
            int seq = GunDataHelper.getInt(stack, "aa_foul_seq", 0) + 1;
            GunDataHelper.setInt(stack, "aa_foul_seq", seq);
            long tick = shooter.level().getGameTime();
            int hash = Math.floorMod(seq * 37 + (int) (tick * 13L), 100);
            if (hash < 15) {
                ProgressionComponents.mutateCopy(stack, ProgressionComponents.JAMMED_STATE.get(), true);
                emitJamFeedback(shooter);
                return false;
            }
        }

        ArsenalRarity rarity = WeaponTierClassifier.rarityOfWeapon(stack);
        String arch = WeaponTierClassifier.archetypeKey(stack);
        float baseWear = switch (arch) {
            case "auto", "smg", "trace", "mg" -> 0.0011f;
            case "pulse", "sidearm" -> 0.0016f;
            case "hc", "scout", "bow" -> 0.0022f;
            case "shotgun", "fusion", "sniper", "glaive" -> 0.0032f;
            case "rocket", "gl", "linear" -> 0.0045f;
            default -> 0.0018f;
        };
        if (rarity == ArsenalRarity.COMMON) {
            baseWear *= 0.55f;
        }

        if (ArmorEffects.hasSetPieces(shooter, ArmorPiece.Suit.MILITIA, 2)) {
            baseWear *= 0.75f;
        }
        if (shooter.level().isRainingAt(shooter.blockPosition())) {
            baseWear *= ArmorEffects.hasSetPieces(shooter, ArmorPiece.Suit.IRON_COMPANION, 2) ? 0.65f : 1.30f;
        }
        if (shooter.getPersistentData().getLong("aa_rull_munitions_until") > shooter.level().getGameTime()) {
            baseWear *= 0.40f;
        }
        if ("khvostov_7g_0x".equals(WeaponTierClassifier.itemId(stack))
                && shooter.getPersistentData().getLong("aa_khvostov_orb_until") > shooter.level().getGameTime()) {
            baseWear *= 0.50f;
        }

        float nextClean = Math.max(0.0f, clean - baseWear);
        ProgressionComponents.mutateCopy(stack, ProgressionComponents.DURABILITY_STATE.get(), nextClean);

        if (shooter.level() instanceof ServerLevel sl) {
            if (nextClean < 0.75f && shooter.getRandom().nextFloat() < 0.35f) {
                sl.sendParticles(ParticleTypes.SMOKE,
                        shooter.getX(), shooter.getEyeY() - 0.15, shooter.getZ(),
                        2, 0.08, 0.05, 0.08, 0.01);
            }
            if (nextClean > 0.0f && nextClean < 0.25f && shooter.tickCount % 6 == 0) {
                ServerBallisticsEngine.playSound(sl, shooter.getX(), shooter.getY(), shooter.getZ(),
                        "block.grindstone.use", 0.35f, 1.85f);
            }
        }

        broadcastAcoustics(shooter, stack);
        return true;
    }

    private static void emitJamFeedback(ServerPlayer shooter) {
        if (shooter.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                    shooter.getX(), shooter.getEyeY() - 0.15, shooter.getZ(),
                    8, 0.12, 0.08, 0.12, 0.05);
            sl.sendParticles(ParticleTypes.SMOKE,
                    shooter.getX(), shooter.getEyeY() - 0.15, shooter.getZ(),
                    5, 0.10, 0.08, 0.10, 0.02);
        }
        ServerBallisticsEngine.playSound(shooter.level(), shooter.getX(), shooter.getY(), shooter.getZ(),
                "block.dispenser.fail", 0.95f, 1.65f);
        shooter.displayClientMessage(Component.literal(
                "STOVEPIPE JAM! Double-tap [R] Reload to rack casing or use a Maintenance Kit!")
                .withStyle(ChatFormatting.RED), true);
    }

    @SubscribeEvent
    public static void onRightClickJammedWeapon(PlayerInteractEvent.RightClickItem event) {
        ItemStack stack = event.getItemStack();
        if (!GearProgressionEngine.isProgressableWeapon(stack) || !ProgressionComponents.isJammed(stack)) return;
        Player player = event.getEntity();
        if (!player.level().isClientSide() && player instanceof ServerPlayer sp) {
            emitJamFeedback(sp);
        }
        event.setCancellationResult(InteractionResult.FAIL);
        event.setCanceled(true);
    }

    public static boolean handleReloadRackTap(ServerPlayer player) {
        ItemStack held = player.getMainHandItem();
        if (!ProgressionComponents.isJammed(held)) return false;
        long now = player.level().getGameTime();
        long lastTap = player.getPersistentData().getLong("aa_jam_rack_tap");
        if (now - lastTap <= 16L) {
            player.getPersistentData().remove("aa_jam_rack_tap");
            ItemStack copy = held.copy();
            copy.set(ProgressionComponents.JAMMED_STATE.get(), false);
            copy.set(ProgressionComponents.DURABILITY_STATE.get(),
                    Math.max(0.08f, ProgressionComponents.getDurabilityState(held)));
            held.applyComponents(copy.getComponentsPatch());
            ServerBallisticsEngine.playSound(player.level(), player.getX(), player.getY(), player.getZ(),
                    "item.crossbow.loading_end", 0.95f, 1.35f);
            player.displayClientMessage(Component.literal("Casing ejected — weapon cleared!").withStyle(ChatFormatting.GREEN), true);
        } else {
            player.getPersistentData().putLong("aa_jam_rack_tap", now);
            ServerBallisticsEngine.playSound(player.level(), player.getX(), player.getY(), player.getZ(),
                    "block.iron_trapdoor.open", 0.75f, 1.55f);
            player.displayClientMessage(Component.literal("Tap [R] again immediately to rack jammed casing!").withStyle(ChatFormatting.YELLOW), true);
        }
        return true;
    }

    public static void applyMaintenanceKit(ServerPlayer player, ItemStack weapon) {
        float prev = ProgressionComponents.getDurabilityState(weapon);
        float next = Math.min(1.0f, prev + 0.50f);
        ItemStack copy = weapon.copy();
        copy.set(ProgressionComponents.DURABILITY_STATE.get(), next);
        copy.set(ProgressionComponents.JAMMED_STATE.get(), false);
        weapon.applyComponents(copy.getComponentsPatch());
        ServerBallisticsEngine.playSound(player.level(), player.getX(), player.getY(), player.getZ(),
                "block.smithing_table.use", 0.85f, 1.45f);
        player.displayClientMessage(Component.literal(
                "Serviced " + weapon.getHoverName().getString() + " -> " + Math.round(next * 100f) + "% Cleanliness")
                .withStyle(ChatFormatting.GREEN), true);
    }

    public static boolean usePrimaryAmmoBrick(ServerPlayer player) {
        boolean refilled = false;
        for (int i = 0; i < 9; i++) {
            ItemStack slot = player.getInventory().getItem(i);
            if (!GearProgressionEngine.isProgressableWeapon(slot)) continue;
            if (AmmoTierResolver.of(slot) != AmmoTier.PRIMARY) continue;
            CleanroomGunProfile prof = CleanroomProfileResolver.resolve(slot, player);
            if (prof != null) {
                ItemStack updated = GunStateAccess.copyUpdated(slot, player, prev -> prev.withMagazine(prof.magazineCapacity(), true));
                player.getInventory().setItem(i, updated);
                refilled = true;
            }
        }
        if (refilled) {
            ServerBallisticsEngine.playSound(player.level(), player.getX(), player.getY(), player.getZ(),
                    "item.armor.equip_iron", 0.85f, 1.35f);
        }
        return refilled;
    }

    @SubscribeEvent
    public static void onAmmoBrickPickup(ItemEntityPickupEvent.Post event) {
        if (!(event.getPlayer() instanceof ServerPlayer sp)) return;
        ItemStack picked = event.getOriginalStack();
        boolean isBrick = picked.getItem() instanceof SpecialAmmoItem
                || picked.getItem() instanceof HeavyAmmoItem
                || picked.getItem() instanceof ProgressionItems.PrimaryAmmoItem;
        boolean isMoteOrTrace = picked.is(ProgressionItems.item(ProgressionItems.VOID_TRACE))
                || picked.is(ProgressionItems.item(ProgressionItems.ENERGY_ORB))
                || picked.is(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("destiny2mc", "mote_of_light")));

        if (isBrick) {
            for (int i = 0; i < 9; i++) {
                ItemStack hotbar = sp.getInventory().getItem(i);
                if ("sweet_business".equals(WeaponTierClassifier.itemId(hotbar))
                        && GearProgressionEngine.isRank20Awakened(sp, hotbar)) {
                    CleanroomGunProfile prof = CleanroomProfileResolver.resolve(hotbar, sp);
                    if (prof != null) {
                        sp.getInventory().setItem(i, GunStateAccess.copyUpdated(hotbar, sp, p -> p.withMagazine(prof.magazineCapacity(), true)));
                    }
                }
                if (picked.getItem() instanceof HeavyAmmoItem && "hollow_denial".equals(WeaponTierClassifier.itemId(hotbar))) {
                    sp.getInventory().setItem(i, GunStateAccess.copyUpdated(hotbar, sp, p -> p.withReserve(Math.min(400, p.reserveAmmo() + 75))));
                }
            }
        }
        if ((isBrick || isMoteOrTrace) && ArmorEffects.hasSetPieces(sp, ArmorPiece.Suit.RULL, 3)) {
            sp.getPersistentData().putLong("aa_rull_munitions_until", sp.level().getGameTime() + 200L);
        }
        if (isMoteOrTrace && !picked.is(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("destiny2mc", "mote_of_light")))) {
            VoidBoundCombatEngine.consumeVoidTraceOrOrb(sp, picked.is(ProgressionItems.item(ProgressionItems.VOID_TRACE)));
        }
    }

    public static void broadcastAcoustics(ServerPlayer shooter, ItemStack weapon) {
        if (!(shooter.level() instanceof ServerLevel sl)) return;
        int baseRadius = WeaponTierClassifier.baseAcousticRadius(weapon);
        if (baseRadius <= 0) {
            return;
        }
        float mult = ArmorEffects.hasSetPieces(shooter, ArmorPiece.Suit.SCAVENGER, 2) ? 0.75f : 1.0f;
        int radius = Math.max(4, Math.round(baseRadius * mult));

        sl.gameEvent(shooter, GameEvent.PROJECTILE_SHOOT, shooter.position());

        long now = sl.getGameTime();
        if (now - shooter.getPersistentData().getLong("aa_acoustic_scan_t") < 6L) return;
        shooter.getPersistentData().putLong("aa_acoustic_scan_t", now);

        double rSq = (double) radius * (double) radius;
        AABB box = shooter.getBoundingBox().inflate(radius);
        for (Mob mob : sl.getEntitiesOfClass(Mob.class, box,
                m -> m.isAlive() && !m.isAlliedTo(shooter) && m.distanceToSqr(shooter) <= rSq)) {
            if (mob instanceof Warden warden) {
                warden.increaseAngerAt(shooter, 35, true);
            } else if ((mob instanceof Zombie || FactionEnemies.isEnemy(mob)) && mob.getTarget() == null) {
                mob.setTarget(shooter);
            }
        }
    }
}
