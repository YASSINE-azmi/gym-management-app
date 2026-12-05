package com.gym.util;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PasswordHasherTest {

    @Test
    void matchesOnlyTheRightPassword() {
        String salt = PasswordHasher.newSalt();
        String hash = PasswordHasher.hash("secret123", salt);

        assertTrue(PasswordHasher.matches("secret123", salt, hash));
        assertFalse(PasswordHasher.matches("secret124", salt, hash));
        assertFalse(PasswordHasher.matches("", salt, hash));
    }

    @Test
    void sameSaltGivesSameHashDifferentSaltDoesNot() {
        String salt = PasswordHasher.newSalt();
        String other = PasswordHasher.newSalt();

        assertNotEquals(salt, other);
        assertTrue(PasswordHasher.hash("pw", salt).equals(PasswordHasher.hash("pw", salt)));
        assertNotEquals(PasswordHasher.hash("pw", salt), PasswordHasher.hash("pw", other));
    }
}
