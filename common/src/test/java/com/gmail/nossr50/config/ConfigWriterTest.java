package com.gmail.nossr50.config;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.yaml.snakeyaml.Yaml;

/**
 * The comment-keeping writer (TODO.md §90.C, ruling 10): a fresh config is the shipped file byte for byte, a save keeps
 * every comment, a back-filled key arrives with the shipped comment, and a save that fails leaves the file as it was.
 */
class ConfigWriterTest {

    /** The twelve config files 2.0 ships; a floor, so a resource directory that lists nothing cannot pass. */
    private static final int SHIPPED_FLOOR = 12;

    /** Any concrete loader: these tests are about the base class's writes, not a config's keys. */
    private static final class Loader extends ConfigLoader {
        Loader(String fileName, Path dataFolder) {
            super(fileName, dataFolder);
        }

        @Override
        protected void loadKeys() {
            // nothing to read
        }

        YamlConfiguration config() {
            return config;
        }
    }

    // --- every shipped file --------------------------------------------------------------------

    @Test
    void aFreshInstallWritesEveryShippedFileByteForByte(@TempDir Path dataFolder) throws IOException {
        final List<String> shipped = shippedFiles();
        for (String name : shipped) {
            new Loader(name, dataFolder);
            assertArrayEquals(resource(name), Files.readAllBytes(dataFolder.resolve(name)),
                    name + ": a new install's file is not the shipped one");
        }
        assertEquals(shipped.size(), listing(dataFolder).size(), "a fresh write left something beside the configs");
    }

    @Test
    void savingAnyShippedFileKeepsEveryCommentAndAllItsData(@TempDir Path dataFolder) throws IOException {
        for (String name : shippedFiles()) {
            final String text = new String(resource(name), StandardCharsets.UTF_8);
            final Path file = dataFolder.resolve(name);
            Files.writeString(file, text, StandardCharsets.UTF_8);

            YamlConfiguration.loadConfiguration(file).save(file);

            final String saved = Files.readString(file, StandardCharsets.UTF_8);
            assertEquals(comments(text), comments(saved), name + ": a save lost or invented a comment");
            assertEquals(new Yaml().<Object>load(text), new Yaml().<Object>load(saved), name + ": a save changed data");
            assertEquals(YamlConfiguration.indentOf(text), YamlConfiguration.indentOf(saved),
                    name + ": a save changed the indent");
        }
    }

    // --- a player's own file -------------------------------------------------------------------

    @Test
    void aBackFilledKeyArrivesWithTheShippedComment(@TempDir Path dataFolder) throws IOException {
        // The player's file predates Speed. Back-filling it saves the file, and the new key must say what it is.
        Files.writeString(dataFolder.resolve("test-commented.yml"), """
                General:
                    Enabled: false
                """);

        new Loader("test-commented.yml", dataFolder);

        final String saved = Files.readString(dataFolder.resolve("test-commented.yml"));
        assertTrue(saved.contains("# How fast things go, in blocks per second.\n    Speed: 4.5"),
                "the back-filled key lost the shipped comment:\n" + saved);
        assertTrue(saved.contains("Enabled: false"), "the player's value was not kept:\n" + saved);
    }

    @Test
    void aPlayersOwnCommentSurvivesASave(@TempDir Path dataFolder) throws IOException {
        Files.writeString(dataFolder.resolve("test-commented.yml"), """
                # my server, my rules
                General:
                    Enabled: false # off until the event
                """);

        new Loader("test-commented.yml", dataFolder);

        final String saved = Files.readString(dataFolder.resolve("test-commented.yml"));
        assertTrue(saved.contains("# my server, my rules"), "the player's header comment is gone:\n" + saved);
        assertTrue(saved.contains("Enabled: false # off until the event"),
                "the player's inline comment is gone:\n" + saved);
        assertTrue(saved.contains("Speed: 4.5"), "the missing key was not back-filled:\n" + saved);
    }

    @Test
    void aCommentThePlayerDeletedStaysDeleted(@TempDir Path dataFolder) throws IOException {
        // Enabled is the player's key with no comment above it; the shipped one has a comment there. The player's
        // file wins, so a save does not put the shipped comment back.
        Files.writeString(dataFolder.resolve("test-commented.yml"), """
                General:
                    Enabled: false
                """);

        new Loader("test-commented.yml", dataFolder);

        final String saved = Files.readString(dataFolder.resolve("test-commented.yml"));
        assertTrue(!saved.contains("# Whether the fixture is on."), "a deleted comment came back:\n" + saved);
    }

