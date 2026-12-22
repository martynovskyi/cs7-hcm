package com.cs7.hcm.identity.account;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** 8-64 characters with a Latin letter and a digit. Reports only the first broken rule. */
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = Password.Validator.class)
@interface Password {

    String message() default "Пароль має містити від 8 до 64 символів";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validator implements ConstraintValidator<Password, String> {

        @Override
        public boolean isValid(String value, ConstraintValidatorContext context) {
            if (value == null || value.length() < 8 || value.length() > 64) return false;
            if (value.chars().noneMatch(c -> c >= 'A' && c <= 'Z' || c >= 'a' && c <= 'z')) {
                return fail(context, "Пароль має містити хоча б одну літеру");
            }
            if (value.chars().noneMatch(c -> c >= '0' && c <= '9')) {
                return fail(context, "Пароль має містити хоча б одну цифру");
            }
            return true;
        }

        private static boolean fail(ConstraintValidatorContext context, String message) {
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(message).addConstraintViolation();
            return false;
        }
    }
}
