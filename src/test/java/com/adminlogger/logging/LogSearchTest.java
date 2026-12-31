package com.adminlogger.logging;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LogSearchTest {
    private static final String POSITION = "world:minecraft:overworld x:1 y:64 z:-3";
    private static final Set<String> TYPES = Set.of("blocks", "containers");
    private static final LocalDate SINCE = LocalDate.of(2026, 12, 24);

    @TempDir
    Path directory;

    private void write(String file, String... lines) throws IOException {
        Path path = directory.resolve(file);
        Files.createDirectories(path.getParent());
        Files.write(path, List.of(lines));
    }

    private List<LogSearch.Match> search(int limit) throws IOException {
        return LogSearch.findByPosition(directory, List.of(POSITION), TYPES, SINCE, limit);
    }

    @Test
    void mergesPlayersFormatsAndArchivesInTimeOrder() throws IOException {
        write("Alex/2026-12-30-containers.jsonl",
                "{\"date\":\"2026-12-30\",\"time\":\"09:00:00\",\"type\":\"containers\",\"message\":\"[Alex] opened minecraft:chest at " + POSITION + "\"}");
        write("Steve/2026-12-30-blocks.log",
                "[10:00:00] [blocks] [uuid:0-0] [Steve] broke minecraft:chest at " + POSITION);
        write("Steve/2026-12-29-blocks-archived-123.log",
                "[23:00:00] [blocks] [Steve] placed minecraft:chest at " + POSITION);

        assertEquals(List.of(
                new LogSearch.Match("2026-12-29", "23:00:00", "[Steve] placed minecraft:chest at " + POSITION),
                new LogSearch.Match("2026-12-30", "09:00:00", "[Alex] opened minecraft:chest at " + POSITION),
                new LogSearch.Match("2026-12-30", "10:00:00", "[Steve] broke minecraft:chest at " + POSITION)
        ), search(10));
    }

    @Test
    void ignoresLongerCoordinatesOtherTypesOldFilesAndGlobalIndex() throws IOException {
        write("Steve/2026-12-30-blocks.log", "[10:00:00] [blocks] [Steve] broke minecraft:dirt at " + POSITION + "0");
        write("Steve/2026-12-30-chat.log", "[10:00:00] [chat] [Steve] said: " + POSITION);
        write("Steve/2026-12-23-blocks.log", "[10:00:00] [blocks] [Steve] broke minecraft:dirt at " + POSITION);
        write("_global/2026-12-30-blocks.log", "[10:00:00] [blocks] [Steve] broke minecraft:dirt at " + POSITION);
        assertEquals(List.of(), search(10));
    }

    @Test
    void keepsOnlyTheMostRecent() throws IOException {
        write("Steve/2026-12-30-blocks.log",
                "[10:00:00] [blocks] a " + POSITION, "[10:00:01] [blocks] b " + POSITION, "[10:00:02] [blocks] c " + POSITION);
        assertEquals(List.of("b " + POSITION, "c " + POSITION), search(2).stream().map(LogSearch.Match::message).toList());
    }

    @Test
    void skipsBrokenJsonAndMissingDirectory() throws IOException {
        write("Steve/2026-12-30-blocks.jsonl", "{\"message\":\"" + POSITION, "null " + POSITION);
        assertEquals(List.of(), search(10));
        assertEquals(List.of(), LogSearch.findByPosition(directory.resolve("missing"), List.of(POSITION), TYPES, SINCE, 5));
    }
}
