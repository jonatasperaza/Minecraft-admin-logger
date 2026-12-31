package com.adminlogger.command;

import com.adminlogger.i18n.LanguageService;
import com.adminlogger.logging.AuditLogService;
import com.adminlogger.logging.LogSearch;
import com.adminlogger.util.MinecraftFormatters;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.logging.LogUtils;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;

/** Shows who changed a block or container, using the log files. */
final class LookupCommand {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int DEFAULT_DAYS = 7;
    private static final int MAX_DAYS = 365;
    private static final int MAX_RESULTS = 10;
    private static final double REACH = 20.0;

    private final LanguageService languageService;
    private final AuditLogService logService;

    LookupCommand(LanguageService languageService, AuditLogService logService) {
        this.languageService = languageService;
        this.logService = logService;
    }

    LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal("lookup")
                .executes(context -> lookupTarget(context.getSource()))
                .then(Commands.argument("pos", BlockPosArgument.blockPos())
                        .executes(context -> lookup(context.getSource(), BlockPosArgument.getBlockPos(context, "pos"), DEFAULT_DAYS))
                        .then(Commands.argument("days", IntegerArgumentType.integer(1, MAX_DAYS))
                                .executes(context -> lookup(
                                        context.getSource(),
                                        BlockPosArgument.getBlockPos(context, "pos"),
                                        IntegerArgumentType.getInteger(context, "days")
                                ))));
    }

    private int lookupTarget(CommandSourceStack source) throws CommandSyntaxException {
        HitResult hit = source.getPlayerOrException().pick(REACH, 1.0F, false);
        if (hit.getType() != HitResult.Type.BLOCK || !(hit instanceof BlockHitResult blockHit)) {
            source.sendFailure(Component.literal(languageService.message("lookup.no_target")));
            return 0;
        }
        return lookup(source, blockHit.getBlockPos(), DEFAULT_DAYS);
    }

    private int lookup(CommandSourceStack source, BlockPos pos, int days) {
        ServerLevel level = source.getLevel();
        String position = MinecraftFormatters.blockPosition(level, pos);

        logService.findByPosition(positions(level, pos), days, MAX_RESULTS).whenComplete((matches, error) ->
                source.getServer().execute(() -> {
                    if (error != null) {
                        LOGGER.error("Failed to search Admin Logger files", error);
                        source.sendFailure(Component.literal(languageService.message("lookup.failed")));
                    } else {
                        sendResults(source, position, days, matches);
                    }
                }));
        return Command.SINGLE_SUCCESS;
    }

    private void sendResults(CommandSourceStack source, String position, int days, List<LogSearch.Match> matches) {
        if (matches.isEmpty()) {
            send(source, languageService.message("lookup.none", position, days));
            return;
        }

        send(source, languageService.message("lookup.header", position, days));
        for (LogSearch.Match match : matches) {
            send(source, match.date() + " " + match.time() + " " + match.message());
        }
    }

    private static void send(CommandSourceStack source, String text) {
        source.sendSuccess(() -> Component.literal(text), false);
    }

    /** A double chest is logged at the half the player clicked, so both halves are searched. */
    private static List<String> positions(ServerLevel level, BlockPos pos) {
        List<String> positions = new ArrayList<>();
        positions.add(MinecraftFormatters.blockPosition(level, pos));
        if (level.isLoaded(pos)) {
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof ChestBlock && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
                positions.add(MinecraftFormatters.blockPosition(level, pos.relative(ChestBlock.getConnectedDirection(state))));
            }
        }
        return positions;
    }
}
