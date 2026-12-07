package com.jax.destiny2mc.tenno.mods;

import com.jax.destiny2mc.progression.GearProgressionEngine;
import com.jax.destiny2mc.tenno.TennoGunItem;
import com.jax.destiny2mc.tenno.melee.TennoMeleeItem;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/**
 * Ordered Warframe weapon mod sockets and capacity validation.
 */
public final class WeaponMods {
    private static final String KEY = "ageless_weapon_mods";
    private WeaponMods() {}

    private static boolean isWeapon(ItemStack stack) {
        return stack != null && !stack.isEmpty()
            && (stack.getItem() instanceof TennoGunItem || stack.getItem() instanceof TennoMeleeItem);
    }

    public static List<WeaponMod> installed(ItemStack stack) {
        if (!isWeapon(stack)) return List.of();
        var data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        if (!data.contains(KEY)) return List.of();
        var result = new LinkedHashSet<WeaponMod>();
        for (Tag entry : data.copyTag().getList(KEY, Tag.TAG_STRING)) {
            var mod = WeaponMod.byId(entry.getAsString());
            if (mod != null && mod.fits(stack)) result.add(mod);
        }
        return List.copyOf(result);
    }

    public static boolean install(Player player, ItemStack stack, WeaponMod mod) {
        if (!(player instanceof ServerPlayer sp) || mod == null || !mod.fits(stack)
                || ModCollection.rank(player, mod.id()) < 0 || installed(stack).contains(mod)) return false;
        if (!sp.isCreative() && !GearProgressionEngine.canFitWarframeMod(player, stack, mod)) {
            int cap = GearProgressionEngine.effectiveWarframeModCapacity(player, stack);
            int cur = GearProgressionEngine.currentTotalModDrain(player, stack);
            sp.displayClientMessage(Component.literal(
                    "Insufficient Mod Capacity (" + cur + "/" + cap + "): level weapon, install Catalyst, or apply Forma Polarity.")
                    .withStyle(ChatFormatting.RED), true);
            return false;
        }
        ItemStack copy = stack.copy();
        CustomData.update(DataComponents.CUSTOM_DATA, copy, root -> {
            ListTag ids = root.getList(KEY, Tag.TAG_STRING);
            ids.add(StringTag.valueOf(mod.id()));
            root.put(KEY, ids);
        });
        stack.applyComponents(copy.getComponentsPatch());
        return true;
    }

    public static boolean remove(ItemStack stack, WeaponMod mod) {
        if (mod == null || !installed(stack).contains(mod)) return false;
        ItemStack copy = stack.copy();
        CustomData.update(DataComponents.CUSTOM_DATA, copy, root -> {
            var ids = root.getList(KEY, Tag.TAG_STRING);
            ids.removeIf(id -> mod.id().equals(id.getAsString()));
            if (ids.isEmpty()) root.remove(KEY);
        });
        stack.applyComponents(copy.getComponentsPatch());
        return true;
    }

    public static Map<ModStat, Double> bonuses(Player wielder, ItemStack stack) {
        if (wielder == null) return Map.of();
        var cards = installed(stack);
        if (cards.isEmpty()) return Map.of();
        var active = new EnumMap<ModStat, Double>(ModStat.class);
        var elementOrder = new ArrayList<ModStat>();
        var rawElements = new EnumMap<ModStat, Double>(ModStat.class);
        int cap = GearProgressionEngine.effectiveWarframeModCapacity(wielder, stack);
        int runningDrain = 0;
        for (int idx = 0; idx < cards.size() && idx < 8; idx++) {
            var card = cards.get(idx);
            int rank = ModCollection.rank(wielder, card.id());
            if (rank < 0) continue;
            int drain = GearProgressionEngine.computeModDrainForSlot(wielder, stack, card, idx);
            if (!wielder.isCreative() && runningDrain + drain > cap) {
                continue;
            }
            runningDrain += drain;
            for (var step : card.steps()) {
                double val = card.value(step, rank);
                if (step.stat().isBaseElement()) {
                    if (!rawElements.containsKey(step.stat())) elementOrder.add(step.stat());
                    rawElements.merge(step.stat(), val, Double::sum);
                } else {
                    active.merge(step.stat(), val, Double::sum);
                }
            }
        }
        for (int i = 0; i < elementOrder.size(); i += 2) {
            ModStat first = elementOrder.get(i);
            if (i + 1 < elementOrder.size()) {
                ModStat second = elementOrder.get(i + 1);
                ModStat combined = ModStat.combine(first, second);
                active.merge(combined, rawElements.get(first) + rawElements.get(second), Double::sum);
            } else {
                active.merge(first, rawElements.get(first), Double::sum);
            }
        }
        return Map.copyOf(active);
    }

