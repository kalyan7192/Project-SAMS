package com.sams.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;

class PasswordEncodingTest {

    @Test
    void bcryptHashesPasswordAndMatchesProperly() {
        PasswordEncoder encoder = new BCryptPasswordEncoder(12);
        String raw = "College@2026";
        String hash = encoder.encode(raw);

        assertNotEquals(raw, hash);
        assertTrue(hash.startsWith("$2a$12$") || hash.startsWith("$2b$12$"));
        assertTrue(encoder.matches(raw, hash));
        assertFalse(encoder.matches("WrongPassword", hash));
    }
}
