package com.jax.destiny2mc.attachment;

import java.util.function.Supplier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Registers NeoForge 1.21.1 AttachmentTypes for Ageless Arsenal.
 */
public final class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, "destiny2mc");

    public static final Supplier<AttachmentType<PlayerSubclassData>> PLAYER_SUBCLASS =
            ATTACHMENT_TYPES.register("player_subclass", () ->
                    AttachmentType.builder(PlayerSubclassData::new)
                            .serialize(PlayerSubclassData.CODEC)
                            .copyOnDeath()
                            .build());

    private ModAttachments() {}

    public static void register(IEventBus modBus) {
        ATTACHMENT_TYPES.register(modBus);
    }
}
