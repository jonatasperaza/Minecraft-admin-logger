package com.adminlogger.util;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.function.Predicate;

/** Calls that change between Minecraft versions. Ports should only need to touch this class. */
public final class MinecraftCompat {
    private MinecraftCompat() {
    }

    public static Predicate<CommandSourceStack> requiresGameMaster() {
        return source -> source.hasPermission(2);
    }

    public static boolean isOperator(MinecraftServer server, ServerPlayer player) {
        return server.getPlayerList().isOp(player.getGameProfile());
    }

    public static String id(ResourceKey<?> key) {
        return key.location().toString();
    }
}
