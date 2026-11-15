package com.gmail.nossr50.config;

import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.channels.Channels;
import java.nio.channels.FileChannel;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Replace a file whole or not at all (TODO.md §90.C, ruling 10): the new content goes to a temp file in the target's
 * own directory, is forced to disk, and is then moved over the target. A crash or an error part-way through leaves the
 * old file exactly as it was, where an in-place write leaves it truncated (a player profile written that way loses the
 * player's progress).
 *
 * <p>The force before the move matters: without it a power cut just after the rename can leave the new name pointing
 * at blocks that never reached the disk, which is an empty file under the old file's name.
 *
 * <p>On any failure the temp file is removed, the target is untouched, and the {@link IOException} reaches the caller,
 * which logs it with what was being saved.
 */
public final class AtomicWrite {

    private static final Logger LOGGER = LoggerFactory.getLogger("mcMMO/AtomicWrite");

    /** Writes the new content. The stream is closed by {@link AtomicWrite}. */
    @FunctionalInterface
    public interface Body {
        void write(@NotNull OutputStream out) throws IOException;
    }

    /** Moves the finished temp file over the target: {@link #REPLACE}, or a failing one in a test. */
    @FunctionalInterface
    public interface Mover {
        void move(@NotNull Path from, @NotNull Path to) throws IOException;
    }

    /**
     * {@code ATOMIC_MOVE}, so a reader never sees half a file. Not every filesystem offers it; there the fallback is a
     * plain replace, which still never leaves a truncated file, only a window in which the rename itself is not atomic.
     */
    public static final Mover REPLACE = (from, to) -> {
        try {
            Files.move(from, to, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException e) {
            LOGGER.warn("The filesystem holding {} does not support atomic moves; replacing it non-atomically", to, e);
            Files.move(from, to, StandardCopyOption.REPLACE_EXISTING);
        }
    };

    private AtomicWrite() {
    }

    /** {@link #write(Path, Body, Mover)} with {@link #REPLACE}. */
    public static void write(@NotNull Path target, @NotNull Body body) throws IOException {
        write(target, body, REPLACE);
    }

    public static void write(@NotNull Path target, @NotNull Body body, @NotNull Mover mover) throws IOException {
        final Path absolute = target.toAbsolutePath();
        final Path dir = absolute.getParent();
        if (dir == null) {
            throw new IOException("refusing to write " + target + ": it has no parent directory");
        }
        Files.createDirectories(dir);
        final Path tmp = Files.createTempFile(dir, "." + absolute.getFileName() + ".", ".tmp");
        try {
            try (FileChannel channel = FileChannel.open(tmp, StandardOpenOption.WRITE,
                    StandardOpenOption.TRUNCATE_EXISTING)) {
                final OutputStream out = new BufferedOutputStream(Channels.newOutputStream(channel));
                body.write(out);
                out.flush();
                channel.force(true);
            }
            mover.move(tmp, absolute);
        } catch (IOException | RuntimeException e) {
            deleteTemp(tmp, target);
            throw e;
        }
    }

    private static void deleteTemp(@NotNull Path tmp, @NotNull Path target) {
        try {
            Files.deleteIfExists(tmp);
        } catch (IOException e) {
            LOGGER.warn("Writing {} failed, and its temp file {} could not be removed; delete it by hand", target, tmp,
                    e);
        }
    }
}
