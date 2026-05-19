package edu.uchicago.ucls.lablife.auth;

import java.time.Instant;

/**
 * A signed-in Lab user, as returned by Firebase Auth's
 * {@code accounts:signInWithIdp} endpoint (Google sign-in).
 *
 * <p>Public, no-arg-constructable fields so Gson can serialize this straight
 * to/from {@code ~/.lablife/session.json}. {@link #obtainedAtEpochSec} is set
 * by us when the tokens arrive so we can tell when the short-lived
 * {@link #idToken} has expired (the {@link #refreshToken} outlives it).
 */
public class FirebaseUser {

    public String localId;       // Firebase UID
    public String email;
    public String displayName;
    public String photoUrl;

    public String idToken;       // short-lived (~1h) auth token
    public String refreshToken;  // long-lived, used to mint new id tokens
    public long   expiresInSec;  // lifetime of idToken, per Firebase
    public long   obtainedAtEpochSec;

    public FirebaseUser() { }

    /** Stamps the acquisition time; call right after the tokens are received. */
    public void markObtainedNow() {
        this.obtainedAtEpochSec = Instant.now().getEpochSecond();
    }

    /** True once the id token is past (or within 60s of) its expiry. */
    public boolean isIdTokenExpired() {
        if (idToken == null || idToken.isBlank()) return true;
        long expiresAt = obtainedAtEpochSec + expiresInSec;
        return Instant.now().getEpochSecond() >= (expiresAt - 60);
    }

    /** A friendly name for the UI, falling back to the email's local part. */
    public String shortName() {
        if (displayName != null && !displayName.isBlank()) return displayName;
        if (email != null && email.contains("@")) return email.substring(0, email.indexOf('@'));
        return email != null ? email : "Lab student";
    }
}
