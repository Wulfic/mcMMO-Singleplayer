package com.gmail.nossr50.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * TODO.md §90.A: the clean break's fence. Every refusal case asserts that NOTHING moved and NOTHING was written,
 * because a fence that refuses after half a move is worse than no fence.
 */
class DataFormatFenceTest {

    private static final String ONE_X_CONFIG = "General:\n  Locale: en_US\n";

    /** Every file under {@code dir}, relative path -> bytes as text. Empty for an absent dir. */
    private static Map<String, String> snapshot(Path dir) throws IOException {
        final Map<String, String> out = new TreeMap<>();
        if (!Files.exists(dir)) {
            return out;
        }
        try (Stream<Path> walk = Files.walk(dir)) {
            for (Path p : (Iterable<Path>) walk.filter(Files::isRegularFile)::iterator) {
                out.put(dir.relativize(p).toString().replace('\\', '/'),
                        new String(Files.readAllBytes(p), StandardCharsets.UTF_8));
            }
        }
        return out;
    }

    /** A 1.x root: configs at the top and a nested profile, and no marker. */
    private static Path oneXRoot(Path parent) throws IOException {
        final Path root = parent.resolve("mcmmo");
        Files.createDirectories(root.resolve("players"));
        Files.writeString(root.resolve("config.yml"), ONE_X_CONFIG);
        Files.writeString(root.resolve("players").resolve("0000-1111.yml"), "experience:\n  MINING: 12.0\n");
        return root;
    }

    private static String marker(Path root) throws IOException {
        return Files.readAllLines(root.resolve(DataFormatFence.MARKER)).get(0);
    }

    @Test
    void anAbsentRootIsCreatedAndMarked(@TempDir Path parent) throws Exception {
        final Path root = parent.resolve("mcmmo");
        final DataFormatFence.Result result = DataFormatFence.ensure(root);
        assertFalse(result.movedAside());
        assertEquals(String.valueOf(DataFormatFence.FORMAT), marker(root));
        assertEquals(Map.of(DataFormatFence.MARKER, Files.readString(root.resolve(DataFormatFence.MARKER))),
                snapshot(root), "the marker and nothing else");
    }

    @Test
    void anEmptyRootIsMarkedNotMoved(@TempDir Path parent) throws Exception {
        final Path root = Files.createDirectories(parent.resolve("mcmmo"));
        assertFalse(DataFormatFence.ensure(root).movedAside());
        assertEquals(String.valueOf(DataFormatFence.FORMAT), marker(root));
        assertFalse(Files.exists(parent.resolve("mcmmo" + DataFormatFence.BACKUP_SUFFIX)));
    }

    @Test
    void oneXDataIsMovedAsideWholeAndByteIdentical(@TempDir Path parent) throws Exception {
        final Path root = oneXRoot(parent);
        final Map<String, String> before = snapshot(root);

        final DataFormatFence.Result result = DataFormatFence.ensure(root);

        final Path backup = parent.resolve("mcmmo" + DataFormatFence.BACKUP_SUFFIX);
        assertEquals(backup.toAbsolutePath().normalize(), result.backup());
        assertEquals(2, result.filesMoved());
        assertEquals(before, snapshot(backup), "the backup is the 1.x root, every byte");
        assertEquals(1, snapshot(root).size(), "the fresh root holds the marker only");
        assertEquals(String.valueOf(DataFormatFence.FORMAT), marker(root));
    }

    @Test
    void aMarkedRootIsLeftAloneOnEveryLaterStart(@TempDir Path parent) throws Exception {
        final Path root = oneXRoot(parent);
        DataFormatFence.ensure(root);
        // What 2.0 writes during its first session must survive the second start (gate 3's boot 2 relies on it).
        Files.writeString(root.resolve("config.yml"), "written by 2.0\n");
        final Map<String, String> afterFirstSession = snapshot(root);

        final DataFormatFence.Result second = DataFormatFence.ensure(root);
        final DataFormatFence.Result third = DataFormatFence.ensure(root);

        assertFalse(second.movedAside());
        assertFalse(third.movedAside());
        assertEquals(afterFirstSession, snapshot(root));
        assertFalse(Files.exists(parent.resolve("mcmmo" + DataFormatFence.BACKUP_SUFFIX + "-2")));
    }

