package com.jax.destiny2mc.ageless.fx.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Dual-pass Blaze3D particle RenderTypes (Translucent Shaded Body + Additive Emissive Core)
 * using DefaultVertexFormat.PARTICLE + GameRenderer::getParticleShader with GL_NEAREST crisp pixel-art
 * textures, COLOR_WRITE depth-masking, and fullbright 0xF000F0 lightmaps for Vanilla, Sodium, and Iris bloom.
 */
@OnlyIn(Dist.CLIENT)
public final class FxRenderTypes extends RenderType {
    private static final int FULLBRIGHT = 0xF000F0;
    private static final Map<ResourceLocation, RenderType> TRANSLUCENT_CACHE = new ConcurrentHashMap<>();
    private static final Map<ResourceLocation, RenderType> ADDITIVE_CACHE = new ConcurrentHashMap<>();
    private static final List<RenderType> ACTIVE_TYPES = new ArrayList<>();

    private FxRenderTypes(String name) {
        super(name, DefaultVertexFormat.PARTICLE, VertexFormat.Mode.QUADS, 4096, false, true, () -> {}, () -> {});
    }

    public static RenderType translucent(ResourceLocation texture) {
        return TRANSLUCENT_CACHE.computeIfAbsent(texture, tex -> {
            RenderType type = create(
                    "ageless_fx_translucent_" + tex.getPath().replace('/', '_'),
                    DefaultVertexFormat.PARTICLE,
                    VertexFormat.Mode.QUADS,
                    16384,
                    false,
                    true,
                    CompositeState.builder()
                            .setShaderState(new RenderStateShard.ShaderStateShard(GameRenderer::getParticleShader))
                            .setTextureState(new RenderStateShard.TextureStateShard(tex, false, false))
                            .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                            .setLightmapState(LIGHTMAP)
                            .setDepthTestState(LEQUAL_DEPTH_TEST)
                            .setWriteMaskState(COLOR_WRITE)
                            .setCullState(NO_CULL)
                            .setOutputState(PARTICLES_TARGET)
                            .createCompositeState(false)
            );
            synchronized (ACTIVE_TYPES) {
                ACTIVE_TYPES.add(type);
            }
            return type;
        });
    }

    public static RenderType additive(ResourceLocation texture) {
        return ADDITIVE_CACHE.computeIfAbsent(texture, tex -> {
            RenderType type = create(
                    "ageless_fx_additive_" + tex.getPath().replace('/', '_'),
                    DefaultVertexFormat.PARTICLE,
                    VertexFormat.Mode.QUADS,
                    16384,
                    false,
                    false,
                    CompositeState.builder()
                            .setShaderState(new RenderStateShard.ShaderStateShard(GameRenderer::getParticleShader))
                            .setTextureState(new RenderStateShard.TextureStateShard(tex, false, false))
                            .setTransparencyState(ADDITIVE_TRANSPARENCY)
                            .setLightmapState(LIGHTMAP)
                            .setDepthTestState(LEQUAL_DEPTH_TEST)
                            .setWriteMaskState(COLOR_WRITE)
                            .setCullState(NO_CULL)
                            .setOutputState(PARTICLES_TARGET)
                            .createCompositeState(false)
            );
            synchronized (ACTIVE_TYPES) {
                ACTIVE_TYPES.add(type);
            }
            return type;
        });
    }

    public static void flushAll(MultiBufferSource.BufferSource buffers) {
        synchronized (ACTIVE_TYPES) {
            for (int i = 0; i < ACTIVE_TYPES.size(); i++) {
                buffers.endBatch(ACTIVE_TYPES.get(i));
            }
        }
    }

    /**
     * Stateful pass batcher enforcing a deterministic quad budget across billboards, ribbons, and shockwave rings.
     */
    public static final class Batcher {
        private final MultiBufferSource buffers;
        private final Matrix4f pose;
        private final Vec3 camRight;
        private final Vec3 camUp;
        private final Vec3 camLook;
        private final int maxQuads;
        private int quads;

