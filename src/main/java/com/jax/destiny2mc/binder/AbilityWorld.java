package com.jax.destiny2mc.binder;

import com.jax.destiny2mc.armor.ArmorEffects;
import com.jax.destiny2mc.armor.ArmorPiece;
import com.jax.destiny2mc.progression.ProgressionItems;
import com.jax.destiny2mc.status.ActiveStatusEngine;
import com.jax.destiny2mc.status.StatusType;
import com.jax.destiny2mc.subclass.SubclassCombatEngine;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import static com.jax.destiny2mc.ageless.fx.VoxelCue.Kind;
import static com.jax.destiny2mc.binder.AbilityCombat.*;
import static com.jax.destiny2mc.binder.ActiveAbilities.Action;

/**
 * Server-authoritative projectile, seeker, Elemental Soul, turret, and field simulation for Destiny abilities.
 * Preserves exact Shot/Field/grenadeImpact/meleeImpact signatures and fields for Binder*FxMixin.
 */
@EventBusSubscriber(modid = "destiny2mc")
public final class AbilityWorld {
    private interface Task {
        boolean tick(ServerPlayer owner, Session world);
        UUID owner();
    }

    private static final class Session {
        final List<Task> tasks = new ArrayList<>();
        final List<Task> pending = new ArrayList<>();
        void add(Task task) { pending.add(task); }
    }

    private static final Map<ServerLevel, Session> WORLDS = new WeakHashMap<>();

    private static Session session(ServerPlayer p) {
        return WORLDS.computeIfAbsent(p.serverLevel(), k -> new Session());
    }

    static void throwShot(ServerPlayer p, Action a, Vec3 from, Vec3 aim, boolean grenade) {
        double speed = a == Action.NOVA_BOMB_CATACLYSM ? 0.58 : (grenade ? .95 : 1.25);
        Shot shot = new Shot(p.getUUID(), a, from, aim.scale(speed).add(0, grenade && a != Action.NOVA_BOMB_CATACLYSM ? .18 : .01, 0), grenade);
        if (a == Action.ARCANE_NEEDLE || a == Action.NOVA_BOMB_CATACLYSM || a == Action.WITHERING_BLADE) {
            var victim = near(p, from, 22).stream().filter(e -> center(e).subtract(from).normalize().dot(aim) > .72).findFirst();
            victim.ifPresent(e -> shot.seek = e.getUUID());
        }
        session(p).add(shot);
        burst(p, a.element(), from, a == Action.NOVA_BOMB_CATACLYSM ? 1.4f : .35f);
    }

    static void field(ServerPlayer p, Action a, Vec3 at, Vec3 facing, int ticks) {
        session(p).add(new Field(p.getUUID(), a, at, facing, ticks));
    }

