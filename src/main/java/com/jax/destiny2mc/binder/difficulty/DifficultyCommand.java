package com.jax.destiny2mc.binder.difficulty;

import com.jax.destiny2mc.attachment.PlayerSubclassData;
import com.jax.destiny2mc.network.UpdateSubclassLoadoutPayload;
import com.jax.destiny2mc.subclass.SubclassCombatEngine;
import com.jax.destiny2mc.subclass.SubclassDefinition;
import com.jax.destiny2mc.subclass.SubclassRegistry;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

@EventBusSubscriber(modid = "destiny2mc")
public final class DifficultyCommand {
    private DifficultyCommand() {}

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("ageless")
                .then(Commands.literal("difficulty").executes(c -> {
                    DifficultyNetwork.sync(c.getSource().getPlayerOrException(), true);
                    return 1;
                }))
                .then(Commands.literal("subclass")
                        .then(Commands.literal("unlock")
                                .requires(src -> src.hasPermission(2))
                                .then(Commands.argument("subclass_id", StringArgumentType.word()).executes(c -> {
                                    ServerPlayer p = c.getSource().getPlayerOrException();
                                    String raw = StringArgumentType.getString(c, "subclass_id");
                                    ResourceLocation rl = raw.contains(":")
                                            ? ResourceLocation.parse(raw)
                                            : ResourceLocation.fromNamespaceAndPath("destiny2mc", raw);
                                    SubclassDefinition def = SubclassRegistry.get(rl);
                                    PlayerSubclassData d = SubclassCombatEngine.data(p);
                                    d.unlockSubclass(rl);
                                    SubclassCombatEngine.sync(p, "Unlocked subclass: " + (def != null ? def.displayName() : rl));
                                    c.getSource().sendSuccess(() -> Component.literal("Unlocked subclass: " + rl), false);
                                    return 1;
                                }))))
                .then(Commands.literal("preset")
                        .then(Commands.argument("set", StringArgumentType.word()).executes(c -> {
                            ServerPlayer p = c.getSource().getPlayerOrException();
                            String set = StringArgumentType.getString(c, "set").toUpperCase();
                            int idx = switch (set) {
                                case "B", "2" -> 1;
                                case "C", "3" -> 2;
                                case "D", "4" -> 3;
                                default -> 0;
                            };
                            PlayerSubclassData d = SubclassCombatEngine.data(p);
                            SubclassCombatEngine.handleLoadoutUpdate(p, new UpdateSubclassLoadoutPayload(
                                    UpdateSubclassLoadoutPayload.MODE_LOAD_PRESET, idx,
                                    d.activeSubclass(), d.activeLoadout()));
                            c.getSource().sendSuccess(() -> Component.literal("Loaded Subclass Preset [" + (char) ('A' + idx) + "]."), false);
                            return 1;
                        })))
                .then(Commands.literal("ready")
                        .requires(src -> src.hasPermission(2))
                        .executes(c -> {
                            ServerPlayer p = c.getSource().getPlayerOrException();
                            SubclassCombatEngine.resetAllCooldowns(p);
                            c.getSource().sendSuccess(() -> Component.literal("All Subclass ability, Super, and Transcendence meters charged."), false);
                            return 1;
                        })));
    }
}
