package com.adminlogger.util;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.function.Predicate;

/** Calls that change between Minecraft versions. Ports should only need to touch this class. */
public final class MinecraftCompat {
    private MinecraftCompat() {
    }

    public static Predicate<CommandSourceStack> requiresGameMaster() {
        return Commands.hasPermission(Commands.LEVEL_GAMEMASTERS);
    }

    public static boolean isOperator(MinecraftServer server, ServerPlayer player) {
        return server.getPlayerList().isOp(player.nameAndId());
    }

    public static String id(ResourceKey<?> key) {
        return key.identifier().toString();
    }
}
