package com.adminlogger.logging;

import com.adminlogger.config.AdminLoggerConfig;
import com.adminlogger.stats.StatsTracker;
import com.adminlogger.util.CollectionFilters;
import com.adminlogger.util.MinecraftFormatters;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import net.minecraft.world.entity.player.Player;
import org.slf4j.Logger;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

public class AuditLogService {
    private static final Gson GSON = new Gson();
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.ROOT);
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss", Locale.ROOT);
    private static final Set<String> POSITION_TYPES = Set.of("blocks", "containers");
    private static final long FLUSH_TIMEOUT_SECONDS = 10;

    private final StatsTracker statsTracker;
    private final AsyncLogWriter writer = new AsyncLogWriter((path, error) -> LOGGER.error("Failed to write {}", path, error));

    public AuditLogService(StatsTracker statsTracker) {
        this.statsTracker = statsTracker;
    }

    public void createLogDirectory() {
        try {
            Files.createDirectories(logDirectory());
            if (AdminLoggerConfig.LOG_GLOBAL_INDEX.get()) {
                Files.createDirectories(logDirectory().resolve("_global"));
            }
        } catch (IOException e) {
            LOGGER.error("Failed to create log directory", e);
        }
    }

    public boolean canLog(Player player) {
        return !CollectionFilters.containsIgnoreCase(AdminLoggerConfig.IGNORED_PLAYERS.get(), MinecraftFormatters.playerName(player))
                && !CollectionFilters.containsIgnoreCase(AdminLoggerConfig.IGNORED_PLAYERS.get(), player.getUUID().toString())
                && !CollectionFilters.containsIgnoreCase(AdminLoggerConfig.IGNORED_WORLDS.get(), MinecraftFormatters.worldName(player.level()));
    }

    public void write(Player player, String action, String type) {
        writeEvent(MinecraftFormatters.playerName(player), player.getUUID(), action, type);
    }

    public void writeEvent(String playerName, UUID playerUuid, String action, String type) {
        LocalDateTime now = LocalDateTime.now();
        String date = DATE_FORMAT.format(now);
        String fileName = date + "-" + type + logFileExtension();
        String logLine = formatLogLine(date, TIME_FORMAT.format(now), playerName, playerUuid, action, type);
        long maxBytes = AdminLoggerConfig.MAX_LOG_SIZE_MB.get() * 1024L * 1024L;

        writer.append(playerDirectory(playerName, playerUuid).resolve(fileName), logLine, maxBytes);
        if (AdminLoggerConfig.LOG_GLOBAL_INDEX.get()) {
            writer.append(logDirectory().resolve("_global").resolve(fileName), logLine, maxBytes);
        }

        statsTracker.record(playerName, type);
    }

    public CompletableFuture<List<LogSearch.Match>> findByPosition(Collection<String> positions, int days, int limit) {
        Path directory = logDirectory();
        LocalDate since = LocalDate.now().minusDays(days - 1L);
        return writer.submit(() -> LogSearch.findByPosition(directory, positions, POSITION_TYPES, since, limit));
    }

    public void flush() {
        if (!writer.flush(FLUSH_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
            LOGGER.warn("Some Admin Logger entries were still pending when the server stopped.");
        }
    }

    public Path logDirectory() {
        return Path.of(AdminLoggerConfig.LOG_DIRECTORY.get().trim());
    }

    private String formatLogLine(String date, String time, String playerName, UUID playerUuid, String action, String type) {
        if (isJsonLogFormat()) {
            JsonObject event = new JsonObject();
            event.addProperty("date", date);
            event.addProperty("time", time);
            event.addProperty("type", type);
            event.addProperty("player", playerName);
            event.addProperty("uuid", playerUuid.toString());
            event.addProperty("message", action);
            return GSON.toJson(event) + System.lineSeparator();
        }

        String uuidPart = AdminLoggerConfig.INCLUDE_PLAYER_UUID.get() ? " [uuid:" + playerUuid + "]" : "";
        return String.format("[%s] [%s]%s %s%n", time, type, uuidPart, action);
    }

    private Path playerDirectory(String playerName, UUID playerUuid) {
        String folderName = AdminLoggerConfig.USE_UUID_FOLDERS.get() ? playerUuid.toString() : safePathSegment(playerName);
        return logDirectory().resolve(folderName);
    }

    private String safePathSegment(String value) {
        return value.replaceAll("[\\\\/:*?\"<>|]", "_");
    }

    private boolean isJsonLogFormat() {
        return "jsonl".equalsIgnoreCase(AdminLoggerConfig.LOG_FORMAT.get());
    }

    private String logFileExtension() {
        return isJsonLogFormat() ? ".jsonl" : ".log";
    }
}
