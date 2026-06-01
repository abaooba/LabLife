package edu.uchicago.ucls.lablife.auth;

import com.google.gson.Gson;
import com.google.gson.JsonObject;

import java.awt.Desktop;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.net.HttpURLConnection;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * Google OAuth 2.0 → Firebase ID-token exchange.
 *
 * Sign-in flow:
 *  1. Pick a free local port and start a one-shot callback server.
 *  2. Open the Google OAuth consent screen in the system browser.
 *  3. Google redirects back to localhost with an auth code.
 *  4. Exchange the code for a Google id_token (oauth2.googleapis.com/token).
 *  5. Exchange the Google id_token for a Firebase id_token + refresh_token
 *     (identitytoolkit.googleapis.com/v1/accounts:signInWithIdp).
 *  6. Persist the result via AuthSession.
 *
 * Credentials are read from AuthConfig, which looks first at
 * ~/.lablife/firebase.properties and falls back to the bundled placeholder.
 */
public final class FirebaseAuthService {

    private static final Gson GSON = new Gson();

    private FirebaseAuthService() {}

    /**
     * Launches a Google sign-in flow in the default system browser and blocks
     * (up to 2 minutes) until the user completes it.
     *
     * @return the signed-in user, already persisted to AuthSession
     * @throws IllegalStateException if credentials are not configured
     */
    public static FirebaseUser signInWithGoogle(AuthConfig config) throws Exception {
        if (!config.isConfigured()) {
            throw new IllegalStateException(
                "Firebase/Google credentials are not configured. " +
                "Copy firebase.properties to ~/.lablife/firebase.properties and fill in the values.");
        }

        // Reserve a free port, then release it so the callback server can bind to it
        int port;
        try (ServerSocket tmp = new ServerSocket(0)) {
            port = tmp.getLocalPort();
        }

        String redirectUri = "http://localhost:" + port;
        String state = UUID.randomUUID().toString().replace("-", "");

        String authUrl = "https://accounts.google.com/o/oauth2/auth"
            + "?client_id="     + encode(config.googleClientId())
            + "&redirect_uri="  + encode(redirectUri)
            + "&response_type=code"
            + "&scope="         + encode("openid email profile")
            + "&state="         + state
            + "&access_type=offline"
            + "&prompt=select_account";

        Desktop.getDesktop().browse(URI.create(authUrl));

        String code          = waitForCode(port, state);
        String googleIdToken = exchangeCodeForIdToken(config, code, redirectUri);
        FirebaseUser user    = signInWithFirebase(config.firebaseApiKey(), googleIdToken);
        AuthSession.signIn(user);
        return user;
    }

    /**
     * Signs in an existing user with email + password via the Firebase Auth
     * REST API ({@code accounts:signInWithPassword}). Unlike the Google flow
     * this only needs the Firebase Web API key — no OAuth client, no browser —
     * so it works even where a managed Google Workspace blocks the app.
     *
     * @return the signed-in user, already persisted to AuthSession
     */
    public static FirebaseUser signInWithEmail(AuthConfig config, String email, String password) throws Exception {
        return emailPasswordAuth(config, "signInWithPassword", email, password);
    }

    /**
     * Creates a brand-new email + password account ({@code accounts:signUp})
     * and signs in. Requires the Email/Password provider to be enabled in the
     * Firebase console.
     *
     * @return the newly created, signed-in user, already persisted to AuthSession
     */
    public static FirebaseUser signUpWithEmail(AuthConfig config, String email, String password) throws Exception {
        return emailPasswordAuth(config, "signUp", email, password);
    }

    private static FirebaseUser emailPasswordAuth(AuthConfig config, String endpoint,
                                                  String email, String password) throws Exception {
        if (!config.hasApiKey()) {
            throw new IllegalStateException(
                "Firebase API key is not configured. Add firebase.apiKey to "
                + "~/.lablife/firebase.properties (see FIREBASE_SETUP.md).");
        }

        String url = "https://identitytoolkit.googleapis.com/v1/accounts:" + endpoint
            + "?key=" + encode(config.firebaseApiKey());

        JsonObject payload = new JsonObject();
        payload.addProperty("email", email);
        payload.addProperty("password", password);
        payload.addProperty("returnSecureToken", true);

        JsonObject resp = postJson(url, payload.toString());

        // Build the user explicitly: the REST response names the lifetime
        // "expiresIn" (a string), which doesn't auto-map to expiresInSec.
        FirebaseUser user  = new FirebaseUser();
        user.localId       = optString(resp, "localId");
        user.email         = optString(resp, "email");
        user.displayName   = optString(resp, "displayName");
        user.idToken       = optString(resp, "idToken");
        user.refreshToken  = optString(resp, "refreshToken");
        if (resp.has("expiresIn") && !resp.get("expiresIn").isJsonNull()) {
            user.expiresInSec = Long.parseLong(resp.get("expiresIn").getAsString());
        }
        user.markObtainedNow();
        AuthSession.signIn(user);
        return user;
    }

