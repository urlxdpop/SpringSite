package com.codewithmosh.store;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;

@IntegrationTest
class PasswordHashingTests {
    @Autowired PasswordEncoder encoder;

    @Test
    void samePasswordGivesDifferentHashesBecauseOfSalt() {
        String h1 = encoder.encode("Passw0rd!x");
        String h2 = encoder.encode("Passw0rd!x");

        assertNotEquals(h1, h2);
        assertTrue(encoder.matches("Passw0rd!x", h1));
        assertTrue(encoder.matches("Passw0rd!x", h2));
        assertTrue(h1.matches("^\\$2a\\$12\\$[./A-Za-z0-9]{53}$"));
    }
}