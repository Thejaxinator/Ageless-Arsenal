package com.jax.destiny2mc.progression;

import com.jax.destiny2mc.ModRegistries;
import com.jax.destiny2mc.ageless.fx.EffectProfile;
import com.jax.destiny2mc.ageless.fx.VoxelCue;
import com.jax.destiny2mc.ageless.fx.VoxelEffects;
import com.jax.destiny2mc.armor.ArmorEffects;
import com.jax.destiny2mc.armor.ArmorPiece;
import com.jax.destiny2mc.binder.BinderCatalog;
import com.jax.destiny2mc.binder.BinderState;
import com.jax.destiny2mc.binder.FactionEnemies;
import com.jax.destiny2mc.cleanroom.component.GunStateAccess;
import com.jax.destiny2mc.cleanroom.spec.CleanroomGunProfile;
import com.jax.destiny2mc.cleanroom.spec.CleanroomProfileResolver;
import com.jax.destiny2mc.frontier.CombatRules;
import com.jax.destiny2mc.frontier.FrontierHazard;
import com.jax.destiny2mc.frontier.FrontierProjectile;
import com.jax.destiny2mc.item.DestinyGunItem;
import com.jax.destiny2mc.status.ActiveStatusEngine;
import com.jax.destiny2mc.status.StatusType;
import com.jax.destiny2mc.tenno.TennoGunItem;
import com.jax.destiny2mc.tenno.melee.TennoMeleeItem;
import com.jax.destiny2mc.tenno.parkour.ParkourData;
import com.jax.destiny2mc.tenno.parkour.ParkourState;
import com.jax.destiny2mc.weapon.GunDataHelper;
import com.jax.destiny2mc.weapon.ServerBallisticsEngine;
import com.jax.destiny2mc.weapon.WeaponPerkRegistry;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Void-Bound Combat Loop on NeoForge.EVENT_BUS:
 * - LivingDamageEvent.Pre: 35%-45% archetype base-damage variance enforcement + Elemental Shield matching (2.0x / 0.5x + stagger)
 * - Two-Way Energy Siphon + 3s Firearm-Stagger Quick-Melee Finisher (Void Trace / Energy Orb + -4s Binder CD)
 * - Orb of Power pickup (+15% Super Energy, Thread of Warding, Explosive Light perk stacks)
 * - SIVA Nanite Replication intrinsic & DestinyMeleeWeaponItem / Warframe melee exotic signatures
 * - Parkour 2.0 Aim-Glide 2.5s precision fall-velocity hover
 */
@EventBusSubscriber(modid = "destiny2mc")
public final class VoidBoundCombatEngine {
    private VoidBoundCombatEngine() {}

    public static int resolveWeaponElement(ServerPlayer player, ItemStack stack) {
        if (stack == null || stack.isEmpty()) return 0;
        String id = WeaponTierClassifier.itemId(stack);
        if ("murmur".equals(id)) {
            return GunStateAccess.getOrInit(stack, player).altModeFlag() > 0 ? 2 : 1;
        }
        if ("chroniton_trace_carbine".equals(id)) {
            return GunStateAccess.getOrInit(stack, player).altModeFlag() > 0 ? 3 : 1;
        }
        if (stack.getItem() instanceof DestinyGunItem dg) {
            return dg.spec.element;
        }
        if (stack.getItem() instanceof DestinyMeleeWeaponItem dm) {
            return dm.meleeSpec.element;
        }
        if (stack.getItem() instanceof TennoGunItem tg) {
            return switch (tg.profile().family) {
                case FLAME -> 1;
                case MICROWAVE, AKSONDOL -> 2;
                case BUBONICO, TORID -> 5;
                default -> ("amprex".equals(id) ? 2 : ("nataruk".equals(id) || "phantasma_prime".equals(id) ? 1 : 0));
            };
        }
        return 0;
    }