    private static String optString(JsonObject o, String key) {
        return (o.has(key) && !o.get(key).isJsonNull()) ? o.get(key).getAsString() : null;
    }

    /**
     * Returns the current user with a valid id token, refreshing silently if
     * the token has expired. Returns null if nobody is signed in.
     */
    public static FirebaseUser ensureValidToken(AuthConfig config) throws Exception {
        AuthSession.load();
        FirebaseUser user = AuthSession.currentUser();
        if (user == null) return null;
        if (user.isIdTokenExpired()) return refreshToken(config, user);
        return user;
    }

    /**
     * Pulls a fresh copy of the user's profile from Firebase (display name, photo URL,
     * email-verified status, account creation time) and updates the persisted session.
     * Requires a valid id token — call {@link #ensureValidToken} first if unsure.
     */
    public static FirebaseUser fetchUserInfo(AuthConfig config, FirebaseUser user) throws Exception {
        String url  = "https://identitytoolkit.googleapis.com/v1/accounts:lookup?key=" + config.firebaseApiKey();
        String body = "{\"idToken\":\"" + user.idToken + "\"}";
        JsonObject resp = postJson(url, body);

        if (resp.has("users") && resp.getAsJsonArray("users").size() > 0) {
            JsonObject info = resp.getAsJsonArray("users").get(0).getAsJsonObject();
            if (info.has("displayName"))   user.displayName   = info.get("displayName").getAsString();
            if (info.has("photoUrl"))      user.photoUrl      = info.get("photoUrl").getAsString();
            if (info.has("emailVerified")) user.emailVerified = info.get("emailVerified").getAsBoolean();
            if (info.has("createdAt"))     user.createdAt     = info.get("createdAt").getAsLong();
        }

        AuthSession.signIn(user);
        return user;
    }

    /**
     * Silently refreshes the id token using the stored refresh token.
     */
    public static FirebaseUser refreshToken(AuthConfig config, FirebaseUser user) throws Exception {
        if (user.refreshToken == null || user.refreshToken.isBlank()) {
            throw new IllegalStateException("No refresh token stored — user must sign in again.");
        }
        String url  = "https://securetoken.googleapis.com/v1/token?key=" + encode(config.firebaseApiKey());
        String body = "grant_type=refresh_token&refresh_token=" + encode(user.refreshToken);
        JsonObject resp = postForm(url, body);

        user.idToken      = resp.get("id_token").getAsString();
        user.refreshToken = resp.get("refresh_token").getAsString();
        user.expiresInSec = resp.get("expires_in").getAsLong();
        user.markObtainedNow();
        AuthSession.signIn(user);
        return user;
    }

    // ── private helpers ───────────────────────────────────────────────────────

