package com.courseconnect.researchboard.security;

import java.util.UUID;

import com.courseconnect.researchboard.user.Role;

/**
 * The signed-in user, resolved from the Firebase token on every request.
 * Controllers receive it with {@code @AuthenticationPrincipal CurrentUser me}.
 */
public record CurrentUser(UUID id, String email, Role role) {

	public boolean isAdmin() {
		return role == Role.ADMIN;
	}
}
