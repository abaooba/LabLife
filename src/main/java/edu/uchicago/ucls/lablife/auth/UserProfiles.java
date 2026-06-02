package edu.uchicago.ucls.lablife.auth;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Keeps each signed-in account's local data separate, so logging into a
 * different account is a clean slate instead of inheriting the previous
 * student's homework, schedule, and notes.
 *
 * <p>Strategy: the planner controllers all read/write flat files under
 * {@code ~/.lablife}. Rather than rewrite every controller to be user-aware,
 * we treat {@code ~/.lablife} as "the current user's live data" and swap its
 * contents in and out of per-user folders at {@code ~/.lablife/users/<uid>/}
 * whenever the signed-in account changes. Controllers never have to change.
 *
 * <p>Machine-level files are pinned and never moved: {@code firebase.properties}
 * (the API key) and {@code session.json} (who is currently signed in), plus the
 * bookkeeping files this class owns.
 */
public final class UserProfiles {

    private static final Path ROOT =
        Paths.get(System.getProperty("user.home"), ".lablife");
    private static final Path USERS  = ROOT.resolve("users");
    private static final Path ACTIVE = ROOT.resolve(".active-user");

    /** Names at the top of ~/.lablife that are NOT user data and must stay put. */
    private static final Set<String> PINNED =
        Set.of("firebase.properties", "session.json", "users", ".active-user");

    private UserProfiles() { }

    /**
     * Makes {@code localId}'s data the live data under {@code ~/.lablife}.
     * Parks whatever account was previously live into its own folder first.
     * A never-seen account ends up with no data files — a clean slate.
     *
     * <p>Best-effort: any I/O failure is logged and swallowed so a storage
     * hiccup can never lock a student out of the app.
     */
    public static synchronized void activate(String localId) {
        if (localId == null || localId.isBlank()) return;
        try {
            Files.createDirectories(ROOT);
            String active = readActive();

            if (active == null) {
                // First run under this feature: adopt whatever is already here
                // as this account's data rather than throwing it away.
                writeActive(localId);
                return;
            }
            if (active.equals(localId)) return; // already live, nothing to do

            // Switching accounts: stash the current account's files, then bring
            // the incoming account's files (if any) back into place.
            moveChildren(ROOT, USERS.resolve(active), true);
            moveChildren(USERS.resolve(localId), ROOT, true);
            writeActive(localId);
        } catch (IOException e) {
            System.err.println("UserProfiles.activate failed: " + e.getMessage());
        }
    }

    private static String readActive() throws IOException {
        if (!Files.exists(ACTIVE)) return null;
        String v = Files.readString(ACTIVE).trim();
        return v.isEmpty() ? null : v;
    }

    private static void writeActive(String localId) throws IOException {
        Files.writeString(ACTIVE, localId);
    }

    /** Moves every non-pinned child of {@code fromDir} into {@code toDir}. */
    private static void moveChildren(Path fromDir, Path toDir, boolean skipPinned) throws IOException {
        if (!Files.isDirectory(fromDir)) return;
        Files.createDirectories(toDir);
        List<Path> children;
        try (Stream<Path> s = Files.list(fromDir)) {
            children = s.collect(Collectors.toList());
        }
        for (Path child : children) {
            String name = child.getFileName().toString();
            if (skipPinned && PINNED.contains(name)) continue;
            Path target = toDir.resolve(name);
            deleteRecursively(target);
            Files.move(child, target);
        }
    }

    private static void deleteRecursively(Path path) throws IOException {
        if (!Files.exists(path)) return;
        try (Stream<Path> walk = Files.walk(path)) {
            for (Path p : walk.sorted(Comparator.reverseOrder()).collect(Collectors.toList())) {
                Files.deleteIfExists(p);
            }
        }
    }
}
