package com.example.authservice.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.util.regex.Pattern;

public class OtpValidator implements ConstraintValidator<ValidOtp, String> {
    private static final Pattern OTP_PATTERN = Pattern.compile("^\\d{6}$");

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        // Allow null/blank - use @NotNull/@NotBlank for presence validation
        if (value == null || value.isBlank()) {
            return true;
        }
        return OTP_PATTERN.matcher(value).matches();
    }

    private void addConstraintViolation(ConstraintValidatorContext context, String message) {
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(message).addConstraintViolation();
    }
}
