package com.example.authservice.util;

import java.util.regex.Pattern;

public class PasswordValidator {
    private static final int MIN_LENGTH = 8;
    private static final Pattern UPPERCASE = Pattern.compile("[A-Z]");
    private static final Pattern LOWERCASE = Pattern.compile("[a-z]");
    private static final Pattern DIGIT = Pattern.compile("[0-9]");
    private static final Pattern SPECIAL_CHAR = Pattern.compile("[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>\\/?]");

    public static ValidationResult validate(String password) {
        if (password == null || password.isEmpty()) {
            return new ValidationResult(false, "Password is required");
        }

        if (password.length() < MIN_LENGTH) {
            return new ValidationResult(false, "Password must be at least 8 characters long");
        }

        if (!UPPERCASE.matcher(password).find()) {
            return new ValidationResult(false, "Password must contain at least one uppercase letter");
        }

        if (!LOWERCASE.matcher(password).find()) {
            return new ValidationResult(false, "Password must contain at least one lowercase letter");
        }

        if (!DIGIT.matcher(password).find()) {
            return new ValidationResult(false, "Password must contain at least one number");
        }

        if (!SPECIAL_CHAR.matcher(password).find()) {
            return new ValidationResult(false, "Password must contain at least one special character");
        }

        return new ValidationResult(true, "");
    }

    public static class ValidationResult {
        public boolean valid;
        public String message;

        public ValidationResult(boolean valid, String message) {
            this.valid = valid;
            this.message = message;
        }
    }
}
