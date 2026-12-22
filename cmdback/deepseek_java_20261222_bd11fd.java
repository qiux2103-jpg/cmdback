package com.example.cmdback;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

public class ModCommands {
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
            Commands.literal("cmdback")
                .then(Commands.literal("set")
                    .then(Commands.argument("slot", IntegerArgumentType.integer(1, 3))
                        .then(Commands.argument("command", StringArgumentType.greedyString())
                            .executes(ctx -> {
                                ServerPlayer player = ctx.getSource().getPlayerOrException();
                                int slot = IntegerArgumentType.getInteger(ctx, "slot") - 1;
                                String cmd = StringArgumentType.getString(ctx, "command");
                                if (cmd.startsWith("/")) {
                                    cmd = cmd.substring(1);
                                }
                                CommandSlotsData.get(player.serverLevel()).set(player.getUUID(), slot, cmd);
                                ctx.getSource().sendSuccess(() -> Component.literal("已存入槽位 " + (slot + 1)), false);
                                return 1;
                            }))))
                .then(Commands.literal("clear")
                    .then(Commands.argument("slot", IntegerArgumentType.integer(1, 3))
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            int slot = IntegerArgumentType.getInteger(ctx, "slot") - 1;
                            CommandSlotsData.get(player.serverLevel()).set(player.getUUID(), slot, "");
                            ctx.getSource().sendSuccess(() -> Component.literal("已清空槽位 " + (slot + 1)), false);
                            return 1;
                        })))
                .then(Commands.literal("breakblocks")
                    .then(Commands.argument("value", BoolArgumentType.bool())
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            boolean value = BoolArgumentType.getBool(ctx, "value");
                            CommandSlotsData.get(player.serverLevel()).setBreakBlocks(value);
                            ctx.getSource().sendSuccess(
                                () -> Component.literal("冲击波破坏方块: " + (value ? "开启" : "关闭")),
                                false
                            );
                            return 1;
                        })))
                .then(Commands.literal("loop")
                    .then(Commands.literal("toggle")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            CommandSlotsData data = CommandSlotsData.get(player.serverLevel());
                            data.setLoopEnabled(!data.isLoopEnabled());
                            ctx.getSource().sendSuccess(
                                () -> Component.literal("循环触发: " + (data.isLoopEnabled() ? "开启" : "关闭")),
                                false
                            );
                            return 1;
                        }))
                    .then(Commands.argument("value", BoolArgumentType.bool())
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            boolean value = BoolArgumentType.getBool(ctx, "value");
                            CommandSlotsData.get(player.serverLevel()).setLoopEnabled(value);
                            ctx.getSource().sendSuccess(
                                () -> Component.literal("循环触发: " + (value ? "开启" : "关闭")),
                                false
                            );
                            return 1;
                        })))
                .then(Commands.literal("awakencooldown")
                    .then(Commands.argument("seconds", IntegerArgumentType.integer(10, 3600))
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            int sec = IntegerArgumentType.getInteger(ctx, "seconds");
                            CommandSlotsData data = CommandSlotsData.get(player.serverLevel());
                            data.setAwakenCooldownSeconds(sec);
                            ctx.getSource().sendSuccess(
                                () -> Component.literal("觉醒技冷却已设置为 " + sec + " 秒"),
                                false
                            );
                            return 1;
                        })))
        );
    }
}