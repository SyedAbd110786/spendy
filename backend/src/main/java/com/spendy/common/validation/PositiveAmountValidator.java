package com.spendy.common.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class PositiveAmountValidator implements ConstraintValidator<PositiveAmount, Long> {
    @Override
    public boolean isValid(Long value, ConstraintValidatorContext ctx) {
        return value != null && value > 0;
    }
}
