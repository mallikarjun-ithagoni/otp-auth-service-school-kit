package com.example.authservice.validation;

import com.example.authservice.util.PasswordValidator;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class PasswordConstraintValidator implements ConstraintValidator<ValidPassword, String> {

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        // Allow null/blank - use @NotNull/@NotBlank for presence validation
        if (value == null || value.isBlank()) {
            return true;
        }

        PasswordValidator.ValidationResult result = PasswordValidator.validate(value);
        if (!result.valid) {
            addConstraintViolation(context, result.message);
            return false;
        }
        return true;
    }

    private void addConstraintViolation(ConstraintValidatorContext context, String message) {
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(message).addConstraintViolation();
    }
}
