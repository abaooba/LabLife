package edu.uchicago.ucls.lablife.auth;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

/**
 * Firebase / Google OAuth configuration for sign-in.
 *
 * <p>Resolution order, so real secrets never have to live in the repo:
 * <ol>
 *   <li>{@code ~/.lablife/firebase.properties} (per-machine, git-ignored)</li>
 *   <li>bundled classpath {@code /firebase.properties} (placeholders only)</li>
 * </ol>
 */
public final class AuthConfig {

    private static final Path HOME_OVERRIDE =
        Paths.get(System.getProperty("user.home"), ".lablife", "firebase.properties");

    private final String firebaseApiKey;
    private final String googleClientId;
    private final String googleClientSecret;

    private AuthConfig(Properties p) {
        this.firebaseApiKey     = p.getProperty("firebase.apiKey", "").trim();
        this.googleClientId     = p.getProperty("google.clientId", "").trim();
        this.googleClientSecret = p.getProperty("google.clientSecret", "").trim();
    }

    public static AuthConfig load() {
        Properties p = new Properties();
        if (Files.exists(HOME_OVERRIDE)) {
            try (InputStream in = Files.newInputStream(HOME_OVERRIDE)) {
                p.load(in);
            } catch (IOException e) {
                System.err.println("Failed reading " + HOME_OVERRIDE + ": " + e.getMessage());
            }
        } else {
            try (InputStream in = AuthConfig.class.getResourceAsStream("/firebase.properties")) {
                if (in != null) p.load(in);
            } catch (IOException e) {
                System.err.println("Failed reading bundled firebase.properties: " + e.getMessage());
            }
        }
        return new AuthConfig(p);
    }

    public String firebaseApiKey()     { return firebaseApiKey; }
    public String googleClientId()     { return googleClientId; }
    public String googleClientSecret() { return googleClientSecret; }

    /** True only when all three values look real (not blank, not a placeholder). */
    public boolean isConfigured() {
        return looksReal(firebaseApiKey)
            && looksReal(googleClientId)
            && looksReal(googleClientSecret);
    }

    /**
     * True when just the Firebase Web API key is present. Email/password sign-in
     * only needs this — it does not use the Google OAuth client id/secret.
     */
    public boolean hasApiKey() {
        return looksReal(firebaseApiKey);
    }

    private static boolean looksReal(String v) {
        return v != null && !v.isBlank() && !v.startsWith("YOUR_");
    }
}
