package com.adminlogger.logging;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/** Finds log lines that mention a block position, in both text and jsonl files. */
public final class LogSearch {
    private static final String GLOBAL_DIRECTORY = "_global";
    private static final Pattern FILE_NAME =
            Pattern.compile("(\\d{4}-\\d{2}-\\d{2})-([a-z]+)(?:-archived-\\d+)?\\.(log|jsonl)");
    private static final Pattern TEXT_LINE =
            Pattern.compile("\\[(\\d{2}:\\d{2}:\\d{2})] \\[[a-z]+](?: \\[uuid:[^]]+])? (.*)");

    public record Match(String date, String time, String message) {
    }

    private LogSearch() {
    }

    /**
     * Returns the most recent matches, oldest first. Player folders are searched instead of the
     * global index because the index can be turned off and would then be incomplete.
     */
    public static List<Match> findByPosition(
            Path logDirectory,
            Collection<String> positions,
            Set<String> types,
            LocalDate since,
            int limit
    ) throws IOException {
        if (!Files.isDirectory(logDirectory)) {
            return List.of();
        }

        List<Match> matches = new ArrayList<>();
        try (Stream<Path> files = Files.walk(logDirectory, 2)) {
            for (Path file : files.filter(Files::isRegularFile).toList()) {
                Matcher name = FILE_NAME.matcher(file.getFileName().toString());
                if (GLOBAL_DIRECTORY.equals(file.getParent().getFileName().toString())
                        || !name.matches()
                        || !types.contains(name.group(2))
                        || isBefore(name.group(1), since)) {
                    continue;
                }
                searchFile(file, name.group(1), "jsonl".equals(name.group(3)), positions, matches);
            }
        }

        matches.sort(Comparator.comparing(Match::date).thenComparing(Match::time));
        return List.copyOf(matches.subList(Math.max(0, matches.size() - limit), matches.size()));
    }

    private static void searchFile(Path file, String date, boolean json, Collection<String> positions, List<Match> matches)
            throws IOException {
        // InputStreamReader replaces malformed bytes instead of aborting the whole search.
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(Files.newInputStream(file), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (!mentionsAny(line, positions)) {
                    continue;
                }
                Match match = json ? parseJson(date, line) : parseText(date, line);
                if (match != null) {
                    matches.add(match);
                }
            }
        }
    }

    private static boolean mentionsAny(String line, Collection<String> positions) {
        for (String position : positions) {
            int start = line.indexOf(position);
            while (start >= 0) {
                int end = start + position.length();
                // "z:3" must not match "z:30".
                if (end == line.length() || !Character.isDigit(line.charAt(end))) {
                    return true;
                }
                start = line.indexOf(position, end);
            }
        }
        return false;
    }

    private static Match parseText(String date, String line) {
        Matcher matcher = TEXT_LINE.matcher(line);
        return matcher.matches() ? new Match(date, matcher.group(1), matcher.group(2)) : null;
    }

    private static Match parseJson(String date, String line) {
        try {
            JsonObject event = JsonParser.parseString(line).getAsJsonObject();
            return new Match(date, event.get("time").getAsString(), event.get("message").getAsString());
        } catch (JsonParseException | IllegalStateException | NullPointerException e) {
            return null;
        }
    }

    private static boolean isBefore(String date, LocalDate since) {
        try {
            return LocalDate.parse(date).isBefore(since);
        } catch (DateTimeParseException e) {
            return true;
        }
    }
}
