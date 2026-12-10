package com.carinsurance.policy.dto;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.Map;

/**
 * A {@link PolicyRequest} names its insured one way only: with {@code insuredId} the insured fields
 * ({@code PolicyRequest.insuredFields()}) must be left out; without it they are all required. Each offending field is
 * reported as an error of its own.
 */
@Documented
@Constraint(validatedBy = ValidInsuredChoice.Validator.class)
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidInsuredChoice {

    String message() default "give either insuredId or the insured's data";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validator implements ConstraintValidator<ValidInsuredChoice, PolicyRequest> {

        static final String LEFT_OUT = "must be left out when insuredId is given";
        static final String REQUIRED = "must not be blank when insuredId is not given";

        @Override
        public boolean isValid(PolicyRequest request, ConstraintValidatorContext context) {
            if (request == null) {
                return true;
            }
            boolean existingInsured = request.insuredId() != null;
            boolean valid = true;
            context.disableDefaultConstraintViolation();
            for (Map.Entry<String, Object> field : request.insuredFields().entrySet()) {
                Object value = field.getValue();
                boolean present = value != null && !(value instanceof String text && text.isBlank());
                if (present == existingInsured) {
                    valid = false;
                    context.buildConstraintViolationWithTemplate(existingInsured ? LEFT_OUT : REQUIRED)
                            .addPropertyNode(field.getKey())
                            .addConstraintViolation();
                }
            }
            return valid;
        }
    }
}
