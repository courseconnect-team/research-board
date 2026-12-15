package com.courseconnect.researchboard.security;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

/** Turns a verified Firebase JWT into an authentication carrying the DB role. */
@Component
public class FirebaseJwtAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {

	private final UserProvisioningService provisioning;

	public FirebaseJwtAuthenticationConverter(UserProvisioningService provisioning) {
		this.provisioning = provisioning;
	}

	@Override
	public AbstractAuthenticationToken convert(Jwt jwt) {
		return new AppUserAuthentication(provisioning.provision(jwt), jwt);
	}
}
