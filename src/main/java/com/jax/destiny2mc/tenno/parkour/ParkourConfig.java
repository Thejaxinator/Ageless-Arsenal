package com.jax.destiny2mc.tenno.parkour;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.ModLoadingContext;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLConstructModEvent;
import net.neoforged.neoforge.common.ModConfigSpec;

@EventBusSubscriber(modid = "destiny2mc")
public final class ParkourConfig {
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.BooleanValue BULLET_JUMP_ENABLED;
    public static final ModConfigSpec.DoubleValue LAUNCH_SPEED;
    public static final ModConfigSpec.DoubleValue MIN_VERTICAL_SPEED;
    public static final ModConfigSpec.DoubleValue BLAST_DAMAGE;
    public static final ModConfigSpec.DoubleValue BULLET_JUMP_STAMINA_COST;
    public static final ModConfigSpec.IntValue STAMINA_REGEN_DELAY;
    public static final ModConfigSpec.IntValue STAMINA_REGEN_TICKS;

    public static final ModConfigSpec.BooleanValue DOUBLE_JUMP_ENABLED;
    public static final ModConfigSpec.DoubleValue DOUBLE_JUMP_SPEED;

    public static final ModConfigSpec.BooleanValue SLIDE_ENABLED;
    public static final ModConfigSpec.DoubleValue SLIDE_SPEED;
    public static final ModConfigSpec.DoubleValue SLIDE_FRICTION;

    public static final ModConfigSpec.BooleanValue JUMP_KICK_ENABLED;
    public static final ModConfigSpec.DoubleValue JUMP_KICK_DAMAGE;

    public static final ModConfigSpec.BooleanValue ROLL_ENABLED;
    public static final ModConfigSpec.DoubleValue ROLL_SPEED;
    public static final ModConfigSpec.IntValue ROLL_TICKS;
    public static final ModConfigSpec.DoubleValue ROLL_DAMAGE_REDUCTION;
    public static final ModConfigSpec.IntValue ROLL_TAP_MAX_MS;
    public static final ModConfigSpec.BooleanValue DOUBLE_TAP_SNEAK_ROLL;

    public static final ModConfigSpec.BooleanValue AIM_GLIDE_ENABLED;
    public static final ModConfigSpec.DoubleValue GLIDE_FALL_SPEED;
    public static final ModConfigSpec.IntValue GLIDE_TICKS;

    public static final ModConfigSpec.BooleanValue WALL_DASH_ENABLED;
    public static final ModConfigSpec.DoubleValue WALL_DASH_SPEED;
    public static final ModConfigSpec.IntValue WALL_DASH_TICKS;
    public static final ModConfigSpec.IntValue WALL_DASH_MAX_CHAIN;
    public static final ModConfigSpec.DoubleValue WALL_JUMP_SPEED;

    public static final ModConfigSpec.BooleanValue WALL_LATCH_ENABLED;
    public static final ModConfigSpec.IntValue LATCH_TICKS;

    public static final ModConfigSpec.BooleanValue MANTLE_ENABLED;
    public static final ModConfigSpec.DoubleValue MANTLE_REACH;

    public static final ModConfigSpec.DoubleValue FALL_DAMAGE_MULTIPLIER;

    private ParkourConfig() {
    }

    @SubscribeEvent
    public static void onConstructMod(FMLConstructModEvent event) {
        ModContainer active = ModLoadingContext.get().getActiveContainer();
        if (active == null || !"destiny2mc".equals(active.getModId())) {
            active = ModList.get().getModContainerById("destiny2mc").orElse(null);
        }
        if (active != null) {
            active.registerConfig(ModConfig.Type.SERVER, SPEC, "ageless_parkour-server.toml");
        }
    }

    public static boolean bulletJumpEnabled() { return !SPEC.isLoaded() || BULLET_JUMP_ENABLED.get(); }
    public static double launchSpeed() { return SPEC.isLoaded() ? LAUNCH_SPEED.get() : 1.4; }
    public static double minVerticalSpeed() { return SPEC.isLoaded() ? MIN_VERTICAL_SPEED.get() : 0.45; }
    public static double blastDamage() { return SPEC.isLoaded() ? BLAST_DAMAGE.get() : 2.0; }
    public static float bulletJumpStaminaCost() { return SPEC.isLoaded() ? BULLET_JUMP_STAMINA_COST.get().floatValue() : 0.5f; }
    public static int staminaRegenDelay() { return SPEC.isLoaded() ? STAMINA_REGEN_DELAY.getAsInt() : 20; }
    public static int staminaRegenTicks() { return SPEC.isLoaded() ? STAMINA_REGEN_TICKS.getAsInt() : 60; }

    public static boolean doubleJumpEnabled() { return !SPEC.isLoaded() || DOUBLE_JUMP_ENABLED.get(); }
    public static double doubleJumpSpeed() { return SPEC.isLoaded() ? DOUBLE_JUMP_SPEED.get() : 0.6; }

