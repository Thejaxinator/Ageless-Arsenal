package com.jax.destiny2mc.tenno.parkour;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.entity.EntityEvent;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = "destiny2mc")
public final class ParkourData {
    public static final AttachmentType<ParkourData> TYPE = AttachmentType.builder(ParkourData::new).build();

    private ParkourState state = ParkourState.NONE;
    private Vec3 direction = Vec3.ZERO;
    private int startTick;

    @SubscribeEvent
    public static void registerAttachments(RegisterEvent event) {
        event.register(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, helper ->
                helper.register(ResourceLocation.fromNamespaceAndPath("destiny2mc", "parkour_data"), TYPE)
        );
    }

    @SubscribeEvent
    public static void onEntitySize(EntityEvent.Size event) {
        if (event.getPose() == Pose.CROUCHING
                && event.getEntity() instanceof Player player
                && stateOf(player) == ParkourState.SLIDE) {
            event.setNewSize(ParkourPhysics.SLIDE_DIMENSIONS);
        }
    }

    public static ParkourState stateOf(Player player) {
        if (player == null) {
            return ParkourState.NONE;
        }
        ParkourData data = player.getExistingDataOrNull(TYPE);
        return data == null ? ParkourState.NONE : data.state;
    }

    public static ParkourData of(Player player) {
        return player.getData(TYPE);
    }

    public static void set(Player player, ParkourState nextState, Vec3 nextDirection) {
        ParkourData data = of(player);
        boolean resize = (data.state == ParkourState.SLIDE) != (nextState == ParkourState.SLIDE);
        data.state = nextState;
        data.direction = nextDirection;
        data.startTick = player.tickCount;
        if (resize) {
            player.refreshDimensions();
        }
    }

    public ParkourState state() {
        return this.state;
    }

    public Vec3 direction() {
        return this.direction;
    }

    public int startTick() {
        return this.startTick;
    }
}