        public Batcher(MultiBufferSource buffers, Matrix4f pose, Camera camera, int maxQuads) {
            this.buffers = buffers;
            this.pose = pose;
            Vector3f left = camera.getLeftVector();
            Vector3f up = camera.getUpVector();
            Vector3f look = camera.getLookVector();
            this.camRight = new Vec3(-left.x(), -left.y(), -left.z());
            this.camUp = new Vec3(up.x(), up.y(), up.z());
            this.camLook = new Vec3(look.x(), look.y(), look.z());
            this.maxQuads = maxQuads;
        }

        public Batcher(MultiBufferSource buffers, Matrix4f pose, Vec3 camRight, Vec3 camUp, Vec3 camLook, int maxQuads) {
            this.buffers = buffers;
            this.pose = pose;
            this.camRight = camRight;
            this.camUp = camUp;
            this.camLook = camLook;
            this.maxQuads = maxQuads;
        }

        public boolean full() {
            return quads >= maxQuads;
        }

        public int quads() {
            return quads;
        }

        public Vec3 camLook() {
            return camLook;
        }

        /** Camera-facing pixel-art flipbook sprite with optional 2D roll rotation. */
        public void flipbookBillboard(
                FxTextures.Flipbook flipbook,
                boolean additive,
                Vec3 center,
                double halfSize,
                double rollRad,
                int frame,
                int rgb,
                int alpha
        ) {
            if (full() || alpha < 2 || halfSize < 1.0e-4) {
                return;
            }
            int f = Math.clamp(frame, 0, flipbook.frames() - 1);
            float v0 = (float) f / flipbook.frames();
            float v1 = (float) (f + 1) / flipbook.frames();

            double cr = Math.cos(rollRad), sr = Math.sin(rollRad);
            Vec3 rAxis = camRight.scale(cr * halfSize).add(camUp.scale(sr * halfSize));
            Vec3 uAxis = camUp.scale(cr * halfSize).subtract(camRight.scale(sr * halfSize));

            RenderType type = additive ? additive(flipbook.texture()) : translucent(flipbook.texture());
            emitQuad(buffers.getBuffer(type), center, rAxis, uAxis, 0.0f, v0, 1.0f, v1, rgb, alpha);
        }

        /** Velocity-aligned stretched spark/streak sprite oriented along its travel vector and facing the camera. */
        public void stretchedBillboard(
                FxTextures.Flipbook flipbook,
                boolean additive,
                Vec3 center,
                Vec3 velocityDir,
                double halfLength,
                double halfWidth,
                int frame,
                int rgb,
                int alpha
        ) {
            if (full() || alpha < 2 || halfWidth < 1.0e-4 || halfLength < 1.0e-4) {
                return;
            }
            double lenSqr = velocityDir.lengthSqr();
            Vec3 longAxis = lenSqr < 1.0e-8 ? camRight : velocityDir.scale(1.0 / Math.sqrt(lenSqr));
            // Camera-crossed perpendicular axis so streaks never vanish edge-on
            Vec3 toCam = center.lengthSqr() < 1.0e-6 ? camLook.scale(-1.0) : center.scale(-1.0).normalize();
            Vec3 side = longAxis.cross(toCam);
            if (side.lengthSqr() < 1.0e-6) {
                side = camUp;
            } else {
                side = side.normalize();
            }

            int f = Math.clamp(frame, 0, flipbook.frames() - 1);
            float v0 = (float) f / flipbook.frames();
            float v1 = (float) (f + 1) / flipbook.frames();

            RenderType type = additive ? additive(flipbook.texture()) : translucent(flipbook.texture());
            emitQuad(
                    buffers.getBuffer(type),
                    center,
                    longAxis.scale(halfLength),
                    side.scale(halfWidth),
                    0.0f, v0, 1.0f, v1,
                    rgb, alpha
            );
        }

        /** Oriented planar quad (e.g., ground or impact-normal pixel-art shockwave/telegraph ring). */
        public void planarSprite(
                ResourceLocation texture,
                boolean additive,
                Vec3 center,
                Vec3 axisA,
                Vec3 axisB,
                double halfExtent,
                int rgb,
                int alpha
        ) {
            if (full() || alpha < 2 || halfExtent < 1.0e-4) {
                return;
            }
            RenderType type = additive ? additive(texture) : translucent(texture);
            emitQuad(
                    buffers.getBuffer(type),
                    center,
                    axisA.scale(halfExtent),
                    axisB.scale(halfExtent),
                    0.0f, 0.0f, 1.0f, 1.0f,
                    rgb, alpha
            );
        }

