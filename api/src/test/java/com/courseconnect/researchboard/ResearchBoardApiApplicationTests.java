package com.courseconnect.researchboard;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;

class ResearchBoardApiApplicationTests extends IntegrationTest {

	@Test
	void flywayCreatesSchemaAndSeedsDepartments() throws Exception {
		Integer departments = jdbc.queryForObject("select count(*) from department", Integer.class);
		assertThat(departments).isEqualTo(10);
		mvc.perform(get("/api/v1/departments"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.length()").value(10));
	}

	@Test
	void oneApplicationPerUserPerListingIsEnforcedByTheDatabase() {
		Integer constraints = jdbc.queryForObject(
				"select count(*) from pg_constraint where conname = 'uq_application_listing_applicant'",
				Integer.class);
		assertThat(constraints).isEqualTo(1);
	}

	@Test
	void optionsArePublic() throws Exception {
		mvc.perform(get("/api/v1/meta/options"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.studentLevels.length()").value(5))
			.andExpect(jsonPath("$.terms.length()").value(6));
	}

	@Test
	void requestsWithoutAValidTokenAreRejected() throws Exception {
		mvc.perform(get("/api/v1/listings")).andExpect(status().isUnauthorized());
		mvc.perform(get("/api/v1/listings").header("Authorization", "Bearer not-a-real-token"))
			.andExpect(status().isUnauthorized());
	}

	@Test
	void firstSignInCreatesAStudent() throws Exception {
		TestUser user = student();
		getAs(user, "/api/v1/me")
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.email").value(user.email()))
			.andExpect(jsonPath("$.role").value("STUDENT"))
			.andExpect(jsonPath("$.firstName").value("Test"));
	}

	@Test
	void bootstrapAdminNeedsAVerifiedEmail() throws Exception {
		String uid = "uid-bootstrap";
		TestUser unverified = new TestUser(uid, BOOTSTRAP_ADMIN,
				TestAuthConfiguration.token(uid, BOOTSTRAP_ADMIN, 	false, "Boot Admin"));
		getAs(unverified, "/api/v1/me").andExpect(jsonPath("$.role").value("STUDENT"));

		TestUser verified = new TestUser(uid, BOOTSTRAP_ADMIN,
				TestAuthConfiguration.token(uid, BOOTSTRAP_ADMIN, true, "Boot Admin"));
		getAs(verified, "/api/v1/me").andExpect(jsonPath("$.role").value("ADMIN"));
	}
}
