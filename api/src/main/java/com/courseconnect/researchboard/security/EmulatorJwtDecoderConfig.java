package com.courseconnect.researchboard.security;

import java.text.ParseException;
import java.time.Instant;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidationException;
import org.springframework.security.oauth2.jwt.JwtValidators;

import com.nimbusds.jwt.JWT;
import com.nimbusds.jwt.JWTParser;
import com.nimbusds.jwt.PlainJWT;

/**
 * Local development and e2e tests only: accepts the unsigned tokens issued by
 * the Firebase Auth emulator. Issuer, audience and expiry are still checked.
 *
 * <p>Refuses to start unless the project id starts with "demo-": Firebase
 * reserves that prefix for emulator-only projects, so this can never be
 * switched on against a real project's users.
 */
@Configuration
@Profile("emulator")
public class EmulatorJwtDecoderConfig {

	private static final Logger log = LoggerFactory.getLogger(EmulatorJwtDecoderConfig.class);

	@Bean
	JwtDecoder emulatorJwtDecoder(@Value("${FIREBASE_PROJECT_ID:research-board-dev}") String projectId) {
		if (!projectId.startsWith("demo-")) {
			throw new IllegalStateException("The 'emulator' profile only works with a demo- project id, not "
					+ projectId + ". It accepts unsigned tokens, so it must never face real users.");
		}
		log.warn("Accepting UNSIGNED Firebase Auth emulator tokens for project {}", projectId);

		OAuth2TokenValidator<Jwt> validator = new DelegatingOAuth2TokenValidator<>(
				JwtValidators.createDefaultWithIssuer("https://securetoken.google.com/" + projectId),
				jwt -> jwt.getAudience() != null && jwt.getAudience().contains(projectId)
						? OAuth2TokenValidatorResult.success()
						: OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "Wrong audience", null)));

		return token -> {
			JWT parsed;
			Map<String, Object> claims = new LinkedHashMap<>();
			try {
				parsed = JWTParser.parse(token);
				// The emulator signs nothing; anything else isn't one of its tokens.
				if (!(parsed instanceof PlainJWT)) {
					throw new BadJwtException("Expected an unsigned emulator token");
				}
				parsed.getJWTClaimsSet().getClaims().forEach((k, v) -> claims.put(k, v instanceof Date d ? d.toInstant() : v));
			}
			catch (ParseException ex) {
				throw new BadJwtException("Malformed token", ex);
			}
			Jwt jwt = Jwt.withTokenValue(token)
				.headers(h -> h.putAll(parsed.getHeader().toJSONObject()))
				.claims(c -> c.putAll(claims))
				.build();
			OAuth2TokenValidatorResult result = validator.validate(jwt);
			if (result.hasErrors()) {
				throw new JwtValidationException("Invalid emulator token", result.getErrors());
			}
			if (jwt.getExpiresAt() == null || jwt.getExpiresAt().isBefore(Instant.now())) {
				throw new BadJwtException("Token expired");
			}
			return jwt;
		};
	}
}
