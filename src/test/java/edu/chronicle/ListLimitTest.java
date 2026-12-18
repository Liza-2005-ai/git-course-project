package edu.chronicle;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ListLimitTest {
    @TempDir
    Path folder;

    @Test
    void showsLastTwoEntriesInFileOrder() throws IOException {
        Path journal = folder.resolve("journal.txt");
        Files.write(journal, List.of("Первая", "Вторая", "Третья"));

        assertEquals(List.of("Вторая", "Третья"),
                runList(journal, "list", "--limit", "2"));
    }

    @Test
    void showsAllEntriesWhenLimitIsLargerThanJournal() throws IOException {
        Path journal = folder.resolve("journal.txt");
        Files.write(journal, List.of("Первая", "Вторая", "Третья"));

        assertEquals(List.of("Первая", "Вторая", "Третья"),
                runList(journal, "list", "--limit", "5"));
    }

    @Test
    void showsNothingForEmptyJournal() throws IOException {
        Path journal = Files.createFile(folder.resolve("journal.txt"));

        assertEquals(List.of(), runList(journal, "list", "--limit", "2"));
    }

    @Test
    void showsNothingForMissingJournalAndDoesNotCreateIt() throws IOException {
        Path journal = folder.resolve("journal.txt");

        assertEquals(List.of(), runList(journal, "list", "--limit", "2"));
        assertFalse(Files.exists(journal));
    }

    @Test
    void rejectsMissingZeroNegativeAndNonNumericLimits() {
        Path journal = folder.resolve("journal.txt");

        assertThrows(IllegalArgumentException.class,
                () -> runList(journal, "list", "--limit"));
        for (String value : List.of("0", "-1", "abc")) {
            assertThrows(IllegalArgumentException.class,
                    () -> runList(journal, "list", "--limit", value));
        }
    }

    private List<String> runList(Path journal, String... args) throws IOException {
        String previousFile = System.getProperty("chronicle.file");
        PrintStream previousOut = System.out;
        ByteArrayOutputStream output = new ByteArrayOutputStream();

        try (PrintStream captured = new PrintStream(output, true, StandardCharsets.UTF_8)) {
            System.setProperty("chronicle.file", journal.toString());
            System.setOut(captured);
            ChronicleCli.run(args);
        } finally {
            System.setOut(previousOut);
            if (previousFile == null) {
                System.clearProperty("chronicle.file");
            } else {
                System.setProperty("chronicle.file", previousFile);
            }
        }

        return output.toString(StandardCharsets.UTF_8).lines()
                .collect(java.util.stream.Collectors.toList());
    }
}