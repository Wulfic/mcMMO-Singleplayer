package com.gmail.nossr50.config;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.stream.Stream;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * mcMMO 2.0's clean break from 1.x data (TODO.md §90.A, owner ruling 40): a <em>data root</em>
 * ({@code <configDir>/mcmmo}, {@code <world>/mcmmo}) that 2.x owns carries {@value #MARKER} holding
 * {@value #FORMAT}. A root that holds anything and no marker is 1.x data, which 2.x never reads: it is
 * <b>moved aside</b> to a sibling {@code <name>-1.x-backup[-n]}, never deleted and never overwritten, and the
 * root starts fresh.
 *
 * <p>Fails closed. A root marked with any other format (a newer mcMMO's data), a root that is a file, a
 * failed move, or no free backup name: {@link Refused}, with nothing moved and nothing written. The caller
 * decides what refusing means for its root; it never reads or writes the root after a refusal.
 */
public final class DataFormatFence {

    private static final Logger LOGGER = LoggerFactory.getLogger("mcMMO/DataFormat");

    /** The marker file's name inside a data root. */
    public static final String MARKER = "mcmmo-format.txt";
    /** The data format this build reads and writes. */
    public static final int FORMAT = 2;
    /** The backup sibling's suffix: {@code mcmmo} becomes {@code mcmmo-1.x-backup}. */
    public static final String BACKUP_SUFFIX = "-1.x-backup";
    /** Backup names tried: the bare suffix, then {@code -2} up to this. Past it the fence refuses. */
    static final int MAX_BACKUPS = 99;

    private static final String MARKER_TEXT = FORMAT + "\n"
            + "# mcMMO's data format. Do not edit or delete this file: without it, mcMMO 2.x treats this folder\n"
            + "# as mcMMO 1.x data and moves it aside to a -1.x-backup folder on the next start.\n";

    private DataFormatFence() {
    }

    /** Moves a directory. Injected so a failed move can be tested; production is a same-volume rename. */
    @FunctionalInterface
    interface Mover {
        void move(@NotNull Path from, @NotNull Path to) throws IOException;
    }

    private static final Mover RENAME = (from, to) -> Files.move(from, to, StandardCopyOption.ATOMIC_MOVE);

    /**
     * What the fence did to a root it accepted.
     *
     * @param backup where 1.x data went, or {@code null} when nothing was moved
     * @param filesMoved regular files under the backup (0 when nothing was moved)
     */
    public record Result(@NotNull Path root, @Nullable Path backup, long filesMoved) {
        public boolean movedAside() {
            return backup != null;
        }
    }

    /** The fence refused a root. Nothing was moved or written; the message says why and what to do. */
    public static final class Refused extends Exception {
        private Refused(@NotNull String message, @Nullable Throwable cause) {
            super(message, cause);
        }
    }

    /** Make {@code root} a 2.x data root, setting 1.x data aside first. */
    public static @NotNull Result ensure(@NotNull Path root) throws Refused {
        return ensure(root, RENAME);
    }

    static @NotNull Result ensure(@NotNull Path rootIn, @NotNull Mover mover) throws Refused {
        final Path root = rootIn.toAbsolutePath().normalize();
        final Path parent = root.getParent();
        final Path name = root.getFileName();
        if (parent == null || name == null) {
            throw refuse("refusing data root " + root + ": it has no parent folder to keep a backup beside", null);
        }
        if (Files.exists(root, LinkOption.NOFOLLOW_LINKS) && !Files.isDirectory(root, LinkOption.NOFOLLOW_LINKS)) {
            throw refuse("refusing data root " + root + ": it is a file, not a folder. Move it away and restart", null);
        }

        if (!Files.exists(root, LinkOption.NOFOLLOW_LINKS) || isEmpty(root)) {
            writeMarker(root);
            return new Result(root, null, 0);
        }

        final Path marker = root.resolve(MARKER);
        if (Files.exists(marker, LinkOption.NOFOLLOW_LINKS)) {
            final String found = readFormat(marker);
            if (String.valueOf(FORMAT).equals(found)) {
                return new Result(root, null, 0);
            }
            throw refuse("refusing data root " + root + ": " + MARKER + " says format '" + found + "', and this mcMMO"
                    + " reads format " + FORMAT + ". It was written by a different mcMMO version; nothing was changed."
                    + " Use that version, or move the folder away to start fresh", null);
        }

        // 1.x data: set it aside whole, then start fresh.
        final Path backup = freeBackupName(parent, name.toString());
        final long files = countFiles(root);
        LOGGER.warn("Found mcMMO 1.x data in {} ({} files). mcMMO 2.0 does not read 1.x data (clean break); moving it"
                + " to {} and starting fresh.", root, files, backup);
        try {
            mover.move(root, backup);
        } catch (FileAlreadyExistsException e) {
            throw refuse("refusing data root " + root + ": " + backup + " appeared while moving; nothing was overwritten",
                    e);
        } catch (IOException e) {
            throw refuse("could not move the mcMMO 1.x data in " + root + " to " + backup + " (" + e
                    + "). Nothing was changed. Close any program holding a file in it, or move the folder away"
                    + " yourself, and restart", e);
        }
        if (Files.exists(root, LinkOption.NOFOLLOW_LINKS) || !Files.isDirectory(backup, LinkOption.NOFOLLOW_LINKS)) {
            throw refuse("moving " + root + " to " + backup + " reported success, but the folders are not where they"
                    + " should be; mcMMO will not write to either", null);
        }
        writeMarker(root);
        LOGGER.info("mcMMO 1.x data is in {} ({} files). To go back to it: stop the game, delete {}, rename {} to {},"
                + " and use an mcMMO 1.x jar.", backup, files, root, backup.getFileName(), name);
        return new Result(root, backup, files);
    }

    private static @NotNull Path freeBackupName(@NotNull Path parent, @NotNull String name) throws Refused {
        for (int n = 1; n <= MAX_BACKUPS; n++) {
            final Path candidate = parent.resolve(name + BACKUP_SUFFIX + (n == 1 ? "" : "-" + n));
            if (!Files.exists(candidate, LinkOption.NOFOLLOW_LINKS)) {
                return candidate;
            }
        }
        throw refuse("refusing to move the mcMMO 1.x data in " + parent.resolve(name) + ": " + name + BACKUP_SUFFIX
                + " through -" + MAX_BACKUPS + " all exist. Remove the ones you no longer need and restart", null);
    }

    private static boolean isEmpty(@NotNull Path dir) throws Refused {
        try (Stream<Path> entries = Files.list(dir)) {
            return entries.findAny().isEmpty();
        } catch (IOException e) {
            throw refuse("could not list data root " + dir + " (" + e + "); nothing was changed", e);
        }
    }

    private static long countFiles(@NotNull Path dir) throws Refused {
        try (Stream<Path> walk = Files.walk(dir)) {
            return walk.filter(p -> Files.isRegularFile(p, LinkOption.NOFOLLOW_LINKS)).count();
        } catch (IOException | UncheckedIOException e) {
            throw refuse("could not read data root " + dir + " (" + e + "); nothing was changed", e);
        }
    }

    private static @NotNull String readFormat(@NotNull Path marker) throws Refused {
        try {
            final List<String> lines = Files.readAllLines(marker, StandardCharsets.UTF_8);
            return lines.isEmpty() ? "" : lines.get(0).trim();
        } catch (IOException e) {
            throw refuse("could not read " + marker + " (" + e + "); nothing was changed", e);
        }
    }

    /** Temp file, then a move over the target, so a crash never leaves a half-written marker. */
    private static void writeMarker(@NotNull Path root) throws Refused {
        try {
            Files.createDirectories(root);
            final Path tmp = Files.createTempFile(root, MARKER, ".tmp");
            try {
                Files.writeString(tmp, MARKER_TEXT, StandardCharsets.UTF_8);
                Files.move(tmp, root.resolve(MARKER), StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } finally {
                Files.deleteIfExists(tmp);
            }
        } catch (IOException e) {
            throw refuse("could not write " + root.resolve(MARKER) + " (" + e + ")", e);
        }
    }

    private static @NotNull Refused refuse(@NotNull String message, @Nullable Throwable cause) {
        LOGGER.error(message);
        return new Refused(message, cause);
    }
}
