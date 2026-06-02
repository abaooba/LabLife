package edu.uchicago.ucls.lablife.util;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Encrypts small secrets (auth tokens) at rest with AES-256-GCM. The key is
 * generated once and kept at {@code ~/.lablife/.keystore}, locked to the owner.
 *
 * <p>This protects tokens from casual reading, backups, and home directories
 * that get synced to the cloud. It is not a defence against a determined
 * attacker who already has full read access to this account (they could read
 * the key too) — for that you'd need an OS keychain. It's a meaningful upgrade
 * over storing the long-lived refresh token in plaintext.
 */
public final class SecureStore {

    private static final Path KEY_FILE =
        Paths.get(System.getProperty("user.home"), ".lablife", ".keystore");

    private static final int GCM_TAG_BITS = 128;
    private static final int IV_BYTES     = 12;
    private static final SecureRandom RNG = new SecureRandom();

    private static SecretKey cachedKey;

    private SecureStore() { }

    /** Returns base64( iv || ciphertext+tag ) for the given plaintext. */
    public static synchronized String encrypt(String plaintext) throws GeneralSecurityIO {
        try {
            byte[] iv = new byte[IV_BYTES];
            RNG.nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, key(), new GCMParameterSpec(GCM_TAG_BITS, iv));
            byte[] ct = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));

            byte[] out = new byte[iv.length + ct.length];
            System.arraycopy(iv, 0, out, 0, iv.length);
            System.arraycopy(ct, 0, out, iv.length, ct.length);
            return Base64.getEncoder().encodeToString(out);
        } catch (Exception e) {
            throw new GeneralSecurityIO("encrypt failed", e);
        }
    }

    /** Reverses {@link #encrypt}; throws if the input isn't valid ciphertext for our key. */
    public static synchronized String decrypt(String encoded) throws GeneralSecurityIO {
        try {
            byte[] all = Base64.getDecoder().decode(encoded);
            if (all.length <= IV_BYTES) throw new IllegalArgumentException("too short");
            byte[] iv = new byte[IV_BYTES];
            byte[] ct = new byte[all.length - IV_BYTES];
            System.arraycopy(all, 0, iv, 0, IV_BYTES);
            System.arraycopy(all, IV_BYTES, ct, 0, ct.length);

            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, key(), new GCMParameterSpec(GCM_TAG_BITS, iv));
            return new String(cipher.doFinal(ct), StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new GeneralSecurityIO("decrypt failed", e);
        }
    }

    /** Loads the AES key, generating and persisting one on first use. */
    private static SecretKey key() throws IOException {
        if (cachedKey != null) return cachedKey;
        if (Files.exists(KEY_FILE)) {
            byte[] raw = Base64.getDecoder().decode(Files.readString(KEY_FILE).trim());
            cachedKey = new SecretKeySpec(raw, "AES");
            return cachedKey;
        }
        try {
            KeyGenerator gen = KeyGenerator.getInstance("AES");
            gen.init(256);
            SecretKey k = gen.generateKey();
            Files.createDirectories(KEY_FILE.getParent());
            AtomicFiles.writeString(KEY_FILE, Base64.getEncoder().encodeToString(k.getEncoded()));
            AtomicFiles.restrictToOwner(KEY_FILE, false);
            cachedKey = k;
            return cachedKey;
        } catch (Exception e) {
            throw new IOException("Could not create encryption key", e);
        }
    }

    /** Checked wrapper so callers can cleanly fall back (e.g. to legacy plaintext). */
    public static final class GeneralSecurityIO extends Exception {
        public GeneralSecurityIO(String msg, Throwable cause) { super(msg, cause); }
    }
}
