package com.jax.destiny2mc.armor;

import com.jax.destiny2mc.ageless.fx.EffectProfile;
import com.jax.destiny2mc.ageless.fx.VoxelCue;
import com.jax.destiny2mc.ageless.fx.VoxelEffects;
import com.jax.destiny2mc.binder.BinderAbility;
import com.jax.destiny2mc.binder.FactionEnemies;
import com.jax.destiny2mc.cleanroom.ammo.HeavyAmmoSystem;
import com.jax.destiny2mc.cleanroom.component.GunStateAccess;
import com.jax.destiny2mc.cleanroom.spec.CleanroomGunProfile;
import com.jax.destiny2mc.cleanroom.spec.CleanroomProfileResolver;
import com.jax.destiny2mc.frontier.CombatRules;
import com.jax.destiny2mc.item.DestinyGunItem;
import com.jax.destiny2mc.progression.GearProgressionEngine;
import com.jax.destiny2mc.progression.ProgressionItems;
import com.jax.destiny2mc.progression.VoidBoundCombatEngine;
import com.jax.destiny2mc.progression.WeaponTierClassifier;
import com.jax.destiny2mc.tenno.melee.TennoMeleeItem;
import com.jax.destiny2mc.tenno.parkour.ParkourData;
import com.jax.destiny2mc.tenno.parkour.ParkourState;
import com.jax.destiny2mc.world.RadiolariaLiquidBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Complete "3 + 1" Set Bonus Evaluator (Sets #1-#3 = 2pc; Sets #4-#12 = 2pc + 3pc)
 * and all 12 Exotic Armor Rank 0 Base + Rank 20 Signature Awakening runtime hooks.
 */
@EventBusSubscriber(modid = "destiny2mc")
public final class ArmorEffects {
    private static final String CLOCKS = "AgelessArmorClocks";
    private static final EquipmentSlot[] SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    private ArmorEffects() {}

    public static int countSetPieces(Player player, ArmorPiece.Suit suit) {
        if (player == null || suit == null) return 0;
        int count = 0;
        for (EquipmentSlot slot : SLOTS) {
            ItemStack stack = player.getItemBySlot(slot);
            if (stack.getItem() instanceof ArsenalArmorItem armor
                    && armor.piece.suit == suit
                    && armor.getEquipmentSlot() == slot) {
                count++;
            }
        }
        return count;
    }

    public static boolean hasSetPieces(Player player, ArmorPiece.Suit suit, int requiredPieces) {
        return countSetPieces(player, suit) >= requiredPieces;
    }

    public static ItemStack findEquippedExoticStack(Player player, ArmorPiece piece) {
        if (player == null || piece == null) return ItemStack.EMPTY;
        ItemStack st = player.getItemBySlot(piece.type.getSlot());
        return (st.getItem() instanceof ArsenalArmorItem armor && armor.piece == piece) ? st : ItemStack.EMPTY;
    }

    public static boolean isWearingExotic(Player player, ArmorPiece piece) {
        return !findEquippedExoticStack(player, piece).isEmpty();
    }

    public static boolean isWearingAwakenedExotic(Player player, ArmorPiece piece) {
        ItemStack st = findEquippedExoticStack(player, piece);
        return !st.isEmpty() && GearProgressionEngine.isArmorRank20Awakened(player, st);
    }

    private static boolean spend(ServerPlayer player, String key, int period) {
        var data = player.getPersistentData();
        if (!data.contains(CLOCKS, Tag.TAG_COMPOUND)) data.put(CLOCKS, new CompoundTag());
        var clocks = data.getCompound(CLOCKS);
        long now = player.serverLevel().getServer().overworld().getGameTime();
        if (clocks.getLong(key) > now) return false;
        clocks.putLong(key, now + period);
        return true;
    }

    @SubscribeEvent
    public static void clone(PlayerEvent.Clone event) {
        var old = event.getOriginal().getPersistentData();
        if (old.contains(CLOCKS, Tag.TAG_COMPOUND)) {
            event.getEntity().getPersistentData().put(CLOCKS, old.getCompound(CLOCKS).copy());
        }
    }

    // --- Tick Evaluator: Actium War Rig, Lucky Pants holster, Solaris Overshield, Gauss Redline, Nezarec ---
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.isAlive() || player.isSpectator()) return;
        long now = player.level().getGameTime();

        // Gauss Redline Plating: Sprinting/Sliding/Dodging charges Redline Battery (0..100)
        if (isWearingExotic(player, ArmorPiece.GAUSS_REDLINE_PLATING)) {
            ParkourState ps = ParkourData.stateOf(player);
            int battery = player.getPersistentData().getInt("aa_gauss_redline");
            if (player.isSprinting() || ps == ParkourState.SLIDE || ps == ParkourState.ROLL || ps == ParkourState.JUMP_KICK || ps == ParkourState.WALL_DASH) {
                battery = Math.min(100, battery + 2);
            } else if (player.tickCount % 5 == 0) {
                battery = Math.max(0, battery - 1);
            }
            player.getPersistentData().putInt("aa_gauss_redline", battery);
        }

        // Actium War Rig (every 30 ticks = 1.5s): auto-loads 10% of held Auto Rifle or Machine Gun mag
        if (player.tickCount % 30 == 0 && isWearingExotic(player, ArmorPiece.ACTIUM_WAR_RIG)) {
            ItemStack held = player.getMainHandItem();
            String arch = WeaponTierClassifier.archetypeKey(held);
            if ("auto".equals(arch) || "mg".equals(arch)) {
                CleanroomGunProfile prof = CleanroomProfileResolver.resolve(held, player);
                if (prof != null) {
                    int curMag = GunStateAccess.getOrInit(held, player).magazineAmmo();
                    if (curMag < prof.magazineCapacity()) {
                        int add = Math.max(1, (int) Math.ceil(prof.magazineCapacity() * 0.10));
                        GunStateAccess.updateHeld(player, held, p -> p.withMagazine(Math.min(prof.magazineCapacity(), p.magazineAmmo() + add), true));
                    }
                }
            }
        }

        // Lucky Pants: holster auto-loads stowed Hand Cannons every 20 ticks
        if (player.tickCount % 20 == 0 && isWearingExotic(player, ArmorPiece.LUCKY_PANTS)) {
            ItemStack main = player.getMainHandItem();
            for (int i = 0; i < 9; i++) {
                ItemStack slot = player.getInventory().getItem(i);
                if (slot == main || !"hc".equals(WeaponTierClassifier.archetypeKey(slot))) continue;
                CleanroomGunProfile prof = CleanroomProfileResolver.resolve(slot, player);
                if (prof != null && GunStateAccess.getOrInit(slot, player).magazineAmmo() < prof.magazineCapacity()) {
                    player.getInventory().setItem(i, GunStateAccess.copyUpdated(slot, player,
                            p -> p.withMagazine(Math.min(prof.magazineCapacity(), p.magazineAmmo() + 1), true)));
                }
            }
        }

        // Solaris Hazmat 2pc [Thermal Shield-Gate]: 4 HP Absorption Overshield after 5s (100 ticks) out of combat
        if (player.tickCount % 20 == 0 && hasSetPieces(player, ArmorPiece.Suit.SOLARIS, 2)) {
            long lastHurt = player.getPersistentData().getLong("aa_last_damaged_t");
            if (now - lastHurt >= 100L && player.getAbsorptionAmount() < 4.0f) {
                player.setAbsorptionAmount(4.0f);
            }
        }

        // Nezarec's Sin R20 [Abyssal Surge] & Heart of Inmost Light extra Binder cooldown acceleration
        if (player.tickCount % 10 == 0) {
            if (player.getPersistentData().getLong("aa_nezarec_until") > now) {
                VoidBoundCombatEngine.siphonBinderCooldowns(player, isWearingAwakenedExotic(player, ArmorPiece.NEZARECS_SIN) ? 15 : 8);
            }
            if (player.getPersistentData().getLong("aa_hoil_until") > now) {
                int stacks = Math.max(1, player.getPersistentData().getInt("aa_hoil_stacks"));
                VoidBoundCombatEngine.siphonBinderCooldowns(player, 6 * stacks);
            }
            if (player.getPersistentData().getLong("aa_pervading_brilliance_until") > now) {
                VoidBoundCombatEngine.siphonBinderCooldowns(player, 10); // Resonant Witness 3pc 2.0x Binder CD speed
            }
        }
    }

    // --- Incoming Damage Protection & Set/Exotic Defensive Triggers ---
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void setProtection(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            // Outgoing Synthoceps R0/R20 (+50% melee when 3+ hostiles within 8m, +35% Glaive/Sword cleave)
            if (event.getSource().getEntity() instanceof ServerPlayer attacker) {
                applyOutgoingArmorBonuses(attacker, event);
            }
            return;
        }

        long now = player.level().getGameTime();
        player.getPersistentData().putLong("aa_last_damaged_t", now);
        var source = event.getSource();

        // Set #8 Kabr 2pc [Glass Lattice]: Full immunity to Vex Radiolaria fluid damage/dissolution!
        if (source.is(RadiolariaLiquidBlock.RADIOLARIA_DAMAGE) && hasSetPieces(player, ArmorPiece.Suit.KABR, 2)) {
            event.setCanceled(true);
            return;
        }

        if (source.is(DamageTypeTags.BYPASSES_ARMOR) && !source.is(DamageTypes.SONIC_BOOM)) return;

        float amount = event.getAmount();

        // Set #12 Resonant Witness 2pc [Harmonic Dissonance]: -25% Warden sonic & Darkness CC damage
        if ((source.is(DamageTypes.SONIC_BOOM) || source.getEntity() instanceof Warden)
                && hasSetPieces(player, ArmorPiece.Suit.RESONANT_WITNESS, 2)) {
            amount *= 0.75f;
        }

        // Set #4 Vanguard Knight-Errant 2pc [Frontier Recon]: -15% burn/splash
        if ((source.is(DamageTypeTags.IS_FIRE) || source.is(DamageTypeTags.IS_EXPLOSION))
                && hasSetPieces(player, ArmorPiece.Suit.KNIGHT_ERRANT, 2)) {
            amount *= 0.85f;
        }

        // Set #5 Solaris Hazmat 2pc: -50% fire/magma/freeze environmental ticks
        if ((source.is(DamageTypeTags.IS_FIRE) || source.is(DamageTypeTags.IS_FREEZING))
                && hasSetPieces(player, ArmorPiece.Suit.SOLARIS, 2)) {
            amount *= 0.50f;
        }

        // Riskrunner R0 [Arc Conductor]: 50% Arc DR while active
        if (player.getPersistentData().getLong("aa_arc_until") > now
                && "riskrunner".equals(WeaponTierClassifier.itemId(player.getMainHandItem()))) {
            amount *= 0.50f;
        }

        // Set #8/#9/#10 Raid 2pc damage reductions
        if (source.is(DamageTypeTags.IS_EXPLOSION)) {
            if (hasSetPieces(player, ArmorPiece.Suit.RULL, 2)) amount *= 0.75f;
            if (hasSetPieces(player, ArmorPiece.Suit.WILLBREAKER, 2)) amount *= 0.80f;
        } else if (source.is(DamageTypeTags.IS_PROJECTILE) || source.getDirectEntity() instanceof Projectile) {
            if (hasSetPieces(player, ArmorPiece.Suit.KABR, 2)) amount *= 0.82f;
        } else if (source.getDirectEntity() instanceof Mob mob && source.getEntity() == mob && hostile(player, mob)) {
            if (hasSetPieces(player, ArmorPiece.Suit.WILLBREAKER, 2)) amount *= 0.80f;
        }

        // Solaris 3pc [Capacitor Discharge]: Overshield break vents 5-block Arc stun pulse (12s CD)
        if (player.getAbsorptionAmount() > 0.0f && amount >= player.getAbsorptionAmount()
                && hasSetPieces(player, ArmorPiece.Suit.SOLARIS, 3) && spend(player, "solaris_vent", 240)) {
            nearby(player, 5.0, false);
            cue(player, "arc", VoxelCue.Kind.RING, player.position().add(0, 0.5, 0), 5.0f);
        }

        // Spliced Cosmoclast 2pc [Directive: Replicate]: 5-block blinding nanite vent below 30% HP (20s CD)
        if (player.getHealth() - amount <= player.getMaxHealth() * 0.30f
                && hasSetPieces(player, ArmorPiece.Suit.COSMOCLAST, 2) && spend(player, "cosmoclast_vent", 400)) {
            nearby(player, 5.0, true);
            cue(player, "solar", VoxelCue.Kind.BURST, player.position().add(0, 0.8, 0), 3.0f);
        }

        event.setAmount(amount);
    }

    private static void applyOutgoingArmorBonuses(ServerPlayer attacker, LivingIncomingDamageEvent event) {
        long now = attacker.level().getGameTime();
        // Synthoceps: +50% melee when 3+ hostiles within 8m (lingers 5s at R20 + +35% Glaive/Sword cleave)
        if (isWearingExotic(attacker, ArmorPiece.SYNTHOCEPS)) {
            int nearbyHostiles = attacker.serverLevel().getEntitiesOfClass(Mob.class, attacker.getBoundingBox().inflate(8.0),
                    m -> hostile(attacker, m)).size();
            if (nearbyHostiles >= 3) {
                attacker.getPersistentData().putLong("aa_synthoceps_linger", now + 100L);
            }
            boolean bioticActive = nearbyHostiles >= 3
                    || (isWearingAwakenedExotic(attacker, ArmorPiece.SYNTHOCEPS)
                    && attacker.getPersistentData().getLong("aa_synthoceps_linger") > now);
            if (bioticActive && event.getSource().getDirectEntity() == attacker) {
                ItemStack held = attacker.getMainHandItem();
                boolean bladeOrGlaive = held.getItem() instanceof TennoMeleeItem
                        || held.getItem() instanceof com.jax.destiny2mc.progression.DestinyMeleeWeaponItem;
                event.setAmount(event.getAmount() * (bladeOrGlaive ? 1.35f : 1.50f));
            }
        }
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        // Set #3 Tenno Outrider 2pc [Void Acrobat]: -30% fall damage
        if (hasSetPieces(player, ArmorPiece.Suit.OUTRIDER, 2)) {
            event.setDamageMultiplier(event.getDamageMultiplier() * 0.70f);
        }
        if (isWearingExotic(player, ArmorPiece.LION_RAMPANT)) {
            event.setDamageMultiplier(event.getDamageMultiplier() * 0.50f);
        }
    }

    @SubscribeEvent
    public static void onKnockback(LivingKnockBackEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        // Gauss Redline R20 >80% battery: complete KB/stagger immunity!
        if (isWearingAwakenedExotic(player, ArmorPiece.GAUSS_REDLINE_PLATING)
                && player.getPersistentData().getInt("aa_gauss_redline") >= 80) {
            event.setCanceled(true);
            return;
        }
        if (hasSetPieces(player, ArmorPiece.Suit.RULL, 2)) {
            event.setStrength(event.getStrength() * 0.50f);
        } else if (hasSetPieces(player, ArmorPiece.Suit.IRON_COMPANION, 2)) {
            event.setStrength(event.getStrength() * 0.65f);
        }
    }

    @SubscribeEvent
    public static void onKillSetAndExoticHooks(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer killer) || !(event.getEntity().level() instanceof ServerLevel sl)) {
            return;
        }
        LivingEntity victim = event.getEntity();
        long now = sl.getGameTime();
        ItemStack held = killer.getMainHandItem();
        boolean elite = FactionEnemies.isEnemy(victim) && victim.getMaxHealth() >= 45.0f;

        // Set #6 Iron Companion 3pc [Strength of the Pack]: Elite or <35% HP kill heals 2 Hearts & -2s Binder CD (5s CD)
        if ((elite || killer.getHealth() <= killer.getMaxHealth() * 0.35f)
                && hasSetPieces(killer, ArmorPiece.Suit.IRON_COMPANION, 3) && spend(killer, "iron_pack", 100)) {
            killer.heal(4.0f);
            VoidBoundCombatEngine.siphonBinderCooldowns(killer, 40);
        }

        // Set #9 Willbreaker 2pc & 3pc [Tithe of the Pit & Sword Logic Ascendant]
        boolean meleeOrSorrow = held.getItem() instanceof TennoMeleeItem
                || held.getItem() instanceof com.jax.destiny2mc.progression.DestinyMeleeWeaponItem
                || victim.hasEffect(MobEffects.POISON) || victim.hasEffect(MobEffects.WITHER);
        if (meleeOrSorrow && hasSetPieces(killer, ArmorPiece.Suit.WILLBREAKER, 2)) {
            killer.removeEffect(MobEffects.POISON);
            killer.removeEffect(MobEffects.WITHER);
            effect(killer, MobEffects.REGENERATION, 60, 0);
        }
        if (meleeOrSorrow && hasSetPieces(killer, ArmorPiece.Suit.WILLBREAKER, 3)) {
            int stacks = (killer.getPersistentData().getLong("aa_sword_logic_until") > now)
                    ? Math.min(4, killer.getPersistentData().getInt("aa_sword_logic_stacks") + 1) : 1;
            killer.getPersistentData().putInt("aa_sword_logic_stacks", stacks);
            killer.getPersistentData().putLong("aa_sword_logic_until", now + 240L);
            if (killer.getRandom().nextFloat() < 0.35f) {
                sl.addFreshEntity(new ItemEntity(sl, victim.getX(), victim.getY() + 0.3, victim.getZ(),
                        new ItemStack(ProgressionItems.item(ProgressionItems.VOID_TRACE), 1)));
            }
        }

        // Nezarec's Sin: any Void weapon or Void Binder kill grants Abyssal Extractors
        int elem = VoidBoundCombatEngine.resolveWeaponElement(killer, held);
        boolean voidAbility = "void".equals(victim.getPersistentData().getString("aa_binder_last_element"))
                && victim.getPersistentData().getLong("aa_binder_last_tick") + 40L >= now;
        if ((elem == 3 || voidAbility) && isWearingExotic(killer, ArmorPiece.NEZARECS_SIN)) {
            killer.getPersistentData().putLong("aa_nezarec_until", now + 160L);
        }

        // Celestial Nighthawk R20 [Hawkeye Hack]: Sniper/LFR crit kills refund 6% Super
        String arch = WeaponTierClassifier.archetypeKey(held);
        if (("sniper".equals(arch) || "linear".equals(arch)) && isWearingAwakenedExotic(killer, ArmorPiece.CELESTIAL_NIGHTHAWK)) {
            VoidBoundCombatEngine.siphonBinderCooldowns(killer, 216); // ~6% of 180s Super
        }
    }

    private static boolean hostile(ServerPlayer player, Mob mob) {
        return mob.isAlive() && !mob.isAlliedTo(player) && (mob instanceof Enemy || mob.getTarget() == player);
    }

    private static void effect(LivingEntity e, Holder<MobEffect> type, int duration, int amplifier) {
        e.addEffect(new MobEffectInstance(type, duration, amplifier, false, true, true));
    }

    private static void nearby(ServerPlayer player, double radius, boolean blind) {
        for (var mob : player.serverLevel().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(radius),
                m -> hostile(player, m) && player.distanceToSqr(m) <= radius * radius && player.hasLineOfSight(m))) {
            effect(mob, MobEffects.MOVEMENT_SLOWDOWN, 70, 1);
            if (blind) {
                effect(mob, MobEffects.BLINDNESS, 70, 0);
                if (mob.getTarget() == player) mob.setTarget(null);
            }
        }
    }

    private static void cue(ServerPlayer p, String element, VoxelCue.Kind kind, Vec3 at, float radius) {
        VoxelEffects.emit(p.serverLevel(), kind, EffectProfile.named(element, 0), at, at, radius);
    }

    private static void ward(ServerPlayer p) {
        if (!spend(p, "saint_ward", 200)) return;
        int amp = isWearingAwakenedExotic(p, ArmorPiece.HELM_OF_SAINT_14) ? 2 : 0;
        effect(p, MobEffects.ABSORPTION, 160, amp);
        if (isWearingAwakenedExotic(p, ArmorPiece.HELM_OF_SAINT_14)) {
            for (ServerPlayer ally : p.serverLevel().getEntitiesOfClass(ServerPlayer.class, p.getBoundingBox().inflate(5.0),
                    a -> a != p && a.isAlive())) {
                effect(ally, MobEffects.ABSORPTION, 160, 1);
            }
        }
        nearby(p, 5.0, true);
        cue(p, "void", VoxelCue.Kind.RING, p.position().add(0, .4, 0), 4.8f);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void shieldBlock(LivingShieldBlockEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && event.getBlocked() && event.getBlockedDamage() > 0
                && isWearingExotic(p, ArmorPiece.HELM_OF_SAINT_14)) {
            ward(p);
        }
    }

    /** One grant per successful Binder cast. true means the bonus reserve paid for the grenade. */
    public static boolean afterCast(ServerPlayer player, BinderAbility ability) {
        long now = player.level().getGameTime();

        // Set #11 Spliced Cosmoclast 3pc [Perfected Swarm]: casting any Binder ability splices weapons for 8s
        if (hasSetPieces(player, ArmorPiece.Suit.COSMOCLAST, 3)) {
            player.getPersistentData().putLong("aa_cosmoclast_splice_until", now + 160L);
        }

        // Heart of Inmost Light: casting any Binder slot empowers other slots for 8s (stacks 2x at R20)
        if (isWearingExotic(player, ArmorPiece.HEART_OF_INMOST_LIGHT)) {
            int maxStacks = isWearingAwakenedExotic(player, ArmorPiece.HEART_OF_INMOST_LIGHT) ? 2 : 1;
            int cur = player.getPersistentData().getLong("aa_hoil_until") > now
                    ? Math.min(maxStacks, player.getPersistentData().getInt("aa_hoil_stacks") + 1) : 1;
            player.getPersistentData().putInt("aa_hoil_stacks", cur);
            player.getPersistentData().putLong("aa_hoil_until", now + 160L);
        }

        if (ability.category().equals("grenade") && isWearingExotic(player, ArmorPiece.THE_ARMAMENTARIUM)) {
            // R20 [Firepower Ordnance]: auto-loads 25% of Heavy weapon from reserves on grenade cast/hit
            if (isWearingAwakenedExotic(player, ArmorPiece.THE_ARMAMENTARIUM)) {
                for (int i = 0; i < 9; i++) {
                    ItemStack st = player.getInventory().getItem(i);
                    if (st.getItem() instanceof DestinyGunItem dg
                            && com.jax.destiny2mc.cleanroom.ammo.AmmoTierResolver.of(dg.spec) == com.jax.destiny2mc.cleanroom.ammo.AmmoTier.HEAVY) {
                        CleanroomGunProfile prof = CleanroomProfileResolver.resolve(st, player);
                        int res = HeavyAmmoSystem.getReserve(st, dg.spec);
                        if (prof != null && res > 0) {
                            int load = Math.min(res, Math.max(1, (int) Math.ceil(prof.magazineCapacity() * 0.25)));
                            HeavyAmmoSystem.updateHeldHeavy(player, st, dg.spec, res - load);
                            player.getInventory().setItem(i, GunStateAccess.copyUpdated(st, player,
                                    p -> p.withMagazine(Math.min(prof.magazineCapacity(), p.magazineAmmo() + load), true)));
                        }
                    }
                }
            }
            return spend(player, "reserve_grenade", 700);
        }

        switch (ability.id()) {
            case "towering_barricade", "rally_barricade", "ward_of_dawn", "healing_rift", "empowering_rift" -> {
                if (isWearingExotic(player, ArmorPiece.HELM_OF_SAINT_14)) ward(player);
            }
            case "marksmans_dodge", "gamblers_dodge", "acrobats_dodge" -> {
                if (isWearingExotic(player, ArmorPiece.MASK_OF_BAKRIS)) shift(player);
            }
        }
        return false;
    }


    public static float abilityCooldownMultiplier(ServerPlayer player, int slot) {
        if (player == null) return 1.0f;
        long now = player.level().getGameTime();
        float mult = 1.0f;
        // Armor Rank 0-20 & Polarization tuning nodes (-2.5% per polarized piece)
        for (EquipmentSlot eq : SLOTS) {
            ItemStack st = player.getItemBySlot(eq);
            if (st.getItem() instanceof ArsenalArmorItem) {
                int rank = com.jax.destiny2mc.progression.ProgressionComponents.getArmorRank(st);
                int pols = com.jax.destiny2mc.progression.ProgressionComponents.getArmorPolarizations(st);
                mult -= (rank * 0.002f) + (pols * 0.025f);
            }
        }
        // Set #12 Resonant Witness 3pc: -20% Prismatic & Ultimate/Tactical cooldowns
        if (hasSetPieces(player, ArmorPiece.Suit.RESONANT_WITNESS, 3)) {
            mult *= 0.80f;
        }
        // Heart of Inmost Light empowerment
        if (player.getPersistentData().getLong("aa_hoil_until") > now) {
            int stacks = Math.clamp(player.getPersistentData().getInt("aa_hoil_stacks"), 1, 2);
            mult *= (1.0f - 0.15f * stacks);
        }
        // Song of Flame Ultimate active: 4.0x ability regeneration (0.25x cooldown)
        if (player.getPersistentData().getLong("aa_song_of_flame_until") > now && slot < 3) {
            mult *= 0.25f;
        }
        return Math.max(0.20f, mult);
    }

    private static void shift(ServerPlayer p) {
        if (p.isPassenger() || p.isSleeping()) return;
        var velocity = p.getDeltaMovement();
        Vec3 direction = velocity.multiply(1, 0, 1).normalize();
        if (direction.lengthSqr() < .9) {
            double yaw = Math.toRadians(p.getYRot());
            direction = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
        }
        var level = p.serverLevel();
        var origin = p.position();
        Vec3 destination = origin;
        // 10-block Fallen Captain Shift-Blink (40 quarter-block steps)
        for (int i = 1; i <= 40; i++) {
            var offset = direction.scale(i * .25);
            var candidate = origin.add(offset);
            AABB box = p.getBoundingBox().move(offset);
            if (!level.hasChunksAt(BlockPos.containing(box.minX, box.minY, box.minZ), BlockPos.containing(box.maxX, box.maxY, box.maxZ))
                    || !level.getWorldBorder().isWithinBounds(box) || !level.noCollision(p, box)) break;
            destination = candidate;
        }
        if (origin.distanceToSqr(destination) < .25) return;
        p.teleportTo(destination.x, destination.y, destination.z);
        p.setDeltaMovement(0, velocity.y, 0);
        p.hurtMarked = true;
        cue(p, "stasis", VoxelCue.Kind.BLINK_OUT, origin.add(0, .8, 0), 1f);
        cue(p, "stasis", VoxelCue.Kind.BLINK_IN, destination.add(0, .8, 0), 1f);
        if (isWearingAwakenedExotic(p, ArmorPiece.MASK_OF_BAKRIS)) {
            nearby(p, 5.0, false);
            p.getPersistentData().putLong("aa_bakris_surge_until", level.getGameTime() + 200L);
        } else {
            nearby(p, 3.5, false);
        }
    }
}
