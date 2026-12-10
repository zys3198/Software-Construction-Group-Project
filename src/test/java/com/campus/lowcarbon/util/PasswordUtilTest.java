package com.campus.lowcarbon.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordUtilTest {

    @Test
    void saltIsRandomHex() {
        String first = PasswordUtil.newSalt();
        String second = PasswordUtil.newSalt();
        assertEquals(32, first.length());
        assertTrue(first.matches("[0-9a-f]{32}"));
        assertNotEquals(first, second);
    }

    @Test
    void hashIsStableAndMatches() {
        String salt = PasswordUtil.newSalt();
        String hash = PasswordUtil.hash(salt, "Test123456");
        assertEquals(64, hash.length());
        assertEquals(hash, PasswordUtil.hash(salt, "Test123456"));
        assertTrue(PasswordUtil.matches("Test123456", salt, hash));
        assertFalse(PasswordUtil.matches("Test123457", salt, hash));
        assertFalse(PasswordUtil.matches(null, salt, hash));
        assertFalse(PasswordUtil.matches("Test123456", null, hash));
        assertFalse(PasswordUtil.matches("Test123456", salt, null));
    }
}
