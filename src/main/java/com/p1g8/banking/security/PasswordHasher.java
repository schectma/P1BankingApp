package com.p1g8.banking.security;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public final class PasswordHasher {
    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final String HASH_FORMAT = "pbkdf2-sha256";
    private static final int ITERATIONS = 210_000;
    private static final int MAX_VERIFICATION_ITERATIONS = 1_000_000;
    private static final int SALT_LENGTH_BYTES = 16;
    private static final int KEY_LENGTH_BITS = 256;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    public String hash(String password) {
        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException("Password must not be blank");
        }

        byte[] salt = new byte[SALT_LENGTH_BYTES];
        SECURE_RANDOM.nextBytes(salt);
        char[] passwordChars = password.toCharArray();
        PBEKeySpec keySpec =
                new PBEKeySpec(passwordChars, salt, ITERATIONS, KEY_LENGTH_BITS);
        Arrays.fill(passwordChars, '\0');

        try {
            byte[] hash = SecretKeyFactory.getInstance(ALGORITHM)
                    .generateSecret(keySpec)
                    .getEncoded();
            Base64.Encoder encoder = Base64.getUrlEncoder().withoutPadding();
            return "pbkdf2-sha256$" + ITERATIONS + "$"
                    + encoder.encodeToString(salt) + "$"
                    + encoder.encodeToString(hash);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Password hashing is unavailable", e);
        } finally {
            keySpec.clearPassword();
        }
    }

    public boolean verify(String password, String encodedHash) {
        if (password == null || password.isBlank() || encodedHash == null) {
            return false;
        }

        String[] parts = encodedHash.split("\\$", -1);
        if (parts.length != 4 || !HASH_FORMAT.equals(parts[0])) {
            return false;
        }

        int iterations;
        byte[] salt;
        byte[] expectedHash;
        try {
            iterations = Integer.parseInt(parts[1]);
            salt = Base64.getUrlDecoder().decode(parts[2]);
            expectedHash = Base64.getUrlDecoder().decode(parts[3]);
        } catch (IllegalArgumentException e) {
            return false;
        }

        if (iterations < 1
                || iterations > MAX_VERIFICATION_ITERATIONS
                || salt.length != SALT_LENGTH_BYTES
                || expectedHash.length != KEY_LENGTH_BITS / Byte.SIZE) {
            return false;
        }

        char[] passwordChars = password.toCharArray();
        PBEKeySpec keySpec =
                new PBEKeySpec(passwordChars, salt, iterations, KEY_LENGTH_BITS);
        Arrays.fill(passwordChars, '\0');

        byte[] actualHash = null;
        try {
            actualHash = SecretKeyFactory.getInstance(ALGORITHM)
                    .generateSecret(keySpec)
                    .getEncoded();
            return MessageDigest.isEqual(expectedHash, actualHash);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Password verification is unavailable", e);
        } finally {
            keySpec.clearPassword();
            Arrays.fill(passwordChars, '\0');
            Arrays.fill(salt, (byte) 0);
            Arrays.fill(expectedHash, (byte) 0);
            if (actualHash != null) {
                Arrays.fill(actualHash, (byte) 0);
            }
        }
    }
}
