package edu.uchicago.ucls.lablife.util;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.PosixFilePermission;
import java.util.EnumSet;
import java.util.Set;

/**
 * Crash-safe file writes. Instead of truncating the real file and streaming new
 * bytes into it (where a crash leaves a half-written, corrupt file), this writes
 * to a sibling temp file, flushes it to disk, then atomically renames it over
 * the target. A crash at any point leaves either the old file or the new one
 * fully intact — never a torn write.
 */
public final class AtomicFiles {

    private AtomicFiles() { }

    /** Atomically writes {@code content} to {@code target}, owner-readable only. */
    public static void writeString(Path target, String content) throws IOException {
        Path dir = target.getParent();
        if (dir != null) {
            Files.createDirectories(dir);
            restrictToOwner(dir, true);
        }

        Path tmp = Files.createTempFile(dir, ".tmp-" + target.getFileName(), null);
        try {
            Files.writeString(tmp, content, StandardCharsets.UTF_8);
            // Force the bytes to physical storage before the rename, so the
            // rename can't win the race against the data actually landing.
            try (FileChannel ch = FileChannel.open(tmp, StandardOpenOption.WRITE)) {
                ch.force(true);
            }
            restrictToOwner(tmp, false);
            try {
                Files.move(tmp, target,
                    StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(tmp);
        }
    }

    /** Best-effort lock-down to the owner only (no-op on filesystems without POSIX perms). */
    public static void restrictToOwner(Path path, boolean isDirectory) {
        try {
            Set<PosixFilePermission> perms = isDirectory
                ? EnumSet.of(PosixFilePermission.OWNER_READ,
                             PosixFilePermission.OWNER_WRITE,
                             PosixFilePermission.OWNER_EXECUTE)
                : EnumSet.of(PosixFilePermission.OWNER_READ,
                             PosixFilePermission.OWNER_WRITE);
            Files.setPosixFilePermissions(path, perms);
        } catch (UnsupportedOperationException | IOException ignored) {
            // Windows / non-POSIX: skip silently.
        }
    }
}
