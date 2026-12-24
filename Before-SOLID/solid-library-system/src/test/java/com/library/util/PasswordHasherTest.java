package com.library.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PasswordHasherTest {

    @Test
    void hashesAndVerifiesMatchingPassword() {
        String hash = PasswordHasher.hash("StrongPass#2026");
        assertTrue(hash.startsWith("pbkdf2$"));
        assertTrue(PasswordHasher.verify("StrongPass#2026", hash));
        assertFalse(PasswordHasher.verify("WrongPassword", hash));
    }

    @Test
    void generatesDifferentSaltsForSamePassword() {
        String h1 = PasswordHasher.hash("SamePassword1");
        String h2 = PasswordHasher.hash("SamePassword1");
        assertNotEquals(h1, h2);
    }

    @Test
    void rejectsMalformedHashOrBlankPassword() {
        assertFalse(PasswordHasher.verify("abc", "not-a-valid-hash"));
        assertFalse(PasswordHasher.verify(null, "pbkdf2$1$a$b"));
        assertThrows(IllegalArgumentException.class, () -> PasswordHasher.hash("   "));
    }
}
