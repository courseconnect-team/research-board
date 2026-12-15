package com.courseconnect.researchboard;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;

/**
 * Stands in for Firebase's signature check. Requests still go through the
 * real filter chain and the user-provisioning converter; only the token
 * format is fake: base64url("uid|email|emailVerified|name").
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestAuthConfiguration {

	public static String token(String uid, String email, boolean emailVerified, String name) {
		String raw = String.join("|", uid, email, Boolean.toString(emailVerified), name);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(raw.getBytes(StandardCharsets.UTF_8));
	}

	@Bean
	@Primary
	JwtDecoder testJwtDecoder() {
		return token -> {
			String[] parts;
			try {
				parts = new String(Base64.getUrlDecoder().decode(token), StandardCharsets.UTF_8).split("\\|", -1);
			}
			catch (IllegalArgumentException ex) {
				throw new BadJwtException("not a test token");
			}
			if (parts.length != 4) {
				throw new BadJwtException("not a test token");
			}
			return Jwt.withTokenValue(token)
				.header("alg", "none")
				.subject(parts[0])
				.claim("email", parts[1])
				.claim("email_verified", Boolean.parseBoolean(parts[2]))
				.claim("name", parts[3])
				.issuedAt(Instant.now())
				.expiresAt(Instant.now().plusSeconds(3600))
				.build();
		};
	}
}
