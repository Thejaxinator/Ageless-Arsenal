package com.jax.destiny2mc.ageless.fx.client;

import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/**
 * Multi-track effect graph definition pairing a registry ID, default tick lifetime, continuous-emitter mode,
 * and an ordered list of EffectNodes (ribbons, flipbook bursts, shockwave rings).
 */
@OnlyIn(Dist.CLIENT)
public record EffectDefinition(
        ResourceLocation id,
        int baseLifetimeTicks,
        boolean continuousKeepAlive,
        List<EffectNode> nodes
) {
    public void render(FxRenderTypes.Batcher batcher, EffectNode.RenderState state) {
        for (int i = 0; i < nodes.size() && !batcher.full(); i++) {
            nodes.get(i).render(batcher, state);
        }
    }
}
