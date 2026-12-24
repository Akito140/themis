package kg.ecla.themis.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Base64;
import org.junit.jupiter.api.Test;

class CryptoTest {
    private static final byte[] SALT = new byte[16];

    @Test
    void decryptsWhatItEncrypted() throws Exception {
        Crypto crypto = new Crypto("password1".toCharArray(), SALT);
        String text = "Айбек Асанов, +996 555 123 456";
        assertEquals(text, crypto.decrypt(crypto.encrypt(text)));
        assertEquals("", crypto.decrypt(crypto.encrypt("")));
        assertNotEquals(crypto.encrypt(text), crypto.encrypt(text)); // a new IV every time
    }

    @Test
    void refusesWrongKeyAndChangedValue() throws Exception {
        Crypto crypto = new Crypto("password1".toCharArray(), SALT);
        String stored = crypto.encrypt("secret");
        Crypto other = new Crypto("password2".toCharArray(), SALT);
        assertThrows(IllegalStateException.class, () -> other.decrypt(stored));

        byte[] changed = Base64.getDecoder().decode(stored);
        changed[changed.length - 1] ^= 1;
        String damaged = Base64.getEncoder().encodeToString(changed);
        assertThrows(IllegalStateException.class, () -> crypto.decrypt(damaged));
    }

    @Test
    void worksOnlyUntilLogout() throws Exception {
        Crypto crypto = new Crypto("password1".toCharArray(), SALT);
        String stored = crypto.encrypt("secret");
        crypto.clear();
        assertThrows(IllegalStateException.class, () -> crypto.decrypt(stored));
    }
}
