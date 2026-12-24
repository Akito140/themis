package kg.ecla.themis.security;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Turns a password into a salted PBKDF2 hash. A hash cannot be turned back into the password:
 * at login we hash what the user typed and compare the two hashes.
 */
public final class PasswordUtil {
    private static final int ITERATIONS = 600_000; // makes guessing passwords slow
    private static final int KEY_BITS = 256;
    private static final int SALT_BYTES = 16;

    private PasswordUtil() {
    }

    /** Returns "salt:hash" in Base64. This is the only thing about the password that is stored. */
    public static String hash(char[] password) throws GeneralSecurityException {
        byte[] salt = newSalt();
        byte[] hash = pbkdf2(password, salt);
        Base64.Encoder encoder = Base64.getEncoder();
        return encoder.encodeToString(salt) + ":" + encoder.encodeToString(hash);
    }

    public static boolean verify(char[] password, String stored) throws GeneralSecurityException {
        String[] parts = stored.split(":");
        byte[] salt = Base64.getDecoder().decode(parts[0]);
        byte[] expected = Base64.getDecoder().decode(parts[1]);
        // isEqual always takes the same time, so the time does not show how many bytes matched
        return MessageDigest.isEqual(expected, pbkdf2(password, salt));
    }

    /** A random salt makes two equal passwords give different hashes. */
    public static byte[] newSalt() {
        byte[] salt = new byte[SALT_BYTES];
        new SecureRandom().nextBytes(salt);
        return salt;
    }

    static byte[] pbkdf2(char[] password, byte[] salt) throws GeneralSecurityException {
        PBEKeySpec spec = new PBEKeySpec(password, salt, ITERATIONS, KEY_BITS);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } finally {
            spec.clearPassword();
        }
    }
}
