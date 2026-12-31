package com.adminlogger.logging;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AsyncLogWriterTest {
    private static final long NO_LIMIT = Long.MAX_VALUE;

    @TempDir
    Path directory;

    private final List<Path> failures = new CopyOnWriteArrayList<>();
    private final AsyncLogWriter writer = new AsyncLogWriter((path, error) -> failures.add(path));

    @Test
    void keepsOrderAndCreatesFolders() throws IOException {
        Path file = directory.resolve("Steve/2026-12-30-blocks.log");
        List<String> expected = new ArrayList<>();
        for (int i = 0; i < 20_000; i++) {
            expected.add("line " + i);
            writer.append(file, "line " + i + "\n", NO_LIMIT);
        }
        assertTrue(writer.flush(30, TimeUnit.SECONDS));
        assertEquals(expected, Files.readAllLines(file));
    }

    @Test
    void archivesFileAboveLimit() throws IOException {
        Path file = directory.resolve("2026-12-30-chat.jsonl");
        writer.append(file, "0123456789\n", 5);
        assertTrue(writer.flush(10, TimeUnit.SECONDS));
        writer.append(file, "new\n", 5);
        assertTrue(writer.flush(10, TimeUnit.SECONDS));

        assertEquals("new\n", Files.readString(file));
        try (var files = Files.list(directory)) {
            List<String> archived = files.map(path -> path.getFileName().toString()).filter(name -> name.contains("-archived-")).toList();
            assertEquals(1, archived.size());
            assertTrue(archived.get(0).matches("2026-12-30-chat-archived-\\d+\\.jsonl"), archived.get(0));
        }
    }

    @Test
    void failureInOneFileDoesNotStopOthers() throws IOException {
        Path blocked = directory.resolve("blocked.log");
        Files.createDirectory(blocked);
        Path good = directory.resolve("good.log");
        writer.append(blocked, "x\n", NO_LIMIT);
        writer.append(good, "ok\n", NO_LIMIT);
        assertTrue(writer.flush(10, TimeUnit.SECONDS));
        assertEquals(List.of(blocked), failures);
        assertEquals("ok\n", Files.readString(good));
    }

    @Test
    void submittedTaskSeesEarlierLines() throws Exception {
        Path file = directory.resolve("a.log");
        writer.append(file, "first\n", NO_LIMIT);
        assertEquals("first\n", writer.submit(() -> Files.readString(file)).get(10, TimeUnit.SECONDS));
    }
}
