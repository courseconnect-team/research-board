package com.courseconnect.researchboard.common;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.regex.Pattern;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;

/**
 * Same rule as the CourseConnect application form: digits, spaces and
 * ( ) - . + only, with 10-15 digits in total. Null is left to @NotBlank.
 */
@Documented
@Constraint(validatedBy = PhoneNumber.Validator.class)
@Target({ ElementType.FIELD, ElementType.RECORD_COMPONENT, ElementType.PARAMETER })
@Retention(RetentionPolicy.RUNTIME)
public @interface PhoneNumber {

	String message() default "Enter a valid phone number, e.g. 352-555-1234.";

	Class<?>[] groups() default {};

	Class<? extends Payload>[] payload() default {};

	class Validator implements ConstraintValidator<PhoneNumber, String> {

		private static final Pattern ALLOWED = Pattern.compile("^[\\d()+\\-.\\s]{7,20}$");

		@Override
		public boolean isValid(String value, ConstraintValidatorContext context) {
			if (value == null || value.isBlank()) {
				return true;
			}
			String trimmed = value.trim();
			int digits = trimmed.replaceAll("\\D", "").length();
			return ALLOWED.matcher(trimmed).matches() && digits >= 10 && digits <= 15;
		}
	}
}
