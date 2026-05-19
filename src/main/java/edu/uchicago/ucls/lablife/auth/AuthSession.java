package edu.uchicago.ucls.lablife.auth;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * The current sign-in state for LabLife, persisted locally so a user stays
 * logged in across launches.
 *
 * <p>Stored at {@code ~/.lablife/session.json} — the same {@code ~/.lablife}
 * directory the planner already uses for its JSON. This class only manages the
 * cached session; obtaining a {@link FirebaseUser} (the Google OAuth + Firebase
 * exchange) is the job of the sign-in service added next.
 */
public final class AuthSession {

    public static final Path SESSION_FILE =
        Paths.get(System.getProperty("user.home"), ".lablife", "session.json");

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static FirebaseUser current;

    private AuthSession() { }

    /** Reads the cached session from disk into memory; safe to call repeatedly. */
    public static synchronized void load() {
        if (!Files.exists(SESSION_FILE)) { current = null; return; }
        try {
            String json = Files.readString(SESSION_FILE);
            current = GSON.fromJson(json, FirebaseUser.class);
        } catch (IOException | RuntimeException e) {
            System.err.println("Could not read session, treating as signed-out: " + e.getMessage());
            current = null;
        }
    }

    /** Records a freshly signed-in user and writes it through to disk. */
    public static synchronized void signIn(FirebaseUser user) {
        current = user;
        if (user == null) { clearFile(); return; }
        try {
            Files.createDirectories(SESSION_FILE.getParent());
            Files.writeString(SESSION_FILE, GSON.toJson(user));
        } catch (IOException e) {
            System.err.println("Failed to persist session: " + e.getMessage());
        }
    }

    /** Forgets the user in memory and removes the cached session file. */
    public static synchronized void signOut() {
        current = null;
        clearFile();
    }

    /** True when someone is signed in (even if their id token needs refreshing). */
    public static synchronized boolean isSignedIn() {
        return current != null
            && current.idToken != null && !current.idToken.isBlank();
    }

    public static synchronized FirebaseUser currentUser() {
        return current;
    }

    private static void clearFile() {
        try {
            Files.deleteIfExists(SESSION_FILE);
        } catch (IOException e) {
            System.err.println("Failed to clear session file: " + e.getMessage());
        }
    }
}
