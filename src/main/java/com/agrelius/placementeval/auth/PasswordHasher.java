package com.agrelius.placementeval.auth;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import java.util.Objects;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import com.agrelius.placementeval.exceptions.AuthenticationException;

/**
 * PBKDF2WithHmacSHA256 password hasher using 16-byte random salts and constant-time comparison.
 */
public final class PasswordHasher {

    public static final String ALGORITHM = "PBKDF2WithHmacSHA256";
    public static final int ITERATIONS = 65_536;
    public static final int KEY_LENGTH_BITS = 256;
    public static final int SALT_LENGTH_BYTES = 16;

    /**
     * Encoded PBKDF2 hash and salt pair.
     */
    public static final class HashedPassword {
        private final String hashBase64;
        private final String saltBase64;

        public HashedPassword(String hashBase64, String saltBase64) {
            this.hashBase64 = Objects.requireNonNull(hashBase64, "hashBase64 must not be null");
            this.saltBase64 = Objects.requireNonNull(saltBase64, "saltBase64 must not be null");
        }

        public String hashBase64() {
            return hashBase64;
        }

        public String saltBase64() {
            return saltBase64;
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) {
                return true;
            }
            if (!(other instanceof HashedPassword)) {
                return false;
            }
            HashedPassword that = (HashedPassword) other;
            return Objects.equals(hashBase64, that.hashBase64)
                    && Objects.equals(saltBase64, that.saltBase64);
        }

        @Override
        public int hashCode() {
            return Objects.hash(hashBase64, saltBase64);
        }

        @Override
        public String toString() {
            return "HashedPassword[saltBase64=" + saltBase64 + "]";
        }
    }

    private final SecureRandom secureRandom;

    public PasswordHasher() {
        this(new SecureRandom());
    }

    public PasswordHasher(SecureRandom secureRandom) {
        this.secureRandom = Objects.requireNonNull(secureRandom, "secureRandom must not be null");
    }

    public HashedPassword hash(String rawPassword) {
        Objects.requireNonNull(rawPassword, "rawPassword must not be null");
        char[] chars = rawPassword.toCharArray();
        try {
            return hash(chars);
        } finally {
            Arrays.fill(chars, '\0');
        }
    }

    public HashedPassword hash(char[] rawPassword) {
        if (rawPassword == null || rawPassword.length == 0) {
            throw new AuthenticationException("Password must not be empty.");
        }
        byte[] salt = new byte[SALT_LENGTH_BYTES];
        secureRandom.nextBytes(salt);
        byte[] derived = deriveKey(rawPassword, salt);
        return new HashedPassword(
                Base64.getEncoder().encodeToString(derived),
                Base64.getEncoder().encodeToString(salt)
        );
    }

    public boolean verify(String candidatePassword, String expectedHashBase64, String saltBase64) {
        if (candidatePassword == null) {
            return false;
        }
        char[] chars = candidatePassword.toCharArray();
        try {
            return verify(chars, expectedHashBase64, saltBase64);
        } finally {
            Arrays.fill(chars, '\0');
        }
    }

    public boolean verify(char[] candidatePassword, String expectedHashBase64, String saltBase64) {
        if (candidatePassword == null || candidatePassword.length == 0
                || expectedHashBase64 == null || expectedHashBase64.isBlank()
                || saltBase64 == null || saltBase64.isBlank()) {
            return false;
        }
        byte[] salt;
        byte[] expectedHash;
        try {
            salt = Base64.getDecoder().decode(saltBase64.trim());
            expectedHash = Base64.getDecoder().decode(expectedHashBase64.trim());
        } catch (IllegalArgumentException ex) {
            return false;
        }
        byte[] actualHash = deriveKey(candidatePassword, salt);
        return MessageDigest.isEqual(actualHash, expectedHash);
    }

    private static byte[] deriveKey(char[] password, byte[] salt) {
        char[] copy = Arrays.copyOf(password, password.length);
        PBEKeySpec spec = new PBEKeySpec(copy, salt, ITERATIONS, KEY_LENGTH_BITS);
        try {
            SecretKeyFactory factory = SecretKeyFactory.getInstance(ALGORITHM);
            return factory.generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("PBKDF2WithHmacSHA256 unavailable on this JVM", ex);
        } finally {
            spec.clearPassword();
            Arrays.fill(copy, '\0');
        }
    }
}
