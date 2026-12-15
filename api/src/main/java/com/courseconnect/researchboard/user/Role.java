package com.courseconnect.researchboard.user;

public enum Role {
	STUDENT, FACULTY, ADMIN;

	/** Spring Security authority name, for hasRole(...) checks. */
	public String authority() {
		return "ROLE_" + name();
	}
}
