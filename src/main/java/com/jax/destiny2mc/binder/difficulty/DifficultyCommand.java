package com.jax.destiny2mc.binder.difficulty;

import com.jax.destiny2mc.binder.BinderState;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

@EventBusSubscriber(modid = "destiny2mc")
public final class DifficultyCommand {
    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("ageless")
                .then(Commands.literal("difficulty").executes(c -> {
                    DifficultyNetwork.sync(c.getSource().getPlayerOrException(), true);
                    return 1;
                }))
                .then(Commands.literal("equip")
                        .then(Commands.argument("slot", IntegerArgumentType.integer(1, 6))
                                .then(Commands.argument("ability_id", StringArgumentType.word()).executes(c -> {
                                    ServerPlayer p = c.getSource().getPlayerOrException();
                                    int slot = IntegerArgumentType.getInteger(c, "slot") - 1;
                                    String id = StringArgumentType.getString(c, "ability_id");
                                    String msg = BinderState.equip(p, "clear".equalsIgnoreCase(id) ? "" : id, slot);
                                    BinderState.syncPlayer(p);
                                    c.getSource().sendSuccess(() -> Component.literal(msg), false);
                                    return 1;
                                }))))
                .then(Commands.literal("unlock")
                        .requires(src -> src.hasPermission(2))
                        .then(Commands.argument("ability_id", StringArgumentType.word()).executes(c -> {
                            ServerPlayer p = c.getSource().getPlayerOrException();
                            String id = StringArgumentType.getString(c, "ability_id");
                            BinderState.grantUnlockDirect(p, id);
                            c.getSource().sendSuccess(() -> Component.literal("Unlocked ability: " + id), false);
                            return 1;
                        })))
                .then(Commands.literal("upgrade")
                        .then(Commands.argument("ability_id", StringArgumentType.word()).executes(c -> {
                            ServerPlayer p = c.getSource().getPlayerOrException();
                            String id = StringArgumentType.getString(c, "ability_id");
                            String msg = BinderState.upgrade(p, id);
                            BinderState.syncPlayer(p);
                            c.getSource().sendSuccess(() -> Component.literal(msg), false);
                            return 1;
                        })))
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
                            String msg = BinderState.loadPresetOnTheFly(p, idx);
                            BinderState.syncPlayer(p);
                            if (msg != null) c.getSource().sendSuccess(() -> Component.literal(msg), false);
                            return 1;
                        })))
                .then(Commands.literal("ready")
                        .requires(src -> src.hasPermission(2))
                        .executes(c -> {
                            ServerPlayer p = c.getSource().getPlayerOrException();
                            BinderState.resetAllCooldowns(p);
                            c.getSource().sendSuccess(() -> Component.literal("All ability and Super cooldowns refreshed."), false);
                            return 1;
                        })));
    }
}
