package com.courseconnect.researchboard.security;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Runs without Docker or a database: only the web/security layer is loaded. */
@WebMvcTest
@Import(SecurityConfig.class)
class SecurityConfigTest {

	@Autowired
	MockMvc mvc;

	@MockitoBean
	JwtDecoder jwtDecoder;

	@Test
	void apiRequiresABearerToken() throws Exception {
		mvc.perform(get("/api/v1/listings")).andExpect(status().isUnauthorized());
	}

	@Test
	void authenticatedRequestsGetPastSecurity() throws Exception {
		// No controller exists yet, so getting past the filter chain means 404, not 401.
		mvc.perform(get("/api/v1/listings").with(jwt())).andExpect(status().isNotFound());
	}

	@Test
	void corsAllowsOnlyTheWebOrigin() throws Exception {
		mvc.perform(options("/api/v1/listings")
				.header("Origin", "http://localhost:3000")
				.header("Access-Control-Request-Method", "GET"))
			.andExpect(status().isOk())
			.andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:3000"));

		mvc.perform(options("/api/v1/listings")
				.header("Origin", "https://evil.example")
				.header("Access-Control-Request-Method", "GET"))
			.andExpect(status().isForbidden());
	}

}
