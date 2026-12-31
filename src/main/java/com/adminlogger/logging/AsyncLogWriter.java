package com.adminlogger.logging;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.BiConsumer;

/**
 * Writes log lines on a single background thread, in the order they were queued.
 * When the queue is full, callers wait instead of losing audit records.
 */
public final class AsyncLogWriter {
    private static final int QUEUE_CAPACITY = 100_000;
    private static final int MAX_BATCH = 4_096;

    private sealed interface Job permits Line, Task {
    }

    private record Line(Path path, String text, long maxBytes) implements Job {
    }

    private record Task(Runnable action) implements Job {
    }

    private static final class PendingFile {
        private final StringBuilder text = new StringBuilder();
        private long maxBytes;
    }

    private final BlockingQueue<Job> queue = new ArrayBlockingQueue<>(QUEUE_CAPACITY);
    private final BiConsumer<Path, IOException> errorHandler;

    public AsyncLogWriter(BiConsumer<Path, IOException> errorHandler) {
        this.errorHandler = errorHandler;
        Thread thread = new Thread(this::run, "AdminLogger Writer");
        thread.setDaemon(true);
        thread.start();
    }

    public void append(Path path, String line, long maxBytes) {
        enqueue(new Line(path, line, maxBytes));
    }

    /** Runs after every line queued so far has been written. */
    public <T> CompletableFuture<T> submit(Callable<T> callable) {
        CompletableFuture<T> future = new CompletableFuture<>();
        enqueue(new Task(() -> {
            try {
                future.complete(callable.call());
            } catch (Exception e) {
                future.completeExceptionally(e);
            }
        }));
        return future;
    }

    /** Returns false if the pending lines could not be written within the timeout. */
    public boolean flush(long timeout, TimeUnit unit) {
        try {
            submit(() -> true).get(timeout, unit);
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        } catch (ExecutionException | TimeoutException e) {
            return false;
        }
    }

    private void enqueue(Job job) {
        boolean interrupted = false;
        while (true) {
            try {
                queue.put(job);
                break;
            } catch (InterruptedException e) {
                interrupted = true;
            }
        }
        if (interrupted) {
            Thread.currentThread().interrupt();
        }
    }

    private void run() {
        List<Job> batch = new ArrayList<>();
        Map<Path, PendingFile> pending = new LinkedHashMap<>();
        while (true) {
            try {
                batch.add(queue.take());
            } catch (InterruptedException e) {
                continue;
            }
            queue.drainTo(batch, MAX_BATCH);

            for (Job job : batch) {
                if (job instanceof Line line) {
                    PendingFile file = pending.computeIfAbsent(line.path(), path -> new PendingFile());
                    file.text.append(line.text());
                    file.maxBytes = line.maxBytes();
                } else if (job instanceof Task task) {
                    writePending(pending);
                    task.action().run();
                }
            }
            writePending(pending);
            batch.clear();
        }
    }

    private void writePending(Map<Path, PendingFile> pending) {
        pending.forEach((path, file) -> {
            try {
                write(path, file);
            } catch (IOException e) {
                errorHandler.accept(path, e);
            }
        });
        pending.clear();
    }

    private static void write(Path path, PendingFile file) throws IOException {
        Files.createDirectories(path.toAbsolutePath().getParent());
        if (Files.exists(path) && Files.size(path) > file.maxBytes) {
            Files.move(path, archivePath(path), StandardCopyOption.REPLACE_EXISTING);
        }

        try (BufferedWriter writer = Files.newBufferedWriter(
                path,
                StandardCharsets.UTF_8,
                StandardOpenOption.CREATE,
                StandardOpenOption.APPEND
        )) {
            writer.append(file.text);
        }
    }

    private static Path archivePath(Path path) {
        String name = path.getFileName().toString();
        int extension = name.lastIndexOf('.');
        String suffix = "-archived-" + System.currentTimeMillis();
        return path.resolveSibling(name.substring(0, extension) + suffix + name.substring(extension));
    }
}
