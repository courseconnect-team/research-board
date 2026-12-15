package com.courseconnect.researchboard.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;

import com.courseconnect.researchboard.IntegrationTest;

class AdminUserApiTests extends IntegrationTest {

	@Test
	void adminsCanSearchUsersAndChangeRoles() throws Exception {
		TestUser admin = admin();
		TestUser target = student();

		getAs(admin, "/api/v1/admin/users?q=" + target.uid())
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.totalElements").value(1))
			.andExpect(jsonPath("$.items[0].email").value(target.email()));

		String id = json(getAs(admin, "/api/v1/admin/users?q=" + target.uid()), "$.items[0].id");
		patchAs(admin, "/api/v1/admin/users/" + id + "/role", "{\"role\":\"FACULTY\"}")
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.role").value("FACULTY"));
		assertThat(role(target)).isEqualTo("FACULTY");
	}

	@Test
	void adminsCannotChangeTheirOwnRole() throws Exception {
		TestUser admin = admin();
		String id = json(getAs(admin, "/api/v1/me"), "$.id");
		patchAs(admin, "/api/v1/admin/users/" + id + "/role", "{\"role\":\"STUDENT\"}")
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.code").value("own-role"));
	}

	@Test
	void nonAdminsCannotManageUsers() throws Exception {
		getAs(faculty(), "/api/v1/admin/users").andExpect(status().isForbidden());
	}

	@Test
	void profileUpdatesAreValidated() throws Exception {
		TestUser me = student();
		patchAs(me, "/api/v1/me", "{\"phone\":\"abc\",\"gpa\":5}")
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.errors.phone").exists())
			.andExpect(jsonPath("$.errors.gpa").exists());
		patchAs(me, "/api/v1/me", "{\"firstName\":\"Grace\",\"departmentId\":\"bme\"}")
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.firstName").value("Grace"))
			.andExpect(jsonPath("$.departmentId").value("bme"));
	}
}
