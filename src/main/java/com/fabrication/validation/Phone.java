package com.fabrication.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.*;

/** Phone number: digits, spaces, +, -, brackets; 7-20 characters. Blank is allowed (combine with @NotBlank if required). */
@Documented
@Constraint(validatedBy = PhoneValidator.class)
@Target({ElementType.FIELD, ElementType.METHOD, ElementType.PARAMETER, ElementType.ANNOTATION_TYPE, ElementType.CONSTRUCTOR})
@Retention(RetentionPolicy.RUNTIME)
public @interface Phone {
    String message() default "Enter a valid phone number (digits, spaces, + - ( ) only)";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