    public static double bonus(Player wielder, ItemStack stack, ModStat stat) {
        return bonuses(wielder, stack).getOrDefault(stat, 0d);
    }

    public static String elementalSummary(Player wielder, ItemStack stack) {
        var active = bonuses(wielder, stack);
        if (active.isEmpty()) return "";
        return active.entrySet().stream()
            .filter(e -> e.getKey().isElemental() && e.getValue() > 0)
            .map(e -> e.getKey().label() + " +" + Math.round(e.getValue() * 100) + "%")
            .collect(Collectors.joining("  ·  "));
    }

    public static Map<WeaponMod, Integer> activeModRanks(Player wielder, ItemStack stack) {
        if (wielder == null || stack == null || stack.isEmpty()) return Map.of();
        var cards = installed(stack);
        if (cards.isEmpty()) return Map.of();
        var out = new EnumMap<WeaponMod, Integer>(WeaponMod.class);
        int cap = GearProgressionEngine.effectiveWarframeModCapacity(wielder, stack);
        int runningDrain = 0;
        for (int idx = 0; idx < cards.size() && idx < 8; idx++) {
            var card = cards.get(idx);
            int rank = ModCollection.rank(wielder, card.id());
            if (rank < 0) continue;
            int drain = GearProgressionEngine.computeModDrainForSlot(wielder, stack, card, idx);
            if (!wielder.isCreative() && runningDrain + drain > cap) continue;
            runningDrain += drain;
            out.put(card, rank);
        }
        return Map.copyOf(out);
    }

