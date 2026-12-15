package com.courseconnect.researchboard.security;

import java.util.List;

import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

/** Authentication whose principal is our CurrentUser and whose authority is the DB role. */
public class AppUserAuthentication extends AbstractAuthenticationToken {

	private final CurrentUser user;
	private final Jwt token;

	public AppUserAuthentication(CurrentUser user, Jwt token) {
		super(List.of(new SimpleGrantedAuthority(user.role().authority())));
		this.user = user;
		this.token = token;
		setAuthenticated(true);
	}

	@Override
	public CurrentUser getPrincipal() {
		return user;
	}

	@Override
	public Jwt getCredentials() {
		return token;
	}

	@Override
	public String getName() {
		return user.id().toString();
	}
}