    public static boolean slideEnabled() { return !SPEC.isLoaded() || SLIDE_ENABLED.get(); }
    public static double slideSpeed() { return SPEC.isLoaded() ? SLIDE_SPEED.get() : 0.5; }
    public static double slideFriction() { return SPEC.isLoaded() ? SLIDE_FRICTION.get() : 0.97; }

    public static boolean jumpKickEnabled() { return !SPEC.isLoaded() || JUMP_KICK_ENABLED.get(); }
    public static double jumpKickDamage() { return SPEC.isLoaded() ? JUMP_KICK_DAMAGE.get() : 4.0; }

    public static boolean rollEnabled() { return !SPEC.isLoaded() || ROLL_ENABLED.get(); }
    public static double rollSpeed() { return SPEC.isLoaded() ? ROLL_SPEED.get() : 0.7; }
    public static int rollTicks() { return SPEC.isLoaded() ? ROLL_TICKS.getAsInt() : 10; }
    public static double rollDamageReduction() { return SPEC.isLoaded() ? ROLL_DAMAGE_REDUCTION.get() : 0.75; }
    public static int rollTapMaxMs() { return SPEC.isLoaded() ? ROLL_TAP_MAX_MS.getAsInt() : 220; }
    public static boolean doubleTapSneakRoll() { return !SPEC.isLoaded() || DOUBLE_TAP_SNEAK_ROLL.get(); }

    public static boolean aimGlideEnabled() { return !SPEC.isLoaded() || AIM_GLIDE_ENABLED.get(); }
    public static double glideFallSpeed() { return SPEC.isLoaded() ? GLIDE_FALL_SPEED.get() : 0.06; }
    public static int glideTicks() { return SPEC.isLoaded() ? GLIDE_TICKS.getAsInt() : 60; }

    public static boolean wallDashEnabled() { return !SPEC.isLoaded() || WALL_DASH_ENABLED.get(); }
    public static double wallDashSpeed() { return SPEC.isLoaded() ? WALL_DASH_SPEED.get() : 0.4; }
    public static int wallDashTicks() { return SPEC.isLoaded() ? WALL_DASH_TICKS.getAsInt() : 20; }
    public static int wallDashMaxChain() { return SPEC.isLoaded() ? WALL_DASH_MAX_CHAIN.getAsInt() : 0; }
    public static double wallJumpSpeed() { return SPEC.isLoaded() ? WALL_JUMP_SPEED.get() : 0.9; }

    public static boolean wallLatchEnabled() { return !SPEC.isLoaded() || WALL_LATCH_ENABLED.get(); }
    public static int latchTicks() { return SPEC.isLoaded() ? LATCH_TICKS.getAsInt() : 120; }

    public static boolean mantleEnabled() { return !SPEC.isLoaded() || MANTLE_ENABLED.get(); }
    public static double mantleReach() { return SPEC.isLoaded() ? MANTLE_REACH.get() : 2.0; }

    public static double fallDamageMultiplier() { return SPEC.isLoaded() ? FALL_DAMAGE_MULTIPLIER.get() : 0.0; }

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.push("bullet_jump");
        BULLET_JUMP_ENABLED = builder.comment("Crouch + jump: launch towards the crosshair. Also possible mid-air once, if no double jump was used.")
                .define("bullet_jump_enabled", true);
        LAUNCH_SPEED = builder.comment("Launch speed along the look direction.")
                .defineInRange("launch_speed", 1.4, 0.5, 4.0);
        MIN_VERTICAL_SPEED = builder.comment("Minimum upward speed, so flat jumps still leave the ground.")
                .defineInRange("min_vertical_speed", 0.45, 0.0, 2.0);
        BLAST_DAMAGE = builder.comment("Damage dealt to entities within 3 blocks of the take-off point, falling off with distance. 0 disables it.")
                .defineInRange("blast_damage", 2.0, 0.0, 100.0);
        BULLET_JUMP_STAMINA_COST = builder.comment("Fraction of the stamina bar one Bullet Jump uses (0.5 = two in a row). 0 disables stamina.")
                .defineInRange("bullet_jump_stamina_cost", 0.5, 0.0, 1.0);
        STAMINA_REGEN_DELAY = builder.comment("Ticks after a Bullet Jump before stamina starts to recharge (20 ticks = 1 s).")
                .defineInRange("stamina_regen_delay", 20, 0, 200);
        STAMINA_REGEN_TICKS = builder.comment("Ticks to recharge the stamina bar from empty to full.")
                .defineInRange("stamina_regen_ticks", 60, 1, 1200);
        builder.pop();

        builder.push("double_jump");
        DOUBLE_JUMP_ENABLED = builder.comment("Jump again mid-air, keeping your momentum. Recharged by touching the ground or a wall.")
                .define("double_jump_enabled", true);
        DOUBLE_JUMP_SPEED = builder.comment("Upward speed of the double jump.")
                .defineInRange("double_jump_speed", 0.6, 0.1, 2.0);
        builder.pop();

