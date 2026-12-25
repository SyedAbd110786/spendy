package com.spendy.common.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.*;

/** Amount must be a positive integer number of paisa (amount_paisa > 0). */
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = PositiveAmountValidator.class)
public @interface PositiveAmount {
    String message() default "Enter an amount greater than 0";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
