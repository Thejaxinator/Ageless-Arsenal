package com.jax.destiny2mc;

import com.jax.destiny2mc.attachment.ModAttachments;
import com.jax.destiny2mc.cleanroom.arsenal.ArsenalCombatHook;
import com.jax.destiny2mc.cleanroom.component.CleanroomRegistries;
import com.jax.destiny2mc.client.ClientForgeEvents;
import com.jax.destiny2mc.client.ClientModEvents;
import com.jax.destiny2mc.progression.ProgressionComponents;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = "destiny2mc")
public class Destiny2McMod {
    public Destiny2McMod(IEventBus iEventBus) {
        ModRegistries.BLOCKS.register(iEventBus);
        ModRegistries.ITEMS.register(iEventBus);
        ModRegistries.BLOCK_ENTITIES.register(iEventBus);
        ModRegistries.ENTITIES.register(iEventBus);
        ModRegistries.TABS.register(iEventBus);
        ModAttachments.register(iEventBus);
        CleanroomRegistries.register(iEventBus);
        ProgressionComponents.register(iEventBus);
        ArsenalCombatHook.install();
        iEventBus.register(ModBusEvents.class);
        NeoForge.EVENT_BUS.register(CommonForgeEvents.class);

        if (FMLEnvironment.dist == Dist.CLIENT) {
            ClientModEvents.initCleanroomClient();
            iEventBus.register(ClientModEvents.class);
            NeoForge.EVENT_BUS.register(ClientForgeEvents.class);
        }
    }
}
