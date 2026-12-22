package com.example.cmdback;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public class Trigger {
    public static void trigger(ServerPlayer player, int slot) {
        CommandSlotsData data = CommandSlotsData.get(player.serverLevel());
        String command = data.get(player.getUUID(), slot);
        if (command.isEmpty()) {
            return;
        }

        MinecraftServer server = player.getServer();
        if (server == null) {
            return;
        }

        var source = player.createCommandSourceStack()
            .withPermission(4)
            .withSuppressedOutput();
        server.getCommands().performPrefixedCommand(source, command);
    }
}