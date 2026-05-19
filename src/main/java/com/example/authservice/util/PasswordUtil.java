package com.example.authservice.util;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;

public class PasswordUtil {

    private static final String ALGORITHM = "SHA-256";
    private static final SecureRandom random = new SecureRandom();

    public static String hashPassword(String password) {
        try {
            // Generate salt
            byte[] salt = new byte[16];
            random.nextBytes(salt);

            // Hash password with salt
            MessageDigest md = MessageDigest.getInstance(ALGORITHM);
            md.update(salt);
            byte[] hashedPassword = md.digest(password.getBytes());

            // Combine salt + hash
            byte[] saltAndHash = new byte[salt.length + hashedPassword.length];
            System.arraycopy(salt, 0, saltAndHash, 0, salt.length);
            System.arraycopy(hashedPassword, 0, saltAndHash, salt.length, hashedPassword.length);

            // Encode to Base64
            return Base64.getEncoder().encodeToString(saltAndHash);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("Error hashing password", e);
        }
    }

    public static boolean verifyPassword(String password, String hashedPassword) {
        try {
            // Decode Base64
            byte[] saltAndHash = Base64.getDecoder().decode(hashedPassword);

            // Extract salt
            byte[] salt = new byte[16];
            System.arraycopy(saltAndHash, 0, salt, 0, salt.length);

            // Hash the provided password with the extracted salt
            MessageDigest md = MessageDigest.getInstance(ALGORITHM);
            md.update(salt);
            byte[] hashedProvidedPassword = md.digest(password.getBytes());

            // Compare hashes
            for (int i = 0; i < hashedProvidedPassword.length; i++) {
                if (hashedProvidedPassword[i] != saltAndHash[salt.length + i]) {
                    return false;
                }
            }
            return true;
        } catch (NoSuchAlgorithmException | IllegalArgumentException e) {
            throw new RuntimeException("Error verifying password", e);
        }
    }
}
