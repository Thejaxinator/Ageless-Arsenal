package com.jax.destiny2mc.ageless.fx.api;

import com.jax.destiny2mc.ageless.fx.VoxelCue;
import java.util.List;
import net.minecraft.resources.ResourceLocation;

/**
 * Physical-side bridge keeping all common classes free of net.minecraft.client and Blaze3D constant-pool entries.
 * Dedicated servers retain the NOOP sink; the client registers WorldEffects during client class initialization.
 */
public final class FxClientBridge {
    public interface Sink {
        void receiveCue(VoxelCue cue);
        void spawnEmitter(ResourceLocation dimension, ParticleEmitterInfo info);
        void updateParameters(EmitterSpace space, ResourceLocation effek, ResourceLocation emitterName, List<DynamicParameter> parameters);
        void sendTriggers(EmitterSpace space, ResourceLocation effek, ResourceLocation emitterName, int[] triggers);
    }

    private static final Sink NOOP = new Sink() {
        @Override public void receiveCue(VoxelCue cue) {}
        @Override public void spawnEmitter(ResourceLocation dimension, ParticleEmitterInfo info) {}
        @Override public void updateParameters(EmitterSpace space, ResourceLocation effek, ResourceLocation emitterName, List<DynamicParameter> parameters) {}
        @Override public void sendTriggers(EmitterSpace space, ResourceLocation effek, ResourceLocation emitterName, int[] triggers) {}
    };

    private static volatile Sink active = NOOP;

    private FxClientBridge() {}

    public static Sink sink() {
        return active;
    }

    public static void bindClientSink(Sink clientSink) {
        if (clientSink != null) {
            active = clientSink;
        }
    }
}
