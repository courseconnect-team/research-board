package com.courseconnect.researchboard.common;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;

public final class Constraints {

	private Constraints() {
	}

	/** True when the database rejected the write because of the named constraint or unique index. */
	public static boolean isViolation(DataIntegrityViolationException ex, String constraintName) {
		for (Throwable t = ex; t != null; t = t.getCause()) {
			if (t instanceof ConstraintViolationException cve
					&& constraintName.equalsIgnoreCase(cve.getConstraintName())) {
				return true;
			}
			if (t.getMessage() != null && t.getMessage().contains(constraintName)) {
				return true;
			}
		}
		return false;
	}
}
