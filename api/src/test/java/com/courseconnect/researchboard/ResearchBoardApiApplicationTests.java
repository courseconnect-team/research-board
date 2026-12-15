package com.courseconnect.researchboard;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Boots the full app against a real Postgres; needs Docker (skipped without it). */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
class ResearchBoardApiApplicationTests {

	@Autowired
	JdbcTemplate jdbc;

	@Test
	void flywayCreatesSchemaAndSeedsDepartments() {
		Integer departments = jdbc.queryForObject("select count(*) from department", Integer.class);
		assertThat(departments).isEqualTo(10);
	}

	@Test
	void oneApplicationPerUserPerListingIsEnforcedByTheDatabase() {
		Integer constraints = jdbc.queryForObject(
				"select count(*) from pg_constraint where conname = 'uq_application_listing_applicant'",
				Integer.class);
		assertThat(constraints).isEqualTo(1);
	}

}
