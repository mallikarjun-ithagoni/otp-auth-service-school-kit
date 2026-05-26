package com.example.authservice.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.lang.reflect.Field;

public class PasswordMatchValidator implements ConstraintValidator<ValidPasswordMatch, Object> {
    private String passwordField;
    private String confirmPasswordField;

    @Override
    public void initialize(ValidPasswordMatch constraintAnnotation) {
        this.passwordField = constraintAnnotation.passwordField();
        this.confirmPasswordField = constraintAnnotation.confirmPasswordField();
    }

    @Override
    public boolean isValid(Object value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }

        try {
            Field passwordFieldObj = value.getClass().getDeclaredField(passwordField);
            Field confirmPasswordFieldObj = value.getClass().getDeclaredField(confirmPasswordField);

            passwordFieldObj.setAccessible(true);
            confirmPasswordFieldObj.setAccessible(true);

            Object passwordValue = passwordFieldObj.get(value);
            Object confirmPasswordValue = confirmPasswordFieldObj.get(value);

            if (passwordValue == null || confirmPasswordValue == null) {
                return true;
            }

            boolean isValid = passwordValue.equals(confirmPasswordValue);
            if (!isValid) {
                context.disableDefaultConstraintViolation();
                context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
                        .addPropertyNode(confirmPasswordField)
                        .addConstraintViolation();
            }
            return isValid;
        } catch (NoSuchFieldException | IllegalAccessException e) {
            return false;
        }
    }
}