    public static void triggerExoticGunMods(
            ServerPlayer owner, ItemStack stack, net.minecraft.world.entity.LivingEntity victim,
            net.minecraft.world.phys.Vec3 hitPos, float dealtDamage, boolean headshot, boolean killed
    ) {
        if (owner == null || victim == null || !(owner.level() instanceof net.minecraft.server.level.ServerLevel level)) return;
        Map<WeaponMod, Integer> active = activeModRanks(owner, stack);
        if (active.isEmpty()) return;
        long now = level.getGameTime();

        for (var entry : active.entrySet()) {
            WeaponMod mod = entry.getKey();
            int rank = entry.getValue();
            switch (mod) {
                case NANITE_SWARM -> {
                    int crits = headshot ? (com.jax.destiny2mc.weapon.GunDataHelper.getInt(stack, "wf_siva_c", 0) + 1) : 0;
                    if ((headshot && killed) || crits >= 4) {
                        com.jax.destiny2mc.weapon.GunDataHelper.setInt(stack, "wf_siva_c", 0);
                        com.jax.destiny2mc.progression.VoidBoundCombatEngine.spawnSivaNaniteSwarm(level, owner, victim, hitPos, 2 + rank / 2);
                    } else {
                        com.jax.destiny2mc.weapon.GunDataHelper.setInt(stack, "wf_siva_c", crits);
                    }
                }
                case SUN_BLAST -> {
                    com.jax.destiny2mc.status.ActiveStatusEngine.apply(owner, victim, com.jax.destiny2mc.status.StatusType.SCORCH, 20 + rank * 4, 120);
                    if (killed) {
                        com.jax.destiny2mc.ageless.fx.VoxelEffects.emit(level, com.jax.destiny2mc.ageless.fx.VoxelCue.Kind.BURST,
                                com.jax.destiny2mc.ageless.fx.EffectProfile.SOLAR, hitPos, hitPos, 3.8f);
                        float blast = 7.5f + rank * 1.1f;
                        for (var near : level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class,
                                new net.minecraft.world.phys.AABB(hitPos, hitPos).inflate(4.2),
                                e -> e != owner && e != victim && e.isAlive() && com.jax.destiny2mc.frontier.CombatRules.canDamage(owner, e))) {
                            near.invulnerableTime = 0;
                            near.hurt(owner.damageSources().playerAttack(owner), blast);
                            com.jax.destiny2mc.status.ActiveStatusEngine.apply(owner, near, com.jax.destiny2mc.status.StatusType.SCORCH, 35, 120);
                        }
                    }
                }
                case GRAVITON_COSMOLOGY -> {
                    if (headshot) {
                        com.jax.destiny2mc.status.ActiveStatusEngine.apply(owner, victim, com.jax.destiny2mc.status.StatusType.VOLATILE, 1, 120);
                    }
                    if (killed) {
                        com.jax.destiny2mc.ageless.fx.VoxelEffects.emit(level, com.jax.destiny2mc.ageless.fx.VoxelCue.Kind.RING,
                                com.jax.destiny2mc.ageless.fx.EffectProfile.VOID, hitPos, hitPos, 4.0f);
                        for (int s = 0; s < 2; s++) {
                            var start = hitPos.add((s == 0 ? 0.25 : -0.25), 0.35, 0);
                            var dir = new net.minecraft.world.phys.Vec3(owner.getRandom().nextDouble() - 0.5, 0.45, owner.getRandom().nextDouble() - 0.5).normalize();
                            var p = com.jax.destiny2mc.frontier.FrontierProjectile.launch(level, owner, start, dir, 0.72f, 5.5f + rank * 0.8f, 3, 8, 1.4f);
                            level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class,
                                    new net.minecraft.world.phys.AABB(start, start).inflate(8.5),
                                    e -> e != owner && e != victim && e.isAlive() && com.jax.destiny2mc.frontier.CombatRules.canDamage(owner, e))
                                    .stream().findFirst().ifPresent(p::target);
                        }
                    }
                }
                case CURSED_THRALL_CORE -> {
                    com.jax.destiny2mc.status.ActiveStatusEngine.apply(owner, victim, com.jax.destiny2mc.status.StatusType.TOXIN, 1, 100);
                    if (killed && (headshot || com.jax.destiny2mc.status.ActiveStatusEngine.has(victim, com.jax.destiny2mc.status.StatusType.TOXIN, now))) {
                        com.jax.destiny2mc.ageless.fx.VoxelEffects.emit(level, com.jax.destiny2mc.ageless.fx.VoxelCue.Kind.BURST,
                                com.jax.destiny2mc.ageless.fx.EffectProfile.SOULFIRE, hitPos, hitPos, 4.4f);
                        float thrallDmg = 9.5f + rank * 1.2f;
                        for (var near : level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class,
                                new net.minecraft.world.phys.AABB(hitPos, hitPos).inflate(4.8),
                                e -> e != owner && e != victim && e.isAlive() && com.jax.destiny2mc.frontier.CombatRules.canDamage(owner, e))) {
                            near.invulnerableTime = 0;
                            near.hurt(owner.damageSources().playerAttack(owner), thrallDmg);
                            com.jax.destiny2mc.status.ActiveStatusEngine.apply(owner, near, com.jax.destiny2mc.status.StatusType.TOXIN, 2, 120);
                            com.jax.destiny2mc.status.ActiveStatusEngine.apply(owner, near, com.jax.destiny2mc.status.StatusType.NECROTIC, 2, 120);
                        }
                    }
                }
                case PARACAUSAL_HONED_EDGE -> {
                    if (headshot && victim.isAlive()) {
                        float bonus = dealtDamage * (0.28f + 0.04f * rank);
                        victim.invulnerableTime = 0;
                        victim.hurt(owner.damageSources().playerAttack(owner), bonus);
                        com.jax.destiny2mc.ageless.fx.VoxelEffects.emit(level, com.jax.destiny2mc.ageless.fx.VoxelCue.Kind.BURST,
                                com.jax.destiny2mc.ageless.fx.EffectProfile.RESONANCE, hitPos, hitPos, 1.5f);
                    }
                }
                case STORMBRINGER_CLOUD -> {
                    int cs = headshot ? ((com.jax.destiny2mc.weapon.GunDataHelper.getLong(stack, "wf_cs_exp") <= now ? 0
                            : com.jax.destiny2mc.weapon.GunDataHelper.getInt(stack, "wf_cs_cnt", 0)) + 1) : 0;
                    if (headshot) com.jax.destiny2mc.weapon.GunDataHelper.setLong(stack, "wf_cs_exp", now + 60L);
                    if ((headshot && killed) || cs >= 3) {
                        com.jax.destiny2mc.weapon.GunDataHelper.setInt(stack, "wf_cs_cnt", 0);
                        com.jax.destiny2mc.ageless.fx.VoxelEffects.abilityEffect(level, owner,
                                com.jax.destiny2mc.ageless.fx.GunFxArchetype.ABILITY_ARC_METEOR,
                                com.jax.destiny2mc.ageless.fx.EffectProfile.ARC, victim.position(), hitPos, 3.8f, 1.25f, 0);
                        float arcDmg = 8.5f + rank * 1.1f;
                        for (var near : level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class,
                                new net.minecraft.world.phys.AABB(hitPos, hitPos).inflate(4.5),
                                e -> e != owner && e.isAlive() && com.jax.destiny2mc.frontier.CombatRules.canDamage(owner, e))) {
                            near.invulnerableTime = 0;
                            near.hurt(owner.damageSources().playerAttack(owner), arcDmg);
                            com.jax.destiny2mc.status.ActiveStatusEngine.apply(owner, near, com.jax.destiny2mc.status.StatusType.JOLT, 1, 120);
                        }
                    } else {
                        com.jax.destiny2mc.weapon.GunDataHelper.setInt(stack, "wf_cs_cnt", cs);
                    }
                }
                case SPLIT_DECISION -> {
                    long lastTick = com.jax.destiny2mc.weapon.GunDataHelper.getLong(stack, "wf_sd_tick");
                    if (lastTick != now) {
                        com.jax.destiny2mc.weapon.GunDataHelper.setLong(stack, "wf_sd_tick", now);
                        int alt = com.jax.destiny2mc.weapon.GunDataHelper.getInt(stack, "wf_sd_alt", 0);
                        com.jax.destiny2mc.weapon.GunDataHelper.setInt(stack, "wf_sd_alt", alt ^ 1);
                        if (alt == 0) {
                            com.jax.destiny2mc.status.ActiveStatusEngine.apply(owner, victim, com.jax.destiny2mc.status.StatusType.STASIS_FREEZE, 1, 100);
                            com.jax.destiny2mc.ageless.fx.VoxelEffects.emit(level, com.jax.destiny2mc.ageless.fx.VoxelCue.Kind.BURST,
                                    com.jax.destiny2mc.ageless.fx.EffectProfile.STASIS, hitPos, hitPos, 2.6f);
                        } else {
                            com.jax.destiny2mc.status.ActiveStatusEngine.apply(owner, victim, com.jax.destiny2mc.status.StatusType.SCORCH, 100, 100);
                        }
                    }
                }
                case REPULSOR_FORCE -> {
                    victim.knockback(1.25, owner.getX() - victim.getX(), owner.getZ() - victim.getZ());
                    com.jax.destiny2mc.status.ActiveStatusEngine.apply(owner, victim, com.jax.destiny2mc.status.StatusType.SUPPRESS, 1, 100);
                    com.jax.destiny2mc.status.ActiveStatusEngine.apply(owner, victim, com.jax.destiny2mc.status.StatusType.WEAKEN, 2, 120);
                }
                case RELEASE_THE_WOLVES -> {
                    com.jax.destiny2mc.status.ActiveStatusEngine.apply(owner, victim, com.jax.destiny2mc.status.StatusType.SCORCH, 22 + rank * 3, 100);
                    com.jax.destiny2mc.status.ActiveStatusEngine.apply(owner, victim, com.jax.destiny2mc.status.StatusType.HEAT, 2, 100);
                    if (com.jax.destiny2mc.weapon.GunDataHelper.getLong(stack, "wf_rtw_exp") > now && victim.isAlive()) {
                        victim.invulnerableTime = 0;
                        victim.hurt(owner.damageSources().playerAttack(owner), dealtDamage * 0.25f);
                    }
                    if (killed) {
                        com.jax.destiny2mc.weapon.GunDataHelper.setLong(stack, "wf_rtw_exp", now + 120L);
                    }
                }
                case PRIMEVALS_TORMENT -> {
                    if (now >= com.jax.destiny2mc.weapon.GunDataHelper.getLong(stack, "wf_blight_cd")) {
                        com.jax.destiny2mc.weapon.GunDataHelper.setLong(stack, "wf_blight_cd", now + 50L);
                        com.jax.destiny2mc.frontier.FrontierHazard.spawn(level, owner, hitPos, 3.0f, 90, 2.5f + rank * 0.35f, 3, 0);
                        com.jax.destiny2mc.status.ActiveStatusEngine.apply(owner, victim, com.jax.destiny2mc.status.StatusType.WEAKEN, 1, 100);
                    }
                }
                case MEMENTO_CHAMBER -> {
                    int mm = com.jax.destiny2mc.weapon.GunDataHelper.getInt(stack, "wf_memento_rounds", 0);
                    if (mm > 0 && com.jax.destiny2mc.weapon.GunDataHelper.getLong(stack, "wf_mm_tick") != now) {
                        com.jax.destiny2mc.weapon.GunDataHelper.setLong(stack, "wf_mm_tick", now);
                        com.jax.destiny2mc.weapon.GunDataHelper.setInt(stack, "wf_memento_rounds", mm - 1);
                        if (victim.isAlive()) {
                            victim.invulnerableTime = 0;
                            victim.hurt(owner.damageSources().playerAttack(owner), dealtDamage * 0.30f);
                        }
                    }
                    if (killed) {
                        com.jax.destiny2mc.weapon.GunDataHelper.setInt(stack, "wf_memento_rounds", 6);
                        if (headshot) {
                            com.jax.destiny2mc.weapon.ServerBallisticsEngine.triggerAoE(level, owner, hitPos.x, hitPos.y, hitPos.z, 3.6, 8.0f + rank, 1);
                        }
                    }
                }
                case SOUL_DEVOURER -> {
                    com.jax.destiny2mc.status.ActiveStatusEngine.apply(owner, victim, com.jax.destiny2mc.status.StatusType.NECROTIC, 2, 120);
                    com.jax.destiny2mc.status.ActiveStatusEngine.apply(owner, victim, com.jax.destiny2mc.status.StatusType.TOXIN, 1, 100);
                    if (killed) {
                        com.jax.destiny2mc.cleanroom.component.GunStateAccess.updateHeld(owner, stack,
                                p -> p.withMagazine(Math.min(com.jax.destiny2mc.tenno.TennoGunStats.of(owner, stack).magazine(), p.magazineAmmo() + 3), true));
                    }
                }
                case FAN_FIRE_GOVERNOR -> {
                    int ff = (com.jax.destiny2mc.weapon.GunDataHelper.getLong(stack, "wf_ff_exp") <= now ? 0
                            : com.jax.destiny2mc.weapon.GunDataHelper.getInt(stack, "wf_ff_stk", 0)) + 1;
                    int clamped = Math.min(4, ff);
                    com.jax.destiny2mc.weapon.GunDataHelper.setInt(stack, "wf_ff_stk", clamped);
                    com.jax.destiny2mc.weapon.GunDataHelper.setLong(stack, "wf_ff_exp", now + 70L);
                    if (victim.isAlive() && clamped > 1) {
                        victim.invulnerableTime = 0;
                        victim.hurt(owner.damageSources().playerAttack(owner), dealtDamage * (0.07f * clamped));
                    }
                }
                default -> {}
            }
        }
    }

    public static void triggerExoticMeleeMods(
            ServerPlayer owner, ItemStack stack, net.minecraft.world.entity.LivingEntity victim,
            boolean heavy, int chainHits, float dealtDamage
    ) {
        if (owner == null || victim == null || !(owner.level() instanceof net.minecraft.server.level.ServerLevel level)) return;
        Map<WeaponMod, Integer> active = activeModRanks(owner, stack);
        if (active.isEmpty()) return;
        long now = level.getGameTime();
        var hitPos = victim.getBoundingBox().getCenter();

        for (var entry : active.entrySet()) {
            WeaponMod mod = entry.getKey();
            int rank = entry.getValue();
            switch (mod) {
                case BANSHEES_WAIL_CORE -> {
                    com.jax.destiny2mc.status.ActiveStatusEngine.apply(owner, owner, com.jax.destiny2mc.status.StatusType.BANSHEES_WAIL, 1, 120);
                    int wail = com.jax.destiny2mc.status.ActiveStatusEngine.stacks(owner, com.jax.destiny2mc.status.StatusType.BANSHEES_WAIL, now);
                    owner.heal(1.2f + 0.15f * rank);
                    if (heavy && wail > 0 && victim.isAlive()) {
                        victim.invulnerableTime = 0;
                        victim.hurt(level.damageSources().indirectMagic(owner, owner), dealtDamage * (0.06f * wail));
                        com.jax.destiny2mc.status.ActiveStatusEngine.remove(owner, com.jax.destiny2mc.status.StatusType.BANSHEES_WAIL);
                    }
                }
                case HOWLING_FLAMES_CORE -> {
                    if (heavy || chainHits % 3 == 0) {
                        com.jax.destiny2mc.ageless.fx.VoxelEffects.abilityEffect(level, owner,
                                com.jax.destiny2mc.ageless.fx.GunFxArchetype.ABILITY_HELLFIRE_BRIMSTONE,
                                com.jax.destiny2mc.ageless.fx.EffectProfile.SOLAR, victim.position(), hitPos, 3.6f, 1.25f, 0);
                        float flare = 7.0f + rank * 1.1f;
                        for (var near : level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class,
                                new net.minecraft.world.phys.AABB(hitPos, hitPos).inflate(4.2),
                                e -> e != owner && e.isAlive() && com.jax.destiny2mc.frontier.CombatRules.canDamage(owner, e))) {
                            near.invulnerableTime = 0;
                            near.hurt(owner.damageSources().playerAttack(owner), flare);
                            com.jax.destiny2mc.status.ActiveStatusEngine.apply(owner, near, com.jax.destiny2mc.status.StatusType.SCORCH, 55, 120);
                            com.jax.destiny2mc.status.ActiveStatusEngine.apply(owner, near, com.jax.destiny2mc.status.StatusType.WEAKEN, 1, 100);
                        }
                    } else {
                        com.jax.destiny2mc.status.ActiveStatusEngine.apply(owner, victim, com.jax.destiny2mc.status.StatusType.SCORCH, 25, 100);
                    }
                }
                case NECROTIC_GRASP_CORE -> {
                    com.jax.destiny2mc.status.ActiveStatusEngine.apply(owner, victim, com.jax.destiny2mc.status.StatusType.NECROTIC, 2, 140);
                    com.jax.destiny2mc.status.ActiveStatusEngine.apply(owner, victim, com.jax.destiny2mc.status.StatusType.TOXIN, 1 + rank / 3, 120);
                }
                default -> {}
            }
        }
    }
}
