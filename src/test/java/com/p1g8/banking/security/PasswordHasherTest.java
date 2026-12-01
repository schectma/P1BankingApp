package com.p1g8.banking.security;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PasswordHasherTest {
    private final PasswordHasher passwordHasher = new PasswordHasher();

    @Test
    void verifyAcceptsThePasswordUsedToCreateHash() {
        String hash = passwordHasher.hash("correct horse battery staple");

        assertTrue(passwordHasher.verify("correct horse battery staple", hash));
    }

    @Test
    void verifyRejectsIncorrectOrMalformedCredentials() {
        String hash = passwordHasher.hash("correct horse battery staple");

        assertFalse(passwordHasher.verify("wrong password", hash));
        assertFalse(passwordHasher.verify(" ", hash));
        assertFalse(passwordHasher.verify("password", "not-a-password-hash"));
        assertFalse(passwordHasher.verify(
                "password",
                "pbkdf2-sha256$999999999999$invalid$invalid"));
    }
}