    /**
     * Binds a one-shot local HTTP server and waits for Google to redirect back
     * with the authorization code. Sends a friendly response to the browser tab.
     */
    private static String waitForCode(int port, String expectedState) throws Exception {
        try (ServerSocket server = new ServerSocket(port)) {
            server.setSoTimeout(120_000); // give the user 2 minutes to sign in
            try (Socket conn = server.accept()) {
                BufferedReader reader = new BufferedReader(
                    new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
                String requestLine = reader.readLine(); // "GET /?code=...&state=... HTTP/1.1"

                String code  = extractParam(requestLine, "code");
                String state = extractParam(requestLine, "state");

                String html = "<html><head>"
                    + "<style>body{font-family:sans-serif;text-align:center;margin-top:80px;}</style>"
                    + "</head><body>"
                    + "<h2 style='color:#800000'>LabLife</h2>"
                    + "<p>Sign-in complete! You can close this tab and return to the app.</p>"
                    + "</body></html>";
                byte[] htmlBytes = html.getBytes(StandardCharsets.UTF_8);

                try (OutputStream out = conn.getOutputStream()) {
                    PrintWriter pw = new PrintWriter(out);
                    pw.print("HTTP/1.1 200 OK\r\n");
                    pw.print("Content-Type: text/html; charset=UTF-8\r\n");
                    pw.print("Content-Length: " + htmlBytes.length + "\r\n");
                    pw.print("Connection: close\r\n\r\n");
                    pw.flush();
                    out.write(htmlBytes);
                }

                if (!expectedState.equals(state)) {
                    throw new SecurityException("OAuth state mismatch — possible CSRF.");
                }
                if (code == null || code.isBlank()) {
                    String error = extractParam(requestLine, "error");
                    throw new RuntimeException("No authorization code in callback"
                        + (error != null ? ": " + error : "."));
                }
                return code;
            }
        }
    }

    /** Exchanges a Google auth code for a Google id_token. */
    private static String exchangeCodeForIdToken(AuthConfig cfg, String code, String redirectUri) throws Exception {
        String body = "code="         + encode(code)
            + "&client_id="           + encode(cfg.googleClientId())
            + "&client_secret="       + encode(cfg.googleClientSecret())
            + "&redirect_uri="        + encode(redirectUri)
            + "&grant_type=authorization_code";

        JsonObject resp = postForm("https://oauth2.googleapis.com/token", body);
        if (!resp.has("id_token")) {
            throw new RuntimeException("Google token exchange failed: " + resp);
        }
        return resp.get("id_token").getAsString();
    }

    /** Exchanges a Google id_token for a Firebase id_token via the Firebase REST API. */
    private static FirebaseUser signInWithFirebase(String apiKey, String googleIdToken) throws Exception {
        String url = "https://identitytoolkit.googleapis.com/v1/accounts:signInWithIdp?key=" + apiKey;

        JsonObject payload = new JsonObject();
        payload.addProperty("postBody", "id_token=" + encode(googleIdToken) + "&providerId=google.com");
        payload.addProperty("requestUri", "http://localhost");
        payload.addProperty("returnIdpCredential", true);
        payload.addProperty("returnSecureToken", true);

        JsonObject resp = postJson(url, payload.toString());
        FirebaseUser user = GSON.fromJson(resp, FirebaseUser.class);
        user.markObtainedNow();
        return user;
    }

    private static JsonObject postForm(String url, String formBody) throws Exception {
        return post(url, formBody.getBytes(StandardCharsets.UTF_8), "application/x-www-form-urlencoded");
    }

    private static JsonObject postJson(String url, String json) throws Exception {
        return post(url, json.getBytes(StandardCharsets.UTF_8), "application/json");
    }

    private static JsonObject post(String url, byte[] body, String contentType) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
        conn.setRequestMethod("POST");
        conn.setDoOutput(true);
        conn.setRequestProperty("Content-Type", contentType);
        conn.setRequestProperty("Content-Length", String.valueOf(body.length));
        conn.setConnectTimeout(15_000);
        conn.setReadTimeout(15_000);

        try (OutputStream out = conn.getOutputStream()) {
            out.write(body);
        }

        int status = conn.getResponseCode();
        InputStream stream = (status >= 400) ? conn.getErrorStream() : conn.getInputStream();
        String responseText;
        try (stream) {
            responseText = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }

        JsonObject parsed = GSON.fromJson(responseText, JsonObject.class);
        if (status >= 400) {
            String message = (parsed != null && parsed.has("error"))
                ? parsed.getAsJsonObject("error").get("message").getAsString()
                : "HTTP " + status;
            throw new RuntimeException(message);
        }
        return parsed;
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    /** Pulls a named query-string param out of a raw HTTP request line. */
    private static String extractParam(String requestLine, String name) {
        if (requestLine == null) return null;
        String marker = name + "=";
        int start = requestLine.indexOf(marker);
        if (start < 0) return null;
        start += marker.length();
        int end = requestLine.indexOf('&', start);
        if (end < 0) end = requestLine.indexOf(' ', start);
        if (end < 0) end = requestLine.length();
        return requestLine.substring(start, end);
    }
}
