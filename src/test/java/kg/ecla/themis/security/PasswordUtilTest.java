package kg.ecla.themis.security;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PasswordUtilTest {
    @Test
    void acceptsOnlyTheRightPassword() throws Exception {
        String stored = PasswordUtil.hash("correct horse".toCharArray());
        assertTrue(PasswordUtil.verify("correct horse".toCharArray(), stored));
        assertFalse(PasswordUtil.verify("Correct horse".toCharArray(), stored));
        assertFalse(stored.contains("correct"));
    }

    @Test
    void samePasswordGivesDifferentHashes() throws Exception {
        assertNotEquals(PasswordUtil.hash("password1".toCharArray()), PasswordUtil.hash("password1".toCharArray()));
    }
}