        /**
         * Single camera-crossed ribbon segment between p0 and p1 with independent start/end half-widths
         * and UV coordinates inside ribbon_beam.png's 4-strip atlas.
         */
        public void ribbonSegment(
                ResourceLocation texture,
                boolean additive,
                Vec3 p0,
                Vec3 p1,
                double halfWidth0,
                double halfWidth1,
                float u0,
                float u1,
                int stripBand,
                int rgb0,
                int alpha0,
                int rgb1,
                int alpha1
        ) {
            if (full() || (alpha0 < 2 && alpha1 < 2)) {
                return;
            }
            Vec3 seg = p1.subtract(p0);
            double segLenSqr = seg.lengthSqr();
            if (segLenSqr < 1.0e-8) {
                return;
            }
            Vec3 dir = seg.scale(1.0 / Math.sqrt(segLenSqr));
            Vec3 mid = p0.add(p1).scale(0.5);
            Vec3 toCam = mid.lengthSqr() < 1.0e-6 ? camLook.scale(-1.0) : mid.scale(-1.0).normalize();
            Vec3 side = dir.cross(toCam);
            if (side.lengthSqr() < 1.0e-6) {
                side = Basis.fromForward(dir).right();
            } else {
                side = side.normalize();
            }

            int band = Math.clamp(stripBand, 0, 3);
            float v0 = band * 0.25f + 0.002f;
            float v1 = (band + 1) * 0.25f - 0.002f;

            Vec3 s0 = side.scale(halfWidth0);
            Vec3 s1 = side.scale(halfWidth1);

            RenderType type = additive ? additive(texture) : translucent(texture);
            VertexConsumer vc = buffers.getBuffer(type);
            quads++;

            int r0 = (rgb0 >> 16) & 255, g0 = (rgb0 >> 8) & 255, b0 = rgb0 & 255;
            int r1 = (rgb1 >> 16) & 255, g1 = (rgb1 >> 8) & 255, b1 = rgb1 & 255;
            int a0 = Math.clamp(alpha0, 0, 255), a1 = Math.clamp(alpha1, 0, 255);

            vertex(vc, p0.subtract(s0), u0, v1, r0, g0, b0, a0);
            vertex(vc, p1.subtract(s1), u1, v1, r1, g1, b1, a1);
            vertex(vc, p1.add(s1), u1, v0, r1, g1, b1, a1);
            vertex(vc, p0.add(s0), u0, v0, r0, g0, b0, a0);
        }

        private void emitQuad(
                VertexConsumer vc,
                Vec3 center,
                Vec3 rAxis,
                Vec3 uAxis,
                float u0,
                float v0,
                float u1,
                float v1,
                int rgb,
                int alpha
        ) {
            quads++;
            int r = (rgb >> 16) & 255;
            int g = (rgb >> 8) & 255;
            int b = rgb & 255;
            int a = Math.clamp(alpha, 0, 255);

            Vec3 bl = center.subtract(rAxis).subtract(uAxis);
            Vec3 br = center.add(rAxis).subtract(uAxis);
            Vec3 tr = center.add(rAxis).add(uAxis);
            Vec3 tl = center.subtract(rAxis).add(uAxis);

            vertex(vc, bl, u0, v1, r, g, b, a);
            vertex(vc, br, u1, v1, r, g, b, a);
            vertex(vc, tr, u1, v0, r, g, b, a);
            vertex(vc, tl, u0, v0, r, g, b, a);
        }

        private void vertex(VertexConsumer vc, Vec3 pos, float u, float v, int r, int g, int b, int a) {
            vc.addVertex(pose, (float) pos.x, (float) pos.y, (float) pos.z)
                    .setUv(u, v)
                    .setColor(r, g, b, a)
                    .setLight(FULLBRIGHT);
        }
    }
}