    @SubscribeEvent
    public static void tick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        Session work = WORLDS.get(level);
        if (work == null) return;
        work.tasks.addAll(work.pending);
        work.pending.clear();
        work.tasks.removeIf(task -> {
            Entity found = level.getEntity(task.owner());
            return !(found instanceof ServerPlayer p) || !p.isAlive() || p.isSpectator() || !task.tick(p, work);
        });
        if (work.tasks.isEmpty() && work.pending.isEmpty()) WORLDS.remove(level);
    }

    private static final class Shot implements Task {
        final UUID caster;
        final Action action;
        final boolean grenade;
        Vec3 pos, velocity;
        int age;
        UUID seek;
        boolean hatchling;
        boolean allyMoth;
        final Set<UUID> struck = new HashSet<>();

        Shot(UUID caster, Action action, Vec3 pos, Vec3 velocity, boolean grenade) {
            this.caster = caster;
            this.action = action;
            this.pos = pos;
            this.velocity = velocity;
            this.grenade = grenade;
        }

        public UUID owner() { return caster; }

        public boolean tick(ServerPlayer p, Session work) {
            ServerLevel l = p.serverLevel();
            if (!l.hasChunkAt(BlockPos.containing(pos)) || ++age > 75) return false;

            if (allyMoth) {
                Entity targetAlly = seek != null ? l.getEntity(seek) : p;
                ServerPlayer ally = (targetAlly instanceof ServerPlayer sp && sp.isAlive()) ? sp : p;
                Vec3 goal = center(ally);
                Vec3 step = goal.subtract(pos);
                if (step.lengthSqr() <= 1.6 || age >= 35) {
                    trail(p, goal);
                    ActiveStatusEngine.apply(p, ally, StatusType.VOID_OVERSHIELD, 1, 200);
                    ally.setAbsorptionAmount(Math.min(16.0f, ally.getAbsorptionAmount() + 6.0f));
                    burst(p, "void", goal, 0.9f);
                    return false;
                }
                Vec3 nextPos = pos.add(step.normalize().scale(0.68));
                trail(p, nextPos);
                pos = nextPos;
                return true;
            }

            if (seek != null && l.getEntity(seek) instanceof LivingEntity dest && target(p, dest)) {
                Vec3 desired = center(dest).subtract(pos).normalize().scale(hatchling ? .88 : (action == Action.NOVA_BOMB_CATACLYSM ? 0.60 : 1.28));
                velocity = velocity.lerp(desired, hatchling ? .50 : .34);
            }
            Vec3 end = pos.add(velocity);
            var wall = l.clip(new ClipContext(pos, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
            Vec3 stop = wall.getLocation();
            LivingEntity victim = null;
            double closest = stop.distanceToSqr(pos);
            for (var e : l.getEntitiesOfClass(LivingEntity.class, new AABB(pos, stop).inflate(.55), e ->
                    target(p, e) && !struck.contains(e.getUUID()))) {
                AABB box = e.getBoundingBox().inflate(.15);
                var crossing = box.contains(pos) ? Optional.of(pos) : box.clip(pos, stop);
                if (crossing.isPresent()) {
                    double d = pos.distanceToSqr(crossing.get());
                    if (d <= closest) {
                        closest = d;
                        stop = crossing.get();
                        victim = e;
                    }
                }
            }
            trail(p, stop);
            boolean contact = victim != null || wall.getType() != HitResult.Type.MISS;
            if (contact || age >= 48 && grenade) {
                Vec3 impact = stop.subtract(velocity.normalize().scale(.055));
                if (hatchling) {
                    if (victim != null) {
                        hit(p, victim, action.element(), action == Action.NOVA_BOMB_CATACLYSM ? 12.0f : 6.5f);
                        switch (action.element()) {
                            case "solar" -> ActiveStatusEngine.apply(p, victim, StatusType.SCORCH, 28, 120);
                            case "arc" -> {
                                ActiveStatusEngine.apply(p, victim, StatusType.BLIND, 1, 90);
                                ActiveStatusEngine.apply(p, victim, StatusType.JOLT, 1, 120);
                            }
                            case "strand" -> ActiveStatusEngine.apply(p, victim, StatusType.UNRAVEL, 1, 140);
                            case "void" -> ActiveStatusEngine.apply(p, victim, StatusType.VOLATILE, 1, 140);
                            default -> {}
                        }
                    }
                    burst(p, action.element(), impact, .85f);
                    return false;
                }
                if (grenade) {
                    grenadeImpact(p, work, this, impact);
                    return false;
                }
                if (victim != null && (action == Action.SHIELD_THROW || action == Action.THREADED_SPIKE || action == Action.WITHERING_BLADE)) {
                    boolean shield = action == Action.SHIELD_THROW;
                    boolean wither = action == Action.WITHERING_BLADE;
                    hit(p, victim, action.element(), shield ? 7.5f : 6.5f);
                    if (shield) {
                        ActiveStatusEngine.apply(p, p, StatusType.VOID_OVERSHIELD, 1, 160);
                    } else if (wither) {
                        chill(p, victim, 60, 120);
                        ActiveStatusEngine.apply(p, p, StatusType.FROST_ARMOR, 1, 180);
                    } else {
                        ActiveStatusEngine.apply(p, victim, StatusType.SEVER, 1, 140);
                    }
                    burst(p, action.element(), impact, .7f);
                    struck.add(victim.getUUID());
                    var next = near(p, impact, 7.0).stream().filter(e -> !struck.contains(e.getUUID())).findFirst();
                    if (next.isPresent() && struck.size() < (shield || wither ? 3 : 4)) {
                        pos = impact;
                        seek = next.get().getUUID();
                        velocity = center(next.get()).subtract(pos).normalize().scale(1.30);
                        return true;
                    }
                    cue(p, action.element(), Kind.TRACE, impact, p.getEyePosition(), 1);
                    return false;
                }
                meleeImpact(p, action, impact, victim);
                return false;
            }
            pos = end;
            if (grenade && action != Action.NOVA_BOMB_CATACLYSM) velocity = velocity.scale(.985).add(0, -.045, 0);
            if (action == Action.THROWING_HAMMER) velocity = velocity.add(0, -.025, 0);
            return true;
        }

        private void trail(ServerPlayer p, Vec3 end) {
            cue(p, allyMoth ? "void" : action.element(), Kind.TRACE, pos, end, action == Action.NOVA_BOMB_CATACLYSM ? 1.8f : 1);
            if (grenade && age % 3 == 1) burst(p, action.element(), end, action == Action.NOVA_BOMB_CATACLYSM ? .8f : .28f);
        }
    }

    private static void grenadeImpact(ServerPlayer p, Session world, Shot shot, Vec3 at) {
        Action a = shot.action;
        long now = p.level().getGameTime();
        burst(p, a.element(), at, a == Action.NOVA_BOMB_CATACLYSM || a == Action.GUNPOWDER_GAMBLE ? 3.8f : 1.55f);
        switch (a) {
            case SOLAR_GRENADE, THERMITE_GRENADE, PULSE_GRENADE, DUSKFIELD_GRENADE, VORTEX_GRENADE,
                 FREEZING_SINGULARITY, HAILFIRE_SPIKE, ELECTRIFIED_SNARE, WHIRLING_MAELSTROM ->
                    field(p, a, at, horizontal(p), a == Action.HAILFIRE_SPIKE ? 20
                            : a == Action.FREEZING_SINGULARITY ? 50
                            : a == Action.ELECTRIFIED_SNARE ? 54
                            : a == Action.SOLAR_GRENADE ? 60
                            : a == Action.WHIRLING_MAELSTROM ? 140 : 64);

            case GUNPOWDER_GAMBLE -> {
                cue(p, "solar", Kind.RING, at, at, 6.5f);
                List<LivingEntity> foes = near(p, at, 6.5);
                for (var e : foes) {
                    hit(p, e, "solar", 24.0f);
                    ActiveStatusEngine.apply(p, e, StatusType.SCORCH, 60, 140);
                }
                if (!foes.isEmpty() && foes.getFirst().isAlive()) {
                    ActiveStatusEngine.triggerIgnition(p, foes.getFirst(), now);
                }
            }
            case SCATTER_GRENADE -> {
                cue(p, "void", Kind.RING, at, at, 4.6f);
                for (int i = 0; i < 6; i++) {
                    double ang = i * (Math.PI / 3.0);
                    Vec3 sub = at.add(Math.cos(ang) * 1.5, 0.3, Math.sin(ang) * 1.5);
                    burst(p, "void", sub, 1.4f);
                }
                for (var e : near(p, at, 4.8)) {
                    hit(p, e, "void", 12.5f);
                    ActiveStatusEngine.apply(p, e, StatusType.VOLATILE, 1, 140);
                }
            }
            case GLACIER_GRENADE -> {
                cue(p, "stasis", Kind.RING, at, at, 4.8f);
                for (var e : near(p, at, 4.8)) {
                    hit(p, e, "stasis", 8.5f);
                    freeze(p, e, 100);
                }
                field(p, a, at, horizontal(p), 30);
            }
            case SWARM_GRENADE, THREADLING_GRENADE -> {
                var targets = near(p, at, 10.0);
                Vec3 start = at.add(0, .28, 0);
                int count = a == Action.SWARM_GRENADE ? 5 : 3;
                for (int i = 0; i < count; i++) {
                    double angle = 2 * Math.PI * i / count;
                    Shot seeker = new Shot(p.getUUID(), a, start, new Vec3(.44 * Math.cos(angle), .25, .44 * Math.sin(angle)), false);
                    seeker.hatchling = true;
                    if (!targets.isEmpty()) seeker.seek = targets.get(i % targets.size()).getUUID();
                    world.add(seeker);
                }
            }
            case LUMINOUS_MOTH_CAGE -> {
                ServerPlayer chosenAlly = p;
                double bestDist = Double.MAX_VALUE;
                for (var ally : p.serverLevel().players()) {
                    if (friendly(p, ally)) {
                        double d2 = ally.distanceToSqr(at);
                        if (d2 <= 144.0 && d2 < bestDist) {
                            bestDist = d2;
                            chosenAlly = ally;
                        }
                    }
                }
                Shot shieldMoth = new Shot(p.getUUID(), a, at.add(-0.35, 0.45, 0), new Vec3(-0.25, 0.35, 0), false);
                shieldMoth.hatchling = true;
                shieldMoth.allyMoth = true;
                shieldMoth.seek = chosenAlly.getUUID();
                world.add(shieldMoth);

                var targets = near(p, at, 14.0);
                Shot arcMoth = new Shot(p.getUUID(), a, at.add(0.35, 0.45, 0), new Vec3(0.25, 0.35, 0), false);
                arcMoth.hatchling = true;
                if (!targets.isEmpty()) arcMoth.seek = targets.getFirst().getUUID();
                world.add(arcMoth);
            }
            case SILENCE_AND_SQUALL -> {
                cue(p, "stasis", Kind.RING, at, at, 7.2f);
                for (var e : near(p, at, 7.2)) {
                    hit(p, e, "stasis", 28.0f);
                    freeze(p, e, 140);
                }
                field(p, a, at, horizontal(p), 220);
            }
            case NOVA_BOMB_CATACLYSM -> {
                cue(p, "void", Kind.RING, at, at, 7.0f);
                for (var e : near(p, at, 7.0)) {
                    ActiveStatusEngine.apply(p, e, StatusType.WEAKEN, 1, 180);
                    ActiveStatusEngine.apply(p, e, StatusType.VOLATILE, 1, 160);
                    hit(p, e, "void", 46.0f);
                }
                var targets = near(p, at, 14.0);
                Vec3 start = at.add(0, .5, 0);
                for (int i = 0; i < 4; i++) {
                    double angle = 2 * Math.PI * i / 4;
                    Shot seeker = new Shot(p.getUUID(), a, start, new Vec3(.46 * Math.cos(angle), .28, .46 * Math.sin(angle)), false);
                    seeker.hatchling = true;
                    if (!targets.isEmpty()) seeker.seek = targets.get(i % targets.size()).getUUID();
                    world.add(seeker);
                }
            }

            case HEALING_GRENADE -> {
                for (var ally : p.serverLevel().players()) {
                    if (friendly(p, ally) && center(ally).distanceToSqr(at) < 30.0 && com.jax.destiny2mc.frontier.CombatRules.visible(p, at, ally)) {
                        ActiveStatusEngine.apply(p, ally, StatusType.CURE, 1, 45);
                        ActiveStatusEngine.apply(p, ally, StatusType.RESTORATION, 1, 140);
                    }
                }
                cue(p, "solar", Kind.RING, at, at, 4.6f);
            }
            case FLASHBANG, SUPPRESSOR_GRENADE, SHACKLE_GRENADE -> {
                for (var e : near(p, at, a == Action.FLASHBANG ? 5.2 : 4.5)) {
                    hit(p, e, a.element(), a == Action.SHACKLE_GRENADE ? 4.5f : 6.0f);
                    switch (a) {
                        case FLASHBANG -> ActiveStatusEngine.apply(p, e, StatusType.BLIND, 1, 90);
                        case SUPPRESSOR_GRENADE -> {
                            ActiveStatusEngine.apply(p, e, StatusType.SUPPRESS, 1, 120);
                            ActiveStatusEngine.apply(p, e, StatusType.WEAKEN, 1, 120);
                        }
                        default -> ActiveStatusEngine.apply(p, e, StatusType.SUSPEND, 1, 90);
                    }
                }
                cue(p, a.element(), Kind.RING, at, at, 4.5f);
            }
            case COLDSNAP_GRENADE -> {
                Vec3 origin = at;
                Set<UUID> frozen = new HashSet<>();
                for (int i = 0; i < 3; i++) {
                    var next = near(p, origin, i == 0 ? 5.0 : 4.5).stream().filter(e -> !frozen.contains(e.getUUID())).findFirst();
                    if (next.isEmpty()) break;
                    var e = next.get();
                    cue(p, "stasis", Kind.TRACE, origin, center(e), 1);
                    hit(p, e, "stasis", 5.5f);
                    freeze(p, e, 100);
                    frozen.add(e.getUUID());
                    origin = center(e);
                }
            }
            default -> {}
        }
    }

    private static void meleeImpact(ServerPlayer p, Action a, Vec3 pos, LivingEntity e) {
        burst(p, a.element(), pos, .95f);
        switch (a) {
            case POCKET_SINGULARITY -> {
                for (var other : near(p, pos, 3.0)) {
                    hit(p, other, "void", 7.5f);
                    ActiveStatusEngine.apply(p, other, StatusType.VOLATILE, 1, 120);
                    move(other, center(other).subtract(pos).normalize().scale(.88).add(0, .28, 0));
                }
            }
            case PENUMBRAL_BLAST -> {
                for (var other : near(p, pos, 2.5)) {
                    hit(p, other, "stasis", 7.0f);
                    freeze(p, other, 100);
                }
            }
            case THROWING_HAMMER -> {
                if (e != null) {
                    hit(p, e, "solar", 11.0f);
                    ActiveStatusEngine.apply(p, e, StatusType.SCORCH, 40, 100);
                }
                field(p, a, pos, Vec3.ZERO, 18);
            }
            case ARCANE_NEEDLE -> {
                if (e != null) {
                    hit(p, e, "strand", 7.5f);
                    ActiveStatusEngine.apply(p, e, StatusType.UNRAVEL, 1, 160);
                    ActiveStatusEngine.apply(p, e, StatusType.SEVER, 1, 160);
                    Field mark = new Field(p.getUUID(), a, pos, Vec3.ZERO, 26);
                    mark.attached = e.getUUID();
                    session(p).add(mark);
                }
            }
            default -> {}
        }
    }

    private static final class Field implements Task {
        final UUID caster;
        final Action action;
        Vec3 at;
        final Vec3 face;
        final int duration;
        int age;
        UUID attached;
        boolean shattered;

        Field(UUID caster, Action action, Vec3 at, Vec3 face, int duration) {
            this.caster = caster;
            this.action = action;
            this.at = at;
            this.face = face;
            this.duration = duration;
        }

        public UUID owner() { return caster; }

        public boolean tick(ServerPlayer p, Session world) {
            if (!p.serverLevel().hasChunkAt(BlockPos.containing(at))) return false;
            ++age;
            long now = p.level().getGameTime();
            switch (action) {
                case HEALING_RIFT, EMPOWERING_RIFT, WELL_OF_RADIANCE -> rift(p);
                case WARD_OF_DAWN -> wardOfDawn(p);
                case SONG_OF_FLAME -> {
                    if (age % 10 == 1) {
                        cue(p, "solar", Kind.RING, p.position().add(0, 0.2, 0), p.position().add(0, 0.2, 0), 2.8f);
                        SubclassCombatEngine.siphonAbilityCooldowns(p, 35);
                    }
                }
                case CONSECRATION_SLAM -> {
                    if (age == duration) {
                        Vec3 slam = p.position().add(face.scale(2.2));
                        cue(p, "solar", Kind.RING, slam, slam, 5.5f);
                        burst(p, "solar", slam, 3.2f);
                        for (var e : near(p, slam.add(0, 0.8, 0), 5.5)) {
                            boolean scorched = e.isOnFire() || ActiveStatusEngine.has(e, StatusType.SCORCH, now);
                            hit(p, e, "solar", 14.0f);
                            if (scorched && e.isAlive()) {
                                ActiveStatusEngine.triggerIgnition(p, e, now);
                            } else {
                                ActiveStatusEngine.apply(p, e, StatusType.SCORCH, 50, 120);
                            }
                        }
                    }
                }
                case BALLISTIC_SLAM -> {
                    if (age == duration || (age > 2 && p.onGround())) {
                        Vec3 slam = p.position();
                        cue(p, "arc", Kind.RING, slam, slam, 5.2f);
                        burst(p, "arc", slam, 3.0f);
                        List<LivingEntity> foes = near(p, slam.add(0, 0.8, 0), 5.2);
                        for (var e : foes) {
                            hit(p, e, "arc", 16.0f);
                            ActiveStatusEngine.apply(p, e, StatusType.JOLT, 1, 140);
                        }
                        if (!foes.isEmpty()) ActiveStatusEngine.apply(p, p, StatusType.BOLT_CHARGE, 3, 240);
                        return false;
                    }
                }
                case GLACIER_GRENADE -> {
                    if (age == duration) {
                        burst(p, "stasis", at, 3.5f);
                        for (var e : near(p, at, 4.8)) {
                            if (ActiveStatusEngine.has(e, StatusType.STASIS_FREEZE, now)) {
                                ActiveStatusEngine.triggerShatter(p, e);
                            } else {
                                hit(p, e, "stasis", 14.0f);
                            }
                        }
                    }
                }
                case BLEAK_WATCHER -> {
                    if (age % 20 == 1) {
                        cue(p, "stasis", Kind.RING, at, at, 1.5f);
                        var foes = near(p, at, 15.0);
                        if (!foes.isEmpty()) {
                            LivingEntity v = foes.getFirst();
                            cue(p, "stasis", Kind.TRACE, at.add(0, 0.4, 0), center(v), 0.95f);
                            hit(p, v, "stasis", 4.0f);
                            chill(p, v, 40, 100);
                        }
                    }
                }
                case VOID_SOUL -> {
                    if (age % 16 == 1) {
                        cue(p, "void", Kind.RING, at, at, 4.5f);
                        for (var e : near(p, at, 4.8)) {
                            hit(p, e, "void", 3.8f);
                            ActiveStatusEngine.apply(p, e, StatusType.WEAKEN, 1, 90);
                            p.heal(1.2f);
                            SubclassCombatEngine.siphonAbilityCooldowns(p, 16);
                        }
                    }
                }
                case HELLION_MORTAR -> {
                    at = p.position().add(0, 1.85, 0);
                    if (age % 26 == 1) {
                        var foes = near(p, at, 16.0);
                        if (!foes.isEmpty()) {
                            LivingEntity v = foes.getFirst();
                            cue(p, "solar", Kind.TRACE, at, center(v), 1.15f);
                            burst(p, "solar", center(v), 1.8f);
                            for (var splash : near(p, center(v), 3.2)) {
                                hit(p, splash, "solar", 7.5f);
                                ActiveStatusEngine.apply(p, splash, StatusType.SCORCH, 50, 120);
                            }
                        }
                    }
                }
                case WHIRLING_MAELSTROM, SILENCE_AND_SQUALL -> {
                    boolean squall = action == Action.SILENCE_AND_SQUALL;
                    String el = squall ? "stasis" : "strand";
                    var foes = near(p, at, 11.0);
                    if (!foes.isEmpty()) {
                        Vec3 step = center(foes.getFirst()).subtract(at);
                        if (step.lengthSqr() > 0.25) at = at.add(step.normalize().scale(0.24));
                    }
                    if (age % 12 == 1) {
                        cue(p, el, Kind.RING, at, at, squall ? 5.2f : 3.4f);
                        for (var e : near(p, at, squall ? 5.2 : 3.6)) {
                            hit(p, e, el, squall ? 8.5f : 5.5f);
                            if (squall) {
                                if (ActiveStatusEngine.has(e, StatusType.STASIS_FREEZE, now)) {
                                    ActiveStatusEngine.triggerShatter(p, e);
                                } else {
                                    chill(p, e, 45, 90);
                                }
                            } else {
                                ActiveStatusEngine.apply(p, e, StatusType.UNRAVEL, 1, 100);
                                ActiveStatusEngine.apply(p, e, StatusType.SEVER, 1, 100);
                            }
                        }
                    }
                }
                case THUNDERCRASH -> {
                    Vec3 aim = p.getLookAngle().normalize();
                    p.setDeltaMovement(aim.scale(1.40));
                    p.hurtMarked = true;
                    p.fallDistance = 0.0f;
                    cue(p, "arc", Kind.BURST, p.position().add(0, 0.6, 0), p.position().add(0, 0.6, 0), 1.5f);
                    if (age >= duration || p.horizontalCollision || (age > 4 && p.onGround())) {
                        Vec3 impact = p.position();
                        cue(p, "arc", Kind.RING, impact, impact, 8.0f);
                        burst(p, "arc", impact, 5.0f);
                        for (var e : near(p, impact.add(0, 1.0, 0), 8.0)) {
                            hit(p, e, "arc", 58.0f);
                            ActiveStatusEngine.apply(p, e, StatusType.JOLT, 1, 200);
                            ActiveStatusEngine.apply(p, e, StatusType.BLIND, 1, 100);
                        }
                        return false;
                    }
                }
                case STRAND_GRAPPLE -> {
                    if (!shattered && age >= 4) {
                        for (var e : near(p, p.getEyePosition(), 3.5)) {
                            hit(p, e, "strand", 14.0f);
                            ActiveStatusEngine.apply(p, e, StatusType.UNRAVEL, 1, 160);
                            burst(p, "strand", center(e), 1.5f);
                            shattered = true;
                            break;
                        }
                    }
                }
                case TOWERING_BARRICADE, RALLY_BARRICADE -> barricade(p);
                case SHIVER_STRIKE -> {
                    if (!shattered) {
                        for (var e : near(p, p.getEyePosition(), 3.0)) {
                            if (center(e).subtract(p.getEyePosition()).normalize().dot(face) < .15) continue;
                            boolean frozenOrSlowed = ActiveStatusEngine.has(e, StatusType.STASIS_FREEZE, now)
                                    || ActiveStatusEngine.has(e, StatusType.STASIS_SLOW, now)
                                    || e.getTicksFrozen() > 0;
                            hit(p, e, "stasis", frozenOrSlowed ? 15.0f : 8.0f);
                            if (frozenOrSlowed && e.isAlive()) {
                                ActiveStatusEngine.triggerShatter(p, e);
                            } else {
                                chill(p, e, 60, 100);
                            }
                            move(e, face.scale(.80).add(0, .26, 0));
                            shattered = true;
                            burst(p, "stasis", center(e), 1.2f);
                            break;
                        }
                    }
                }
                case THUNDERCLAP, PRISM_CLEAVE -> {
                    if (age == duration) cone(p, action, p.getEyePosition(), face, action == Action.PRISM_CLEAVE);
                }
                case THROWING_HAMMER -> {
                    if (age == 6 && at.distanceToSqr(p.getEyePosition()) < 22 * 22
                            && com.jax.destiny2mc.frontier.CombatRules.visible(p, at, p)) {
                        cue(p, "solar", Kind.TRACE, at, p.getEyePosition(), 1);
                        ActiveStatusEngine.apply(p, p, StatusType.CURE, 1, 45);
                        SubclassCombatEngine.refreshMelee(p);
                        return false;
                    }
                }
                case ARCANE_NEEDLE -> {
                    if (!(p.serverLevel().getEntity(attached) instanceof LivingEntity victim) || !target(p, victim)) return false;
                    if (age == 12 || age == 24) {
                        hit(p, victim, "strand", 4.5f);
                        burst(p, "strand", center(victim), .8f);
                    }
                }
                default -> grenadeField(p);
            }
            return age < duration;
        }

        boolean inRift(ServerPlayer p) {
            double radSq = action == Action.WELL_OF_RADIANCE || action == Action.WARD_OF_DAWN ? 25.0 : 10.24;
            Vec3 d = p.position().subtract(at);
            return Math.abs(d.y) < 3.0 && d.horizontalDistanceSqr() <= radSq;
        }

        void rift(ServerPlayer p) {
            if (age % 10 != 1) return;
            float r = action == Action.WELL_OF_RADIANCE ? 5.0f : 3.2f;
            cue(p, action.element(), Kind.RING, at, at, r);
            for (var ally : p.serverLevel().players()) {
                if (friendly(p, ally) && inRift(ally) && com.jax.destiny2mc.frontier.CombatRules.visible(p, at, ally)) {
                    if (action == Action.HEALING_RIFT) {
                        ActiveStatusEngine.apply(p, ally, StatusType.RESTORATION, 1, 35);
                        ActiveStatusEngine.apply(p, ally, StatusType.VOID_OVERSHIELD, 1, 35);
                    } else if (action == Action.WELL_OF_RADIANCE) {
                        ActiveStatusEngine.apply(p, ally, StatusType.RESTORATION, 2, 40);
                        ActiveStatusEngine.apply(p, ally, StatusType.RADIANT, 1, 40);
                    }
                }
            }
        }

        void wardOfDawn(ServerPlayer p) {
            if (age % 8 == 1) {
                cue(p, "void", Kind.RING, at, at, 5.0f);
                cue(p, "void", Kind.RING, at.add(0, 2.5, 0), at.add(0, 2.5, 0), 4.0f);
            }
            for (var bolt : p.serverLevel().getEntitiesOfClass(Projectile.class, new AABB(at, at).inflate(6.0), b -> b.getOwner() != p)) {
                if (bolt.getOwner() instanceof ServerPlayer shooter && friendly(p, shooter)) continue;
                if (bolt.position().distanceToSqr(at) <= 27.0) {
                    burst(p, "void", bolt.position(), .5f);
                    bolt.discard();
                }
            }
            if (age % 10 == 1) {
                boolean saint = ArmorEffects.isWearingExotic(p, ArmorPiece.HELM_OF_SAINT_14);
                for (var ally : p.serverLevel().players()) {
                    if (friendly(p, ally) && inRift(ally)) {
                        ActiveStatusEngine.apply(p, ally, StatusType.VOID_OVERSHIELD, 1, 60);
                        ActiveStatusEngine.apply(p, ally, StatusType.WEAPONS_OF_LIGHT, 1, 160);
                        if (saint && ArmorEffects.isWearingAwakenedExotic(p, ArmorPiece.HELM_OF_SAINT_14)) {
                            ally.setAbsorptionAmount(Math.max(ally.getAbsorptionAmount(), 10.0f));
                        }
                    }
                }
                if (saint) {
                    for (var enemy : near(p, at.add(0, 1.0, 0), 5.0)) {
                        ActiveStatusEngine.apply(p, enemy, StatusType.BLIND, 1, 80);
                    }
                }
            }
        }

        double height() { return action == Action.TOWERING_BARRICADE ? 2.85 : 1.35; }
        boolean guard() { return action == Action.TOWERING_BARRICADE || action == Action.RALLY_BARRICADE; }

        boolean crosses(Vec3 source, Vec3 dest) {
            double s = source.subtract(at).dot(face), d = dest.subtract(at).dot(face);
            if (s <= 0 || d >= 0) return false;
            Vec3 spot = source.lerp(dest, s / (s - d)).subtract(at);
            Vec3 side = new Vec3(-face.z, 0, face.x);
            return Math.abs(spot.dot(side)) < 2.6 && spot.y >= -.15 && spot.y <= height();
        }

        void barricade(ServerPlayer p) {
            Vec3 side = new Vec3(-face.z, 0, face.x), left = at.add(side.scale(-2.5)), right = at.add(side.scale(2.5));
            if (age % 4 == 1) {
                for (int i = 0; i <= 2; i++) {
                    double y = height() * i / 2;
                    cue(p, action.element(), Kind.TRACE, left.add(0, y, 0), right.add(0, y, 0), 1);
                }
                cue(p, action.element(), Kind.TRACE, left, left.add(0, height(), 0), 1);
                cue(p, action.element(), Kind.TRACE, right, right.add(0, height(), 0), 1);
            }
            for (var bolt : p.serverLevel().getEntitiesOfClass(Projectile.class, new AABB(at, at).inflate(4.5), b -> b.getOwner() != p)) {
                if (bolt.getOwner() instanceof ServerPlayer shooter && friendly(p, shooter)) continue;
                if (crosses(bolt.position(), bolt.position().add(bolt.getDeltaMovement()))
                        || crosses(new Vec3(bolt.xo, bolt.yo, bolt.zo), bolt.position())) {
                    burst(p, action.element(), bolt.position(), .5f);
                    bolt.discard();
                }
            }
            if (age % 10 == 1) {
                for (var enemy : near(p, at.add(0, height() * .5, 0), 3.5)) {
                    Vec3 delta = center(enemy).subtract(at);
                    if (Math.abs(delta.dot(face)) < .48 && Math.abs(delta.dot(side)) < 2.5 && delta.y > 0 && delta.y < height()) {
                        ActiveStatusEngine.apply(p, enemy, StatusType.BLIND, 1, 45);
                    }
                }
            }
            if (action == Action.RALLY_BARRICADE && age % 4 == 1) {
                for (var ally : p.serverLevel().players()) {
                    Vec3 d = ally.position().subtract(at);
                    double behind = d.dot(face);
                    if (friendly(p, ally) && behind <= 0 && behind >= -3.2 && Math.abs(d.y) < 2 && Math.abs(d.dot(side)) < 2.5) {
                        accelerateReload(ally, false);
                        ally.getPersistentData().putLong("aa_rally_cover_until", p.level().getGameTime() + 15L);
                    }
                }
            }
        }

        void grenadeField(ServerPlayer p) {
            long now = p.level().getGameTime();
            if (action == Action.ELECTRIFIED_SNARE) {
                if (age == 1) {
                    cue(p, "strand", Kind.RING, at, at, 4.4f);
                    for (var e : near(p, at, 4.4)) {
                        hit(p, e, "strand", 5.5f);
                        ActiveStatusEngine.apply(p, e, StatusType.SUSPEND, 1, 90);
                    }
                }
                if ((age - 1) % 13 == 0) {
                    cue(p, "arc", Kind.RING, at, at, 4.2f);
                    var foes = near(p, at, 4.4);
                    if (!foes.isEmpty()) {
                        chain(p, foes.getFirst(), at, "arc", 6.5f, 3);
                    }
                }
                return;
            }
            if (action == Action.HAILFIRE_SPIKE) {
                if (age != 1 && age != 20) return;
                String el = age == 1 ? "stasis" : "solar";
                burst(p, el, at, 3.0f);
                List<LivingEntity> foes = near(p, at, 4.0);
                for (var e : foes) {
                    hit(p, e, el, age == 1 ? 5.0f : 10.0f);
                    if (age == 1) freeze(p, e, 60);
                    else ActiveStatusEngine.apply(p, e, StatusType.SCORCH, 60, 100);
                }
                if (age == 20 && !foes.isEmpty() && foes.getFirst().isAlive()) {
                    ActiveStatusEngine.triggerIgnition(p, foes.getFirst(), now);
                }
                return;
            }
            if (action == Action.FREEZING_SINGULARITY && age == duration) {
                burst(p, "stasis", at, 3.4f);
                for (var e : near(p, at, 4.2)) {
                    freeze(p, e, 60);
                    ActiveStatusEngine.triggerShatter(p, e);
                }
                return;
            }
            if (action == Action.THERMITE_GRENADE) {
                if ((age - 1) % 14 != 0) return;
                for (int seg = 0; seg < 4; seg++) {
                    Vec3 linePt = at.add(face.scale(seg * 1.8));
                    burst(p, "solar", linePt, 1.3f);
                    for (var e : near(p, linePt, 2.3)) {
                        hit(p, e, "solar", 5.5f);
                        ActiveStatusEngine.apply(p, e, StatusType.SCORCH, 35, 100);
                    }
                }
                return;
            }
            if (action == Action.SOLAR_GRENADE) {
                if ((age - 1) % 18 != 0) return;
                cue(p, "solar", Kind.RING, at, at, 3.8f);
                for (var e : near(p, at, 3.8)) {
                    hit(p, e, "solar", 5.0f);
                    ActiveStatusEngine.apply(p, e, StatusType.SCORCH, 28, 100);
                }
                return;
            }
            int period = action == Action.VORTEX_GRENADE || action == Action.FREEZING_SINGULARITY ? 13 : 16;
            if ((age - 1) % period != 0) return;
            double radius = action == Action.DUSKFIELD_GRENADE ? 2.8 + age / 24.0 : 3.8;
            String el = action == Action.FREEZING_SINGULARITY ? "void" : action.element();
            cue(p, el, Kind.RING, at, at, (float) radius);
            var enemies = near(p, at, radius);
            if (action == Action.PULSE_GRENADE && !enemies.isEmpty()) {
                chain(p, enemies.get(0), at, "arc", 5.5f, 2);
                if (p.getRandom().nextFloat() < 0.40f) {
                    p.serverLevel().addFreshEntity(new ItemEntity(p.serverLevel(), at.x, at.y + 0.3, at.z,
                            new ItemStack(ProgressionItems.item(ProgressionItems.VOID_TRACE), 1)));
                }
                return;
            }
            for (var e : enemies) {
                switch (action) {
                    case VORTEX_GRENADE, FREEZING_SINGULARITY -> {
                        hit(p, e, el, 3.5f);
                        ActiveStatusEngine.apply(p, e, StatusType.WEAKEN, 1, 90);
                        move(e, at.subtract(e.position()).normalize().scale(.54).add(0, .06, 0));
                    }
                    case DUSKFIELD_GRENADE -> {
                        hit(p, e, el, 2.5f);
                        chill(p, e, 36, 90);
                    }
                    default -> {}
                }
            }
        }
    }

    @SubscribeEvent
    public static void damage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity().level() instanceof ServerLevel level)) return;
        long now = level.getGameTime();
        if (event.getSource().getEntity() instanceof LivingEntity attacker
                && (attacker.getPersistentData().getLong("aa_binder_suppressed_until") > now
                    || ActiveStatusEngine.has(attacker, StatusType.SUPPRESS, now))) {
            event.setAmount(event.getAmount() * 0.75f);
        }
        Session session = WORLDS.get(level);
        if (session == null) return;
        boolean empower = false;
        for (Task t : session.tasks) {
            if (!(t instanceof Field f) || !(level.getEntity(f.caster) instanceof ServerPlayer owner) || !owner.isAlive()) continue;
            if ((f.action == Action.EMPOWERING_RIFT || f.action == Action.WELL_OF_RADIANCE)
                    && event.getSource().getEntity() instanceof ServerPlayer shooter
                    && friendly(owner, shooter) && f.inRift(shooter)) {
                empower = true;
            }
            if (f.guard() && event.getEntity() instanceof ServerPlayer victim && friendly(owner, victim)) {
                Entity attacker = event.getSource().getEntity();
                if (attacker == null || attacker == victim || attacker == owner) continue;
                Vec3 end = victim.getEyePosition();
                Entity direct = event.getSource().getDirectEntity();
                if ((direct instanceof Projectile bolt && f.crosses(new Vec3(bolt.xo, bolt.yo, bolt.zo), end))
                        || f.crosses(attacker.getEyePosition(), end)) {
                    event.setCanceled(true);
                    return;
                }
            }
        }
        if (empower) event.setAmount(event.getAmount() * 1.20f);
    }
}