        builder.push("slide");
        SLIDE_ENABLED = builder.comment("Crouch while sprinting: slide along the ground with a lowered hitbox (fits under 1-block gaps).")
                .define("slide_enabled", true);
        SLIDE_SPEED = builder.comment("Minimum speed at the start of a slide.")
                .defineInRange("slide_speed", 0.5, 0.1, 2.0);
        SLIDE_FRICTION = builder.comment("Fraction of slide speed kept each tick.")
                .defineInRange("slide_friction", 0.97, 0.8, 0.995);
        builder.pop();

        builder.push("jump_kick");
        JUMP_KICK_ENABLED = builder.comment("Crouch mid-air while moving: keep momentum, kick whatever you hit and land into a slide.")
                .define("jump_kick_enabled", true);
        JUMP_KICK_DAMAGE = builder.comment("Damage dealt to each entity hit by a jump kick. 0 = knockback only.")
                .defineInRange("jump_kick_damage", 4.0, 0.0, 100.0);
        builder.pop();

        builder.push("roll");
        ROLL_ENABLED = builder.comment("Tap Sprint/Roll while moving (or double-tap Sneak): dodge roll in the movement direction (also once mid-air). Rolling ignores knockback.")
                .define("roll_enabled", true);
        ROLL_SPEED = builder.comment("Initial roll speed.")
                .defineInRange("roll_speed", 0.7, 0.1, 2.0);
        ROLL_TICKS = builder.comment("Roll duration in ticks.")
                .defineInRange("roll_ticks", 10, 2, 40);
        ROLL_DAMAGE_REDUCTION = builder.comment("Fraction of incoming damage ignored while rolling (Warframe: 75%).")
                .defineInRange("roll_damage_reduction", 0.75, 0.0, 1.0);
        ROLL_TAP_MAX_MS = builder.comment("Maximum press-to-release window in milliseconds for tapping Sprint/Roll to trigger a dodge roll instead of holding Sprint.")
                .defineInRange("roll_tap_max_ms", 220, 50, 600);
        DOUBLE_TAP_SNEAK_ROLL = builder.comment("Also allow double-tapping Sneak within 7 ticks to trigger a dodge roll.")
                .define("double_tap_sneak_roll", true);
        builder.pop();

        builder.push("aim_glide");
        AIM_GLIDE_ENABLED = builder.comment("Hold Aim mid-air: slow your descent. Shares its timer with wall latch.")
                .define("aim_glide_enabled", true);
        GLIDE_FALL_SPEED = builder.comment("Maximum fall speed while gliding.")
                .defineInRange("glide_fall_speed", 0.06, 0.04, 0.5);
        GLIDE_TICKS = builder.comment("Glide duration in ticks with a full timer (Warframe: 3 s).")
                .defineInRange("glide_ticks", 60, 1, 1200);
        builder.pop();

        builder.push("wall_dash");
        WALL_DASH_ENABLED = builder.comment("Jump into a wall while moving towards it: run up it (facing it) or along it (at an angle).")
                .define("wall_dash_enabled", true);
        WALL_DASH_SPEED = builder.comment("Wall dash speed.")
                .defineInRange("wall_dash_speed", 0.4, 0.1, 2.0);
        WALL_DASH_TICKS = builder.comment("Length of one wall dash in ticks; holding jump chains another one.")
                .defineInRange("wall_dash_ticks", 20, 2, 200);
        WALL_DASH_MAX_CHAIN = builder.comment("Maximum chained wall dashes per wall contact. 0 = unlimited, like Warframe.")
                .defineInRange("wall_dash_max_chain", 0, 0, 100);
        WALL_JUMP_SPEED = builder.comment("Speed of a jump off a wall (while wall dashing or latched) towards the crosshair.")
                .defineInRange("wall_jump_speed", 0.9, 0.1, 3.0);
        builder.pop();

        builder.push("wall_latch");
        WALL_LATCH_ENABLED = builder.comment("Hold Aim while touching a wall mid-air: stick to it. Shares its timer with aim glide.")
                .define("wall_latch_enabled", true);
        LATCH_TICKS = builder.comment("Latch duration in ticks with a full timer (Warframe: 6 s).")
                .defineInRange("latch_ticks", 120, 1, 2400);
        builder.pop();

        builder.push("mantle");
        MANTLE_ENABLED = builder.comment("Jump against a ledge while moving towards it: grab it and climb up.")
                .define("mantle_enabled", true);
        MANTLE_REACH = builder.comment("Highest ledge, in blocks above your feet, that can be grabbed.")
                .defineInRange("mantle_reach", 2.0, 0.7, 4.0);
        builder.pop();

        builder.push("landing");
        FALL_DAMAGE_MULTIPLIER = builder.comment("Fall damage multiplier for the first landing after any maneuver. 0 = none, like Warframe; 1 = vanilla.")
                .defineInRange("fall_damage_multiplier", 0.0, 0.0, 1.0);
        builder.pop();

        SPEC = builder.build();
    }
}
