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
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Runs without a database: only the web/security layer and a stub controller. */
@WebMvcTest(controllers = SecurityConfigTest.PingController.class)
@Import({ SecurityConfig.class, SecurityConfigTest.PingController.class })
class SecurityConfigTest {

	@RestController
	static class PingController {

		@GetMapping("/api/v1/ping")
		String ping() {
			return "pong";
		}
	}

	@Autowired
	MockMvc mvc;

	@MockitoBean
	JwtDecoder jwtDecoder;

	@MockitoBean
	FirebaseJwtAuthenticationConverter authenticationConverter;

	@Test
	void apiRequiresABearerToken() throws Exception {
		mvc.perform(get("/api/v1/ping")).andExpect(status().isUnauthorized());
	}

	@Test
	void authenticatedRequestsGetThrough() throws Exception {
		mvc.perform(get("/api/v1/ping").with(jwt())).andExpect(status().isOk());
	}

	@Test
	void corsAllowsOnlyTheWebOrigin() throws Exception {
		mvc.perform(options("/api/v1/ping")
				.header("Origin", "http://localhost:3000")
				.header("Access-Control-Request-Method", "GET"))
			.andExpect(status().isOk())
			.andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:3000"));

		mvc.perform(options("/api/v1/ping")
				.header("Origin", "https://evil.example")
				.header("Access-Control-Request-Method", "GET"))
			.andExpect(status().isForbidden());
	}

}