    @Test
    void aMultiLineValueKeepsItsWhitespaceOnlyLine(@TempDir Path dataFolder) throws IOException {
        // The writer drops the indent snakeyaml puts on a blank comment line. In a literal block a whitespace-only
        // line would be data, and stripping it would change the value. Measured (session 105, snakeyaml 2.3): a value
        // with a whitespace-only line is never written as a block, only double-quoted, so the strip is safe. This
        // pins that: an upgrade that writes it as a block turns this red.
        final Path file = dataFolder.resolve("motd.yml");
        Files.writeString(file, "# the message of the day\nMotd: \"first\\n   \\nlast\"\n");
        final YamlConfiguration loaded = YamlConfiguration.loadConfiguration(file);
        assertEquals("first\n   \nlast", loaded.getString("Motd"), "the fixture did not parse as intended");

        loaded.save(file);

        final String saved = Files.readString(file);
        assertEquals("first\n   \nlast", YamlConfiguration.loadConfiguration(file).getString("Motd"),
                "a save changed a multi-line value:\n" + saved);
        assertTrue(saved.contains("# the message of the day"), "the comment is gone:\n" + saved);
    }

    // --- a save that fails ---------------------------------------------------------------------

    @Test
    void aSaveWhoseMoveFailsLeavesTheFileAsItWasWithNoTempBehind(@TempDir Path dataFolder) throws IOException {
        final Path file = dataFolder.resolve("test-commented.yml");
        Files.writeString(file, "General:\n    Enabled: false\n");
        final byte[] before = Files.readAllBytes(file);
        final YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
        config.set("General.Enabled", true);

        final IOException thrown = assertThrows(IOException.class, () -> config.save(file, null, (from, to) -> {
            throw new IOException("injected: the move failed");
        }));

        assertEquals("injected: the move failed", thrown.getMessage(), "the caller must see the real failure");
        assertArrayEquals(before, Files.readAllBytes(file), "a failed save changed the file");
        assertEquals(List.of(file), listing(dataFolder), "a failed save left a temp file behind");
    }

    @Test
    void aSaveWhoseWriteFailsLeavesTheFileAsItWasWithNoTempBehind(@TempDir Path dataFolder) throws IOException {
        final Path file = dataFolder.resolve("target.yml");
        Files.writeString(file, "kept: true\n");
        final byte[] before = Files.readAllBytes(file);

        assertThrows(IOException.class, () -> AtomicWrite.write(file, out -> {
            out.write("half: a fi".getBytes(StandardCharsets.UTF_8));
            throw new IOException("injected: the disk is full");
        }));

        assertArrayEquals(before, Files.readAllBytes(file), "a failed write changed the file");
        assertEquals(List.of(file), listing(dataFolder), "a failed write left a temp file behind");
    }

    @Test
    void aSuccessfulSaveLeavesOnlyTheTarget(@TempDir Path dataFolder) throws IOException {
        // The control for the two above: the temp file is removed on success too, by the move itself.
        final Path file = dataFolder.resolve("target.yml");
        Files.writeString(file, "kept: true\n");

        YamlConfiguration.loadConfiguration(file).save(file);

        assertEquals(List.of(file), listing(dataFolder), "a save left a temp file behind");
        assertEquals("kept: true\n", Files.readString(file));
    }

    // --- helpers -------------------------------------------------------------------------------

    /** Every {@code .yml} at the root of the main resources, read from the classpath: what the jar ships. */
    static List<String> shippedFiles() throws IOException {
        final URL anchor = ConfigWriterTest.class.getResource("/config.yml");
        assertTrue(anchor != null && "file".equals(anchor.getProtocol()), "config.yml is not a file on the classpath");
        final Path dir;
        try {
            dir = Path.of(anchor.toURI()).getParent();
        } catch (URISyntaxException e) {
            throw new IOException(e);
        }
        final List<String> names = new ArrayList<>();
        try (Stream<Path> files = Files.list(dir)) {
            files.map(p -> p.getFileName().toString()).filter(n -> n.endsWith(".yml")).sorted().forEach(names::add);
        }
        assertTrue(names.size() >= SHIPPED_FLOOR, "only " + names + " found beside config.yml in " + dir);
        return names;
    }

    private static byte[] resource(String name) throws IOException {
        try (InputStream in = ConfigWriterTest.class.getResourceAsStream("/" + name)) {
            assertTrue(in != null, name + " is not on the classpath");
            return in.readAllBytes();
        }
    }

    /** Every comment's text, sorted: whole-line comments and the inline part after a value. Blank lines aside. */
    private static List<String> comments(String text) {
        final List<String> found = new ArrayList<>();
        for (String line : text.split("\\R")) {
            final String trimmed = line.trim();
            if (trimmed.startsWith("#")) {
                found.add(trimmed);
            } else if (!trimmed.isEmpty() && line.contains(" #")) {
                found.add(line.substring(line.indexOf(" #")).trim());
            }
        }
        Collections.sort(found);
        return found;
    }

    private static List<Path> listing(Path dir) throws IOException {
        try (Stream<Path> files = Files.list(dir)) {
            return files.sorted().toList();
        }
    }
}