    public static int resolveTargetElementalShield(LivingEntity target) {
        if (target == null || !FactionEnemies.isEnemy(target) || FactionEnemies.isBoss(target)) return 0;
        if (target.getMaxHealth() < 26.0f) return 0;
        long now = target.level().getGameTime();
        if (target.getPersistentData().getLong("aa_elem_shield_broken_until") > now) {
            return 0;
        }
        String path = BuiltInRegistries.ENTITY_TYPE.getKey(target.getType()).getPath();
        if (path.contains("captain") || path.contains("harpy") || path.contains("corpus") || path.contains("chieftain")) return 2;
        if (path.contains("wizard") || path.contains("centurion") || path.contains("incendior")) return 1;
        if (path.contains("minotaur") || path.contains("taken_acolyte") || path.contains("taken_wizard") || path.contains("colossus")) return 3;
        if (path.contains("dread_") || path.contains("subjugator") || path.contains("weaver") || path.contains("attendant")) return 4;
        return 0;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onLivingDamagePre(LivingDamageEvent.Pre event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide()) return;
        long now = target.level().getGameTime();
        float dmg = event.getNewDamage();
        if (dmg <= 0.0f) return;

        if (target.getPersistentData().getLong("aa_tractor_vuln_until") > now) dmg *= 1.30f;
        if (target.getPersistentData().getLong("aa_howl_weaken_until") > now) dmg *= 1.25f;
        if (target.getPersistentData().getLong("aa_siva_until") > now) dmg *= 1.15f;

        if (!(event.getSource().getEntity() instanceof ServerPlayer shooter)) {
            event.setNewDamage(dmg);
            return;
        }

        ItemStack held = shooter.getMainHandItem();
        String weaponId = WeaponTierClassifier.itemId(held);

        if (GearProgressionEngine.isProgressableWeapon(held)) {
            ArsenalRarity rarity = WeaponTierClassifier.rarityOfWeapon(held);
            if (rarity == ArsenalRarity.COMMON) {
                dmg *= 1.04f;
            }
        }

        int wepElem = resolveWeaponElement(shooter, held);
        if (wepElem == 0 && target.getPersistentData().getLong("aa_disruption_break_until") > now) {
            dmg *= 1.50f;
        }
        if ((wepElem == 2 || wepElem == 4) && shooter.getPersistentData().getLong("aa_bakris_surge_until") > now) {
            dmg *= 1.25f;
        }
        if (shooter.getPersistentData().getLong("aa_sword_logic_until") > now) {
            int slStacks = Math.clamp(shooter.getPersistentData().getInt("aa_sword_logic_stacks"), 0, 4);
            dmg *= (1.0f + 0.06f * slStacks);
        }
        if ("hc".equals(WeaponTierClassifier.archetypeKey(held))
                && shooter.getPersistentData().getLong("aa_lucky_pants_until") > now) {
            int lp = Math.min(6, shooter.getPersistentData().getInt("aa_lucky_pants_stacks") + 1);
            shooter.getPersistentData().putInt("aa_lucky_pants_stacks", lp);
            dmg *= (1.0f + 0.18f * lp);
        }

        int shieldElem = resolveTargetElementalShield(target);
        if (shieldElem > 0 && GearProgressionEngine.isProgressableWeapon(held)) {
            boolean radiant = ActiveStatusEngine.has(shooter, StatusType.RADIANT, now)
                    || shooter.getPersistentData().getLong("aa_radiant_until") > now;
            boolean lamentRev = "the_lament".equals(weaponId) && shooter.getPersistentData().getLong("aa_lament_rev_until") > now;
            boolean bypass = "arbalest".equals(weaponId) || lamentRev || radiant;

            if ("arbalest".equals(weaponId)) {
                dmg *= 2.0f;
                triggerElementalShieldBreak(shooter, held, target, shieldElem, true, now);
            } else if (wepElem == shieldElem) {
                dmg *= 2.0f;
                if (ArmorEffects.hasSetPieces(shooter, ArmorPiece.Suit.RESONANT_WITNESS, 2)) {
                    dmg *= 1.15f;
                }
                triggerElementalShieldBreak(shooter, held, target, shieldElem, true, now);
            } else if (!bypass && wepElem != 0) {
                dmg *= 0.5f;
            } else if (bypass) {
                triggerElementalShieldBreak(shooter, held, target, shieldElem, false, now);
            }
        }

        if (held.getItem() instanceof DestinyMeleeWeaponItem dm) {
            dmg = handleDestinyMeleeHit(shooter, held, dm, target, dmg, now);
        }

        if (held.getItem() instanceof DestinyGunItem || held.getItem() instanceof TennoGunItem) {
            target.getPersistentData().putLong("aa_firearm_stagger_until", now + 60L);
            target.getPersistentData().putUUID("aa_firearm_stagger_by", shooter.getUUID());
            siphonBinderCooldowns(shooter, 8);
        }

        event.setNewDamage(dmg);
    }

