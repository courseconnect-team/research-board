package com.courseconnect.researchboard.faculty;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;

import com.courseconnect.researchboard.IntegrationTest;

class FacultyRequestApiTests extends IntegrationTest {

	private static final String REQUEST = """
			{ "departmentId": "ece", "title": "Associate Professor", "note": "Running the VLSI lab." }
			""";

	@Test
	void aPendingFacultyRequestCannotPostListings() throws Exception {
		TestUser requester = student();
		postAs(requester, "/api/v1/me/faculty-request", REQUEST)
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.status").value("PENDING"))
			.andExpect(jsonPath("$.departmentCode").value("ECE"));

		getAs(requester, "/api/v1/me/faculty-request").andExpect(jsonPath("$.status").value("PENDING"));
		postAs(requester, "/api/v1/me/faculty-request", REQUEST)
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.code").value("request-pending"));
		postAs(requester, "/api/v1/listings", listingJson("Too early")).andExpect(status().isForbidden());
	}

	@Test
	void noRequestMeansNoContent() throws Exception {
		getAs(student(), "/api/v1/me/faculty-request").andExpect(status().isNoContent());
	}

	@Test
	void adminsAreEmailedAboutNewRequests() throws Exception {
		TestUser admin = admin();
		postAs(student(), "/api/v1/me/faculty-request", REQUEST).andExpect(status().isCreated());
		assertThat(awaitEmailTo(admin.email()).getSubject()).startsWith("Faculty account request from");
	}

	@Test
	void approvalMakesTheUserFacultyAndEmailsThem() throws Exception {
		TestUser admin = admin();
		TestUser requester = student();
		String id = json(postAs(requester, "/api/v1/me/faculty-request", REQUEST), "$.id");

		getAs(admin, "/api/v1/admin/faculty-requests?status=PENDING&size=100")
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.items[?(@.id == '" + id + "')].email").value(requester.email()));
		assertThat((Integer) json(getAs(admin, "/api/v1/admin/faculty-requests/pending-count"), "$.pending"))
			.isPositive();

		postAs(admin, "/api/v1/admin/faculty-requests/" + id + "/approve", "")
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.status").value("APPROVED"))
			.andExpect(jsonPath("$.reviewedAt").exists());

		assertThat(role(requester)).isEqualTo("FACULTY");
		getAs(requester, "/api/v1/me").andExpect(jsonPath("$.departmentId").value("ece"));
		createListing(requester); // can post now
		assertThat(awaitEmailTo(requester.email()).getSubject()).isEqualTo("Your faculty account is approved");

		postAs(admin, "/api/v1/admin/faculty-requests/" + id + "/deny", "{}")
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.code").value("already-decided"));
	}

	@Test
	void denialKeepsTheUserAStudentEmailsTheReasonAndAllowsReRequesting() throws Exception {
		TestUser admin = admin();
		TestUser requester = student();
		String id = json(postAs(requester, "/api/v1/me/faculty-request", REQUEST), "$.id");

		postAs(admin, "/api/v1/admin/faculty-requests/" + id + "/deny", "{\"reason\":\"Not on the faculty roster.\"}")
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.status").value("DENIED"))
			.andExpect(jsonPath("$.denialReason").value("Not on the faculty roster."));

		assertThat(role(requester)).isEqualTo("STUDENT");
		assertThat((String) awaitEmailTo(requester.email()).getContent()).contains("Not on the faculty roster.");
		getAs(requester, "/api/v1/me/faculty-request")
			.andExpect(jsonPath("$.status").value("DENIED"))
			.andExpect(jsonPath("$.denialReason").value("Not on the faculty roster."));

		postAs(requester, "/api/v1/me/faculty-request", REQUEST).andExpect(status().isCreated());
	}

	@Test
	void facultyCannotRequestAgain() throws Exception {
		postAs(faculty(), "/api/v1/me/faculty-request", REQUEST)
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.code").value("already-faculty"));
	}

	@Test
	void onlyAdminsCanReviewRequests() throws Exception {
		TestUser requester = student();
		String id = json(postAs(requester, "/api/v1/me/faculty-request", REQUEST), "$.id");
		getAs(faculty(), "/api/v1/admin/faculty-requests").andExpect(status().isForbidden());
		postAs(requester, "/api/v1/admin/faculty-requests/" + id + "/approve", "").andExpect(status().isForbidden());
		assertThat(role(requester)).isEqualTo("STUDENT");
	}

	@Test
	void requestsAreValidated() throws Exception {
		postAs(student(), "/api/v1/me/faculty-request", "{\"departmentId\":\"\",\"title\":\"\"}")
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.errors.departmentId").value("Select a department."))
			.andExpect(jsonPath("$.errors.title").value("Title is required."));
	}
}