    @Test
    void aTakenBackupNameIsNeverOverwritten(@TempDir Path parent) throws Exception {
        final Path firstBackup = Files.createDirectories(parent.resolve("mcmmo" + DataFormatFence.BACKUP_SUFFIX));
        Files.writeString(firstBackup.resolve("config.yml"), "an older backup\n");
        final Map<String, String> firstBefore = snapshot(firstBackup);
        final Path root = oneXRoot(parent);
        final Map<String, String> rootBefore = snapshot(root);

        final DataFormatFence.Result result = DataFormatFence.ensure(root);

        assertEquals(parent.resolve("mcmmo" + DataFormatFence.BACKUP_SUFFIX + "-2").toAbsolutePath().normalize(),
                result.backup());
        assertEquals(firstBefore, snapshot(firstBackup), "the older backup is untouched");
        assertEquals(rootBefore, snapshot(result.backup()));
    }

    @Test
    void noFreeBackupNameRefusesAndChangesNothing(@TempDir Path parent) throws Exception {
        for (int n = 1; n <= DataFormatFence.MAX_BACKUPS; n++) {
            Files.createDirectories(parent.resolve("mcmmo" + DataFormatFence.BACKUP_SUFFIX + (n == 1 ? "" : "-" + n)));
        }
        final Path root = oneXRoot(parent);
        final Map<String, String> before = snapshot(root);

        assertThrows(DataFormatFence.Refused.class, () -> DataFormatFence.ensure(root));

        assertEquals(before, snapshot(root), "no marker written into 1.x data, nothing moved");
    }

    @Test
    void aFailedMoveRefusesAndChangesNothing(@TempDir Path parent) throws Exception {
        final Path root = oneXRoot(parent);
        final Map<String, String> before = snapshot(root);

        final DataFormatFence.Refused refused = assertThrows(DataFormatFence.Refused.class,
                () -> DataFormatFence.ensure(root, (from, to) -> {
                    throw new IOException("the process cannot access the file because it is being used");
                }));

        assertTrue(refused.getMessage().contains("Nothing was changed"), refused.getMessage());
        assertEquals(before, snapshot(root), "no marker written into 1.x data");
        assertFalse(Files.exists(parent.resolve("mcmmo" + DataFormatFence.BACKUP_SUFFIX)));
    }

    @Test
    void aMoveThatSilentlyDidNothingRefusesAndWritesNoMarker(@TempDir Path parent) throws Exception {
        final Path root = oneXRoot(parent);
        final Map<String, String> before = snapshot(root);

        assertThrows(DataFormatFence.Refused.class, () -> DataFormatFence.ensure(root, (from, to) -> { }));

        assertEquals(before, snapshot(root), "a marker here would make 2.0 read 1.x data as its own");
    }

    @Test
    void aRootMarkedByAnotherFormatIsRefusedUntouched(@TempDir Path parent) throws Exception {
        for (String other : new String[] {"3", "1", "two", ""}) {
            final Path root = Files.createDirectories(parent.resolve("mcmmo-" + other.hashCode()));
            Files.writeString(root.resolve(DataFormatFence.MARKER), other + "\n");
            Files.writeString(root.resolve("config.yml"), "from another version\n");
            final Map<String, String> before = snapshot(root);

            assertThrows(DataFormatFence.Refused.class, () -> DataFormatFence.ensure(root), "format '" + other + "'");

            assertEquals(before, snapshot(root), "format '" + other + "'");
            assertFalse(Files.exists(parent.resolve(root.getFileName() + DataFormatFence.BACKUP_SUFFIX)));
        }
    }

    @Test
    void aRootThatIsAFileIsRefusedUntouched(@TempDir Path parent) throws Exception {
        final Path root = Files.writeString(parent.resolve("mcmmo"), "not a folder\n");

        final DataFormatFence.Refused refused =
                assertThrows(DataFormatFence.Refused.class, () -> DataFormatFence.ensure(root));

        assertTrue(refused.getMessage().contains("it is a file"), refused.getMessage());
        assertEquals("not a folder\n", Files.readString(root));
        assertFalse(Files.exists(parent.resolve("mcmmo" + DataFormatFence.BACKUP_SUFFIX)));
    }

    @Test
    void aFilesystemRootIsRefusedBeforeAnythingIsRead(@TempDir Path parent) {
        final Path driveRoot = parent.toAbsolutePath().getRoot();
        final DataFormatFence.Refused refused = assertThrows(DataFormatFence.Refused.class,
                () -> DataFormatFence.ensure(driveRoot, (from, to) -> {
                    throw new AssertionError("the mover must never be reached for " + from);
                }));
        assertTrue(refused.getMessage().contains("no parent folder"), refused.getMessage());
    }

    @Test
    void theResultOfANoOpStartNamesNoBackup(@TempDir Path parent) throws Exception {
        final Path root = parent.resolve("mcmmo");
        DataFormatFence.ensure(root);
        final DataFormatFence.Result again = DataFormatFence.ensure(root);
        assertNull(again.backup());
        assertEquals(0, again.filesMoved());
    }
}