    private static void triggerElementalShieldBreak(ServerPlayer shooter, ItemStack weapon,
                                                    LivingEntity target, int shieldElem,
                                                    boolean matchedExplosion, long now) {
        if (target.getHealth() - 8.0f > target.getMaxHealth() * 0.65f) return;
        target.getPersistentData().putLong("aa_elem_shield_broken_until", now + 240L);
        if (!(shooter.level() instanceof ServerLevel sl)) return;

        Vec3 c = target.getBoundingBox().getCenter();
        if (matchedExplosion) {
            EffectProfile fx = switch (shieldElem) {
                case 1 -> EffectProfile.SOLAR;
                case 2 -> EffectProfile.ARC;
                case 3 -> EffectProfile.VOID;
                default -> EffectProfile.STASIS;
            };
            VoxelEffects.emit(sl, VoxelCue.Kind.BURST, fx, c, c, 2.2f);
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 2), shooter);
            ServerBallisticsEngine.triggerAoE(sl, shooter, c.x, c.y, c.z, 3.2, 6.5f, shieldElem);

            if (ArmorEffects.hasSetPieces(shooter, ArmorPiece.Suit.KNIGHT_ERRANT, 3)) {
                CleanroomGunProfile prof = CleanroomProfileResolver.resolve(weapon, shooter);
                if (prof != null) {
                    int bonus = Math.max(1, Math.round(prof.magazineCapacity() * 0.20f));
                    GunStateAccess.updateHeld(shooter, weapon, p -> p.withMagazine(Math.min(prof.magazineCapacity(), p.magazineAmmo() + bonus), true));
                }
                shooter.getPersistentData().putLong("aa_breakers_resupply_until", now + 160L);
            }
        }

        if ("arbalest".equals(WeaponTierClassifier.itemId(weapon)) && GearProgressionEngine.isRank20Awakened(shooter, weapon)) {
            CleanroomGunProfile prof = CleanroomProfileResolver.resolve(weapon, shooter);
            if (prof != null) {
                GunStateAccess.updateHeld(shooter, weapon, p -> p.withMagazine(prof.magazineCapacity(), true));
            }
            target.getPersistentData().putLong("aa_disruption_break_until", now + 120L);
        }

        if (ArmorEffects.hasSetPieces(shooter, ArmorPiece.Suit.RULL, 2) && shooter.getRandom().nextFloat() < 0.35f) {
            Item brick = shooter.getRandom().nextBoolean()
                    ? (Item) ModRegistries.SPECIAL_AMMO.get()
                    : com.jax.destiny2mc.cleanroom.component.CleanroomRegistries.HEAVY_AMMO_ITEM.get();
            sl.addFreshEntity(new ItemEntity(sl, c.x, c.y + 0.25, c.z, new ItemStack(brick, 1)));
        }
    }

    private static float handleDestinyMeleeHit(ServerPlayer shooter, ItemStack held, DestinyMeleeWeaponItem dm,
                                               LivingEntity target, float dmg, long now) {
        ServerLevel sl = shooter.serverLevel();
        Vec3 c = target.getBoundingBox().getCenter();
        boolean heavySlam = shooter.isShiftKeyDown() || (!shooter.onGround() && shooter.fallDistance > 0.3f);

        switch (dm.meleeSpec) {
            case ETHERIC_ARC_SPEAR -> {
                ElementalPrimerEngine.applyStatus(shooter, target, ElementalPrimerEngine.StatusVerb.JOLT, 80);
                if (heavySlam) {
                    dmg *= 1.35f;
                    VoxelEffects.emit(sl, VoxelCue.Kind.RING, EffectProfile.ARC, c, c, 2.8f);
                    ServerBallisticsEngine.triggerAoE(sl, shooter, c.x, c.y, c.z, 3.5, 6.0f, 2);
                }
            }
            case DREADFANG -> {
                String fac = FactionEnemies.factionOf(target);
                if ("taken".equals(fac) || "dread".equals(fac)) dmg *= 1.35f;
                ElementalPrimerEngine.applyStatus(shooter, target, ElementalPrimerEngine.StatusVerb.WEAKEN, 80);
            }
            case THE_LAMENT -> {
                boolean revved = shooter.getPersistentData().getLong("aa_lament_rev_until") > now;
                if (revved) {
                    int wail = (now - shooter.getPersistentData().getLong("aa_wail_last") <= 80L)
                            ? Math.min(9, shooter.getPersistentData().getInt("aa_wail_stacks") + 1) : 1;
                    shooter.getPersistentData().putInt("aa_wail_stacks", wail);
                    shooter.getPersistentData().putLong("aa_wail_last", now);
                    ActiveStatusEngine.apply(shooter, shooter, StatusType.BANSHEES_WAIL, wail, 80);
                    if (GearProgressionEngine.isRank20Awakened(shooter, held)) {
                        dmg *= (1.0f + 0.08f * wail);
                        shooter.heal(2.0f);
                    } else {
                        dmg *= 1.20f;
                        shooter.heal(1.0f);
                    }
                    VoxelEffects.emit(sl, VoxelCue.Kind.BURST, EffectProfile.SOLAR, c, c, 1.2f);
                }
            }
            case YOUNG_WOLFS_HOWL -> {
                if (heavySlam) {
                    dmg *= 1.30f;
                    FrontierHazard.spawn(sl, shooter, target.position(), 3.2f, 100, 2.5f, 1, 0);
                    VoxelEffects.emit(sl, VoxelCue.Kind.RING, EffectProfile.SOLAR, c, c, 3.2f);
                    if (GearProgressionEngine.isRank20Awakened(shooter, held)) {
                        for (LivingEntity near : sl.getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(4.5),
                                e -> e != shooter && e.isAlive() && CombatRules.canDamage(shooter, e))) {
                            near.getPersistentData().putLong("aa_howl_weaken_until", now + 160L);
                            ElementalPrimerEngine.applyStatus(shooter, near, ElementalPrimerEngine.StatusVerb.SCORCH, 120);
                        }
                    }
                    spawnSivaNaniteSwarm(sl, shooter, target, c, 3);
                }
            }
        }
        GearProgressionEngine.awardCombatXp(shooter, held, target, heavySlam, false);
        return dmg;
    }

    @SubscribeEvent
    public static void onPlayerQuickMelee(AttackEntityEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.level().isClientSide()) return;
        if (!(event.getTarget() instanceof LivingEntity target) || !target.isAlive()) return;
        ServerLevel sl = player.serverLevel();
        long now = sl.getGameTime();
        ItemStack held = player.getMainHandItem();
        String weaponId = WeaponTierClassifier.itemId(held);

        if (target.getPersistentData().getLong("aa_firearm_stagger_until") >= now
                && player.getUUID().equals(target.getPersistentData().hasUUID("aa_firearm_stagger_by")
                ? target.getPersistentData().getUUID("aa_firearm_stagger_by") : null)) {
            target.getPersistentData().remove("aa_firearm_stagger_until");
            siphonBinderCooldowns(player, 80);
            Item dropItem = player.getRandom().nextBoolean()
                    ? ProgressionItems.item(ProgressionItems.VOID_TRACE)
                    : ProgressionItems.item(ProgressionItems.ENERGY_ORB);
            sl.addFreshEntity(new ItemEntity(sl, target.getX(), target.getY() + 0.4, target.getZ(), new ItemStack(dropItem, 1)));
            VoxelEffects.emit(sl, VoxelCue.Kind.BURST, EffectProfile.VOID, target.getBoundingBox().getCenter(), target.getBoundingBox().getCenter(), 1.3f);
        }

        if ("skana".equals(weaponId)) {
            float traceChance = 0.25f + (ArmorEffects.hasSetPieces(player, ArmorPiece.Suit.OUTRIDER, 2) ? 0.25f : 0.0f);
            if (player.getRandom().nextFloat() < traceChance) {
                sl.addFreshEntity(new ItemEntity(sl, target.getX(), target.getY() + 0.35, target.getZ(),
                        new ItemStack(ProgressionItems.item(ProgressionItems.VOID_TRACE), 1)));
            }
            ElementalPrimerEngine.applyStatus(player, target, ElementalPrimerEngine.StatusVerb.SLASH, 80);
        }

        if ("mk1_bo".equals(weaponId)) {
            for (LivingEntity near : sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(3.4),
                    e -> e != player && e.isAlive() && CombatRules.canDamage(player, e))) {
                near.knockback(0.95, player.getX() - near.getX(), player.getZ() - near.getZ());
                ElementalPrimerEngine.applyStatus(player, near, ElementalPrimerEngine.StatusVerb.IMPACT, 60);
            }
        }

        if ("stropha".equals(weaponId)) {
            Vec3 eye = player.getEyePosition();
            Vec3 look = player.getLookAngle().normalize();
            VoxelEffects.emit(sl, VoxelCue.Kind.RING, EffectProfile.ARC, eye.add(look.scale(2.2)), eye.add(look.scale(2.2)), 2.0f);
            for (LivingEntity cone : sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(6.0),
                    e -> e != player && e.isAlive() && CombatRules.canDamage(player, e)
                            && e.getBoundingBox().getCenter().subtract(eye).normalize().dot(look) > 0.45)) {
                cone.hurt(player.damageSources().playerAttack(player), 6.5f);
                ElementalPrimerEngine.applyStatus(player, cone, ElementalPrimerEngine.StatusVerb.ELECTRICITY, 80);
            }
        }

        if ("plague_kripath".equals(weaponId) && (player.isShiftKeyDown() || ParkourData.stateOf(player) == ParkourState.SLIDE)) {
            Vec3 pos = target.getBoundingBox().getCenter();
            VoxelEffects.emit(sl, VoxelCue.Kind.RING, EffectProfile.STRAND, pos, pos, 3.0f);
            for (LivingEntity near : sl.getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(4.2),
                    e -> e != player && e.isAlive() && CombatRules.canDamage(player, e))) {
                ElementalPrimerEngine.applyStatus(player, near, ElementalPrimerEngine.StatusVerb.VIRAL, 140);
            }
            spawnSivaNaniteSwarm(sl, player, target, pos, 3);
        }

        if ("xoris".equals(weaponId)) {
            int combo = Math.min(12, player.getPersistentData().getInt("aa_xoris_combo") + 1);
            player.getPersistentData().putInt("aa_xoris_combo", combo);
            if (player.isShiftKeyDown() && combo >= 4 && GearProgressionEngine.isRank20Awakened(player, held)) {
                player.getPersistentData().putInt("aa_xoris_combo", 0);
                Vec3 pos = target.getBoundingBox().getCenter();
                VoxelEffects.emit(sl, VoxelCue.Kind.BURST, EffectProfile.VOID, pos, pos, 5.0f);
                ServerBallisticsEngine.playSound(sl, pos.x, pos.y, pos.z, "entity.warden.sonic_boom", 0.8f, 1.35f);
                for (LivingEntity near : sl.getEntitiesOfClass(LivingEntity.class, new AABB(pos, pos).inflate(10.0),
                        e -> e != player && e.isAlive() && CombatRules.canDamage(player, e))) {
                    near.getPersistentData().putLong("aa_elem_shield_broken_until", now + 300L);
                    near.getPersistentData().putFloat("CorpusShield", 0.0f);
                    near.hurt(player.damageSources().indirectMagic(player, player), 14.0f);
                    ElementalPrimerEngine.applyStatus(player, near, ElementalPrimerEngine.StatusVerb.ELECTRICITY, 120);
                }
            }
        }

        if ("monte_carlo".equals(weaponId)) {
            BinderState.refreshMeleeIfChance(player, GearProgressionEngine.isRank20Awakened(player, held) ? 0.50f : 0.20f);
        }
        if ("crimson".equals(weaponId)) {
            ElementalPrimerEngine.applyStatus(player, target, ElementalPrimerEngine.StatusVerb.SLASH, 100);
        }
        if (ArmorEffects.isWearingExotic(player, ArmorPiece.NECROTIC_GRIP)) {
            ElementalPrimerEngine.applyStatus(player, target, ElementalPrimerEngine.StatusVerb.NECROTIC, 140);
            ElementalPrimerEngine.applyStatus(player, target, ElementalPrimerEngine.StatusVerb.TOXIN, 140);
        }
    }

    public static void spawnSivaNaniteSwarm(ServerLevel level, ServerPlayer shooter, LivingEntity originVictim,
                                            Vec3 originPos, int baseCount) {
        int count = baseCount + (ArmorEffects.hasSetPieces(shooter, ArmorPiece.Suit.COSMOCLAST, 3) ? 2 : 0);
        boolean applyViral = ArmorEffects.hasSetPieces(shooter, ArmorPiece.Suit.COSMOCLAST, 3);
        long now = level.getGameTime();

        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, new AABB(originPos, originPos).inflate(9.0),
                e -> e != shooter && e.isAlive() && CombatRules.canDamage(shooter, e));
        targets.sort(Comparator.comparingDouble(e -> e.distanceToSqr(originPos)));

        for (int i = 0; i < count; i++) {
            LivingEntity seek = targets.isEmpty() ? null : targets.get(i % targets.size());
            Vec3 dir = seek != null
                    ? seek.getBoundingBox().getCenter().subtract(originPos).normalize()
                    : new Vec3(Math.cos(i * 2.1), 0.35, Math.sin(i * 2.1)).normalize();
            var bolt = FrontierProjectile.launch(level, shooter, originPos.add(0, 0.25, 0), dir, 0.88f, 3.6f, 1, 8, 0);
            if (seek != null) {
                bolt.target(seek);
                seek.getPersistentData().putInt("aa_siva_nanites", Math.min(6, seek.getPersistentData().getInt("aa_siva_nanites") + 1));
                seek.getPersistentData().putLong("aa_siva_until", now + 120L);
                if (applyViral) {
                    ElementalPrimerEngine.applyStatus(shooter, seek, ElementalPrimerEngine.StatusVerb.VIRAL, 120);
                }
            }
            com.jax.destiny2mc.ageless.WeaponVisuals.projectile(bolt, "nanite");
        }
    }

    public static void triggerAimGlidePrecisionHover(ServerPlayer shooter) {
        ParkourState ps = ParkourData.stateOf(shooter);
        if (!shooter.onGround() && (ps == ParkourState.AIM_GLIDE || shooter.getDeltaMovement().y < -0.02)) {
            long now = shooter.level().getGameTime();
            shooter.getPersistentData().putLong("aa_aimglide_hover_until", now + 50L);
        }
    }

    @SubscribeEvent
    public static void onPlayerTickHoverAndHolster(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.isAlive()) return;
        long now = player.level().getGameTime();

        if (player.getPersistentData().getLong("aa_aimglide_hover_until") > now && !player.onGround()) {
            Vec3 v = player.getDeltaMovement();
            if (v.y < 0.0) {
                player.setDeltaMovement(v.x * 0.92, 0.0, v.z * 0.92);
                player.hurtMarked = true;
                player.fallDistance = 0.0f;
            }
        }

        if (player.tickCount % 10 == 0) {
            ItemStack main = player.getMainHandItem();
            for (int i = 0; i < 9; i++) {
                ItemStack slot = player.getInventory().getItem(i);
                if (slot == main || slot.isEmpty()) continue;
                if ("witherhoard".equals(WeaponTierClassifier.itemId(slot))
                        && GearProgressionEngine.isRank20Awakened(player, slot)) {
                    CleanroomGunProfile prof = CleanroomProfileResolver.resolve(slot, player);
                    if (prof != null && GunStateAccess.getOrInit(slot, player).magazineAmmo() <= 0) {
                        player.getInventory().setItem(i, GunStateAccess.copyUpdated(slot, player, p -> p.withMagazine(1, true)));
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void onCombatDeathHooks(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel sl)) return;
        if (!(event.getSource().getEntity() instanceof ServerPlayer killer)) return;
        long now = sl.getGameTime();
        ItemStack held = killer.getMainHandItem();

        if (held.getItem() instanceof TennoMeleeItem || held.getItem() instanceof DestinyMeleeWeaponItem) {
            GearProgressionEngine.awardCombatXp(killer, held, victim, false, true);
        }

        String wid = WeaponTierClassifier.itemId(held);
        boolean weaponOfSorrow = "thorn".equals(wid) || "osteo_striga".equals(wid) || "necrochasm".equals(wid)
                || "torid".equals(wid) || "bubonico".equals(wid);
        boolean wasPoisoned = victim.hasEffect(MobEffects.POISON) || victim.hasEffect(MobEffects.WITHER)
                || ElementalPrimerEngine.hasStatus(victim, ElementalPrimerEngine.StatusVerb.NECROTIC, now);
        if (ArmorEffects.isWearingAwakenedExotic(killer, ArmorPiece.NECROTIC_GRIP) && (wasPoisoned || weaponOfSorrow)) {
            Vec3 pos = victim.getBoundingBox().getCenter();
            VoxelEffects.emit(sl, VoxelCue.Kind.CLOUD, EffectProfile.SOULFIRE, pos, pos, 3.0f);
            for (LivingEntity near : sl.getEntitiesOfClass(LivingEntity.class, new AABB(pos, pos).inflate(6.0),
                    e -> e != killer && e != victim && e.isAlive() && CombatRules.canDamage(killer, e))) {
                ElementalPrimerEngine.applyStatus(killer, near, ElementalPrimerEngine.StatusVerb.NECROTIC, 140);
            }
        }
    }

    public static void siphonBinderCooldowns(ServerPlayer player, int deltaTicks) {
        if (player == null || deltaTicks <= 0) return;
        CompoundTag pdata = player.getPersistentData();
        if (!pdata.contains("AgelessEnergyBinder", Tag.TAG_COMPOUND)) return;
        CompoundTag ledger = pdata.getCompound("AgelessEnergyBinder");
        if (!ledger.contains("ReadyAt", Tag.TAG_COMPOUND)) return;
        CompoundTag clocks = ledger.getCompound("ReadyAt");
        long now = player.serverLevel().getServer().overworld().getGameTime();
        boolean changed = false;
        for (String abilityId : clocks.getAllKeys()) {
            long ready = clocks.getLong(abilityId);
            if (ready > now) {
                clocks.putLong(abilityId, Math.max(now, ready - deltaTicks));
                changed = true;
            }
        }
        if (changed) {
            BinderState.syncPlayer(player);
        }
    }

    public static void refundSpecificAbilityFraction(ServerPlayer player, String abilityId, float fraction) {
        var ab = BinderCatalog.get(abilityId);
        if (ab == null || ab.cooldownTicks() <= 0) return;
        int refund = Math.max(10, Math.round(ab.cooldownTicks() * fraction));
        siphonBinderCooldowns(player, refund);
    }

    public static void consumeVoidTraceOrOrb(ServerPlayer player, boolean isVoidTrace) {
        long now = player.level().getGameTime();
        siphonBinderCooldowns(player, isVoidTrace ? 80 : 120);
        BinderState.addSuperEnergy(player, isVoidTrace ? 45 : 150);
        player.getPersistentData().putLong("aa_khvostov_orb_until", now + 240L);

        if (!isVoidTrace) {
            if (BinderState.hasPassive(player, "thread_of_warding")) {
                ActiveStatusEngine.apply(player, player, StatusType.WOVEN_MAIL, 1, 140);
            }
            // Grant Explosive Light (perk 429) stacks across hotbar Destiny guns
            for (int i = 0; i < 9; i++) {
                ItemStack st = player.getInventory().getItem(i);
                if (st.getItem() instanceof DestinyGunItem dg && WeaponPerkRegistry.hasActivePerkAnywhere(st, dg.spec, 429)) {
                    int next = Math.min(6, GunDataHelper.getInt(st, "d2_explight_stk", 0) + 1);
                    GunDataHelper.setInt(st, "d2_explight_stk", next);
                }
            }
        }

        if (isVoidTrace && ArmorEffects.isWearingAwakenedExotic(player, ArmorPiece.GAUSS_REDLINE_PLATING)
                && player.level() instanceof ServerLevel sl) {
            VoxelEffects.emit(sl, VoxelCue.Kind.RING, EffectProfile.ARC, player.position().add(0, 0.5, 0), player.position().add(0, 0.5, 0), 3.5f);
            for (ServerPlayer ally : sl.getEntitiesOfClass(ServerPlayer.class, player.getBoundingBox().inflate(10.0),
                    a -> a != player && a.isAlive() && !a.isSpectator())) {
                siphonBinderCooldowns(ally, 60);
                BinderState.addSuperEnergy(ally, 35);
            }
        }
        ServerBallisticsEngine.playSound(player.level(), player.getX(), player.getY(), player.getZ(),
                "block.amethyst_cluster.place", 0.75f, 1.6f);
    }
}
