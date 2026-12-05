package com.jax.destiny2mc.ageless.fx.client;

import com.jax.destiny2mc.ageless.fx.api.ParticleEmitterInfo;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.fml.ModList;

/**
 * Optional zero-dependency soft bridge to ChloePrime/AAAParticles (modid "aaa_particles").
 * If a user installs AAAParticles alongside Ageless Arsenals AND supplies a custom Effekseer package at
 * assets/<namespace>/effeks/<path>.efkpkg (or .efkefc), this bridge plays the native Effekseer asset
 * automatically while falling back seamlessly to our built-in Minecraft-sprite + multi-track renderer.
 */
@OnlyIn(Dist.CLIENT)
public final class AaaModCompat {
    private static Boolean loaded;
    private static Constructor<?> ctorEffek;
    private static Constructor<?> ctorNamed;
    private static Method mPosition;
    private static Method mRotation;
    private static Method mScale;
    private static Method mParam;
    private static Method mAddParticle;

    private AaaModCompat() {}

    public static boolean tryDelegateIfAssetPresent(Level level, ParticleEmitterInfo info) {
        if (!isAaaLoaded() || level == null) {
            return false;
        }
        ResourceLocation id = info.effek();
        var rm = Minecraft.getInstance().getResourceManager();
        ResourceLocation pkg = ResourceLocation.fromNamespaceAndPath(id.getNamespace(), "effeks/" + id.getPath() + ".efkpkg");
        ResourceLocation efc = ResourceLocation.fromNamespaceAndPath(id.getNamespace(), "effeks/" + id.getPath() + ".efkefc");
        if (rm.getResource(pkg).isEmpty() && rm.getResource(efc).isEmpty()) {
            return false;
        }
        try {
            Object nativeInfo = info.hasEmitter()
                    ? ctorNamed.newInstance(id, info.emitter())
                    : ctorEffek.newInstance(id);
            if (info.isPositionSet()) {
                Vec3 p = info.position();
                mPosition.invoke(nativeInfo, p.x, p.y, p.z);
            }
            if (info.isRotationSet()) {
                Vec3 r = info.rotationVec();
                mRotation.invoke(nativeInfo, (float) r.x, (float) r.y, (float) r.z);
            }
            if (info.isScaleSet()) {
                Vec3 s = info.scaleVec();
                mScale.invoke(nativeInfo, (float) s.x, (float) s.y, (float) s.z);
            }
            for (var param : info.parameters()) {
                mParam.invoke(nativeInfo, param.index(), param.value());
            }
            mAddParticle.invoke(null, level, true, nativeInfo);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static boolean isAaaLoaded() {
        if (loaded != null) {
            return loaded;
        }
        if (!ModList.get().isLoaded("aaa_particles")) {
            loaded = false;
            return false;
        }
        try {
            Class<?> infoCls = Class.forName("mod.chloeprime.aaaparticles.api.common.ParticleEmitterInfo");
            Class<?> levelCls = Class.forName("mod.chloeprime.aaaparticles.api.common.AAALevel");
            ctorEffek = infoCls.getConstructor(ResourceLocation.class);
            ctorNamed = infoCls.getConstructor(ResourceLocation.class, ResourceLocation.class);
            mPosition = infoCls.getMethod("position", double.class, double.class, double.class);
            mRotation = infoCls.getMethod("rotation", float.class, float.class, float.class);
            mScale = infoCls.getMethod("scale", float.class, float.class, float.class);
            mParam = infoCls.getMethod("parameter", int.class, float.class);
            mAddParticle = levelCls.getMethod("addParticle", Level.class, boolean.class, infoCls);
            loaded = true;
        } catch (Throwable t) {
            loaded = false;
        }
        return loaded;
    }
}
