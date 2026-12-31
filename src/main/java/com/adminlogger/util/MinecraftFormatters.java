package com.adminlogger.util;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

public final class MinecraftFormatters {
    private MinecraftFormatters() {
    }

    public static String playerName(Player player) {
        return player.getName().getString();
    }

    public static String blockName(BlockState state) {
        return BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
    }

    public static String itemName(ItemStack stack) {
        return itemName(stack, stack.getCount());
    }

    public static String itemName(ItemStack stack, int count) {
        return count + "x " + BuiltInRegistries.ITEM.getKey(stack.getItem());
    }

    /** Item totals sorted by id, for example "3x minecraft:diamond, 64x minecraft:dirt". */
    public static String itemTotals(Container container) {
        Map<String, Integer> totals = new TreeMap<>();
        for (int slot = 0; slot < container.getContainerSize(); slot++) {
            ItemStack stack = container.getItem(slot);
            if (!stack.isEmpty()) {
                totals.merge(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(), stack.getCount(), Integer::sum);
            }
        }
        return totals.entrySet().stream()
                .map(entry -> entry.getValue() + "x " + entry.getKey())
                .collect(Collectors.joining(", "));
    }

    public static String worldName(LevelAccessor level) {
        if (level instanceof Level realLevel) {
            return MinecraftCompat.id(realLevel.dimension());
        }
        return "unknown";
    }

    public static String dimensionName(ResourceKey<Level> dimension) {
        return MinecraftCompat.id(dimension);
    }

    public static String blockPosition(LevelAccessor level, BlockPos pos) {
        return String.format(Locale.ROOT, "world:%s x:%d y:%d z:%d", worldName(level), pos.getX(), pos.getY(), pos.getZ());
    }

    public static String entityPosition(Entity entity) {
        return position(entity.level(), entity.getX(), entity.getY(), entity.getZ());
    }

    public static String position(LevelAccessor level, double x, double y, double z) {
        return String.format(Locale.ROOT, "world:%s x:%.2f y:%.2f z:%.2f", worldName(level), x, y, z);
    }

    public static boolean isServerSide(LevelAccessor level) {
        return !(level instanceof Level realLevel) || !realLevel.isClientSide();
    }
}
