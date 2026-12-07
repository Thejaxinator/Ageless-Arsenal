package com.jax.destiny2mc.subclass;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

/**
 * Per-subclass equipped loadout stored inside PlayerSubclassData.
 * Enforces max 2 unique Aspects and max 5 unique Fragments (further capped by Aspect fragmentSlots).
 */
public record SubclassLoadout(
        ResourceLocation superId,
        ResourceLocation classAbilityId,
        ResourceLocation jumpId,
        ResourceLocation meleeId,
        ResourceLocation grenadeId,
        ResourceLocation transcendentGrenadeId,
        List<ResourceLocation> aspects,
        List<ResourceLocation> fragments
) {
    public static final ResourceLocation EMPTY_ID = ResourceLocation.fromNamespaceAndPath("destiny2mc", "none");

    public static final Codec<SubclassLoadout> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            ResourceLocation.CODEC.fieldOf("super").forGetter(SubclassLoadout::superId),
            ResourceLocation.CODEC.fieldOf("class_ability").forGetter(SubclassLoadout::classAbilityId),
            ResourceLocation.CODEC.fieldOf("jump").forGetter(SubclassLoadout::jumpId),
            ResourceLocation.CODEC.fieldOf("melee").forGetter(SubclassLoadout::meleeId),
            ResourceLocation.CODEC.fieldOf("grenade").forGetter(SubclassLoadout::grenadeId),
            ResourceLocation.CODEC.optionalFieldOf("transcendent_grenade", EMPTY_ID).forGetter(SubclassLoadout::transcendentGrenadeId),
            ResourceLocation.CODEC.listOf().optionalFieldOf("aspects", List.of()).forGetter(SubclassLoadout::aspects),
            ResourceLocation.CODEC.listOf().optionalFieldOf("fragments", List.of()).forGetter(SubclassLoadout::fragments)
    ).apply(inst, SubclassLoadout::new));

    public static final StreamCodec<ByteBuf, SubclassLoadout> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public SubclassLoadout decode(ByteBuf buf) {
            ResourceLocation sup = ResourceLocation.STREAM_CODEC.decode(buf);
            ResourceLocation cls = ResourceLocation.STREAM_CODEC.decode(buf);
            ResourceLocation jmp = ResourceLocation.STREAM_CODEC.decode(buf);
            ResourceLocation mel = ResourceLocation.STREAM_CODEC.decode(buf);
            ResourceLocation grn = ResourceLocation.STREAM_CODEC.decode(buf);
            ResourceLocation tGrn = ResourceLocation.STREAM_CODEC.decode(buf);
            int aSize = Math.clamp(ByteBufCodecs.VAR_INT.decode(buf), 0, 2);
            List<ResourceLocation> asp = new ArrayList<>(aSize);
            for (int i = 0; i < aSize; i++) {
                asp.add(ResourceLocation.STREAM_CODEC.decode(buf));
            }
            int fSize = Math.clamp(ByteBufCodecs.VAR_INT.decode(buf), 0, 5);
            List<ResourceLocation> frg = new ArrayList<>(fSize);
            for (int i = 0; i < fSize; i++) {
                frg.add(ResourceLocation.STREAM_CODEC.decode(buf));
            }
            return new SubclassLoadout(sup, cls, jmp, mel, grn, tGrn, asp, frg);
        }

        @Override
        public void encode(ByteBuf buf, SubclassLoadout val) {
            ResourceLocation.STREAM_CODEC.encode(buf, val.superId());
            ResourceLocation.STREAM_CODEC.encode(buf, val.classAbilityId());
            ResourceLocation.STREAM_CODEC.encode(buf, val.jumpId());
            ResourceLocation.STREAM_CODEC.encode(buf, val.meleeId());
            ResourceLocation.STREAM_CODEC.encode(buf, val.grenadeId());
            ResourceLocation.STREAM_CODEC.encode(buf, val.transcendentGrenadeId());
            List<ResourceLocation> asp = val.aspects();
            ByteBufCodecs.VAR_INT.encode(buf, Math.min(2, asp.size()));
            for (int i = 0; i < Math.min(2, asp.size()); i++) {
                ResourceLocation.STREAM_CODEC.encode(buf, asp.get(i));
            }
            List<ResourceLocation> frg = val.fragments();
            ByteBufCodecs.VAR_INT.encode(buf, Math.min(5, frg.size()));
            for (int i = 0; i < Math.min(5, frg.size()); i++) {
                ResourceLocation.STREAM_CODEC.encode(buf, frg.get(i));
            }
        }
    };

    public SubclassLoadout {
        Objects.requireNonNull(superId, "superId");
        Objects.requireNonNull(classAbilityId, "classAbilityId");
        Objects.requireNonNull(jumpId, "jumpId");
        Objects.requireNonNull(meleeId, "meleeId");
        Objects.requireNonNull(grenadeId, "grenadeId");
        transcendentGrenadeId = transcendentGrenadeId == null ? EMPTY_ID : transcendentGrenadeId;
        aspects = deduplicateCapped(aspects, 2);
        fragments = deduplicateCapped(fragments, 5);
    }

    private static List<ResourceLocation> deduplicateCapped(List<ResourceLocation> raw, int max) {
        if (raw == null || raw.isEmpty()) return List.of();
        LinkedHashSet<ResourceLocation> unique = new LinkedHashSet<>();
        for (ResourceLocation rl : raw) {
            if (rl != null && !EMPTY_ID.equals(rl)) {
                unique.add(rl);
                if (unique.size() >= max) break;
            }
        }
        return List.copyOf(unique);
    }

    public boolean hasAspect(String path) {
        for (ResourceLocation rl : aspects) {
            if (rl.getPath().equals(path)) return true;
        }
        return false;
    }

    public boolean hasFragment(String path) {
        for (ResourceLocation rl : fragments) {
            if (rl.getPath().equals(path)) return true;
        }
        return false;
    }
}
