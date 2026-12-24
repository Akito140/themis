package kg.ecla.themis.security;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Encrypts single values with AES-GCM. The key is made from the password at login,
 * lives only in this object and is dropped at logout. It is never written to disk.
 */
public class Crypto {
    private static final String ALGORITHM = "AES/GCM/NoPadding";
    private static final int IV_BYTES = 12;
    private static final int TAG_BITS = 128; // lets decrypt() notice a changed value

    private SecretKey key;

    public Crypto(char[] password, byte[] keySalt) throws GeneralSecurityException {
        byte[] raw = PasswordUtil.pbkdf2(password, keySalt);
        key = new SecretKeySpec(raw, "AES"); // makes its own copy of raw
        Arrays.fill(raw, (byte) 0);
    }

    /** Returns Base64 of IV + encrypted text. Every value gets a new random IV. */
    public String encrypt(String plain) {
        try {
            byte[] iv = new byte[IV_BYTES];
            new SecureRandom().nextBytes(iv);
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.ENCRYPT_MODE, requireKey(), new GCMParameterSpec(TAG_BITS, iv));
            byte[] encrypted = cipher.doFinal(plain.getBytes(StandardCharsets.UTF_8));
            byte[] out = ByteBuffer.allocate(IV_BYTES + encrypted.length).put(iv).put(encrypted).array();
            return Base64.getEncoder().encodeToString(out);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Could not encrypt a value", e);
        }
    }

    public String decrypt(String stored) {
        try {
            byte[] all = Base64.getDecoder().decode(stored);
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.DECRYPT_MODE, requireKey(), new GCMParameterSpec(TAG_BITS, all, 0, IV_BYTES));
            byte[] plain = cipher.doFinal(all, IV_BYTES, all.length - IV_BYTES);
            return new String(plain, StandardCharsets.UTF_8);
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            throw new IllegalStateException("Could not decrypt a value: wrong key or damaged data", e);
        }
    }

    /** Called at logout. After this the object can no longer read or write anything. */
    public void clear() {
        key = null;
    }

    private SecretKey requireKey() {
        if (key == null) {
            throw new IllegalStateException("The user is logged out");
        }
        return key;
    }
}
