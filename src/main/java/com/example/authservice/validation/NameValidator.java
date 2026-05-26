package com.example.authservice.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class NameValidator implements ConstraintValidator<ValidName, String> {
    private static final int MIN_LENGTH = 2;

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        // Allow null/blank - use @NotNull/@NotBlank for presence validation
        if (value == null || value.isBlank()) {
            return true;
        }
        if (value.length() < MIN_LENGTH) {
            addConstraintViolation(context, "Name must be at least " + MIN_LENGTH + " characters");
            return false;
        }
        return true;
    }

    private void addConstraintViolation(ConstraintValidatorContext context, String message) {
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(message).addConstraintViolation();
    }
}
