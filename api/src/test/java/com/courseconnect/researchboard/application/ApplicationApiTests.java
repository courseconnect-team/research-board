package com.courseconnect.researchboard.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.Test;

import com.courseconnect.researchboard.IntegrationTest;

import jakarta.mail.internet.MimeMessage;

class ApplicationApiTests extends IntegrationTest {

	@Test
	void aStudentCanApplyToAListingOnlyOnce() throws Exception {
		String listing = createListing(faculty());
		TestUser me = student();

		postAs(me, "/api/v1/listings/" + listing + "/applications", applyJson())
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.status").value("PENDING"));

		postAs(me, "/api/v1/listings/" + listing + "/applications", applyJson())
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.code").value("already-applied"))
			.andExpect(jsonPath("$.type").value("/errors/already-applied"));

		getAs(me, "/api/v1/listings/" + listing)
			.andExpect(jsonPath("$.myApplication.status").value("PENDING"))
			.andExpect(jsonPath("$.applicationCount").value(1));
		assertThat(rowsFor(listing)).isEqualTo(1);
	}

	@Test
	void concurrentDuplicateSubmitsLeaveExactlyOneApplication() throws Exception {
		String listing = createListing(faculty());
		TestUser me = student();
		int attempts = 4;
		CountDownLatch start = new CountDownLatch(1);
		ExecutorService pool = Executors.newFixedThreadPool(attempts);
		try {
			List<Future<Integer>> results = new ArrayList<>();
			for (int i = 0; i < attempts; i++) {
				results.add(pool.submit(() -> {
					start.await();
					return postAs(me, "/api/v1/listings/" + listing + "/applications", applyJson()).andReturn()
						.getResponse()
						.getStatus();
				}));
			}
			start.countDown();
			List<Integer> statuses = new ArrayList<>();
			for (Future<Integer> r : results) {
				statuses.add(r.get());
			}
			assertThat(statuses).containsOnlyOnce(201);
			assertThat(statuses.stream().filter(s -> s == 409)).hasSize(attempts - 1);
		}
		finally {
			pool.shutdownNow();
		}
		assertThat(rowsFor(listing)).isEqualTo(1);
	}

	@Test
	void differentStudentsCanEachApply() throws Exception {
		String listing = createListing(faculty());
		postAs(student(), "/api/v1/listings/" + listing + "/applications", applyJson()).andExpect(status().isCreated());
		postAs(student(), "/api/v1/listings/" + listing + "/applications", applyJson()).andExpect(status().isCreated());
		assertThat(rowsFor(listing)).isEqualTo(2);
	}

	@Test
	void facultyCannotApply() throws Exception {
		TestUser owner = faculty();
		String listing = createListing(owner);
		postAs(owner, "/api/v1/listings/" + listing + "/applications", applyJson()).andExpect(status().isForbidden());
	}

	@Test
	void applicationsCloseAfterTheDeadline() throws Exception {
		String listing = createListing(faculty(), listingJson("Closed", List.of("Senior"), List.of("Fall 2027"),
				LocalDate.now().minusDays(1), List.of()));
		postAs(student(), "/api/v1/listings/" + listing + "/applications", applyJson())
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.code").value("deadline-passed"));
	}

	@Test
	void invalidApplicationsGetFieldErrors() throws Exception {
		String listing = createListing(faculty());
		String bad = applyJson().replace("352-555-1234", "12345").replace("3.8", "4.5").replace("12\n", "60\n");
		postAs(student(), "/api/v1/listings/" + listing + "/applications", bad)
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.errors.phone").value("Enter a valid phone number, e.g. 352-555-1234."))
			.andExpect(jsonPath("$.errors.gpa").value("GPA must be a number between 0.0 and 4.0."))
			.andExpect(jsonPath("$.errors.weeklyHours").value("Enter a whole number of hours between 1 and 40."));
	}

	@Test
	void applyingUpdatesTheProfileAndSnapshotsIt() throws Exception {
		TestUser owner = faculty();
		String listing = createListing(owner);
		TestUser me = student();
		postAs(me, "/api/v1/listings/" + listing + "/applications", applyJson()).andExpect(status().isCreated());

		getAs(me, "/api/v1/me")
			.andExpect(jsonPath("$.firstName").value("Ada"))
			.andExpect(jsonPath("$.phone").value("352-555-1234"))
			.andExpect(jsonPath("$.departmentId").value("cise"));

		getAs(owner, "/api/v1/listings/" + listing + "/applications")
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[0].applicant.email").value(me.email()))
			.andExpect(jsonPath("$[0].answers.qualifications").value("Built a compiler."))
			.andExpect(jsonPath("$[0].answers.weeklyHours").value(12))
			.andExpect(jsonPath("$[0].answers.department").value("CISE"))
			.andExpect(jsonPath("$[0].resumeUrl").value("https://example.com/resume.pdf"));
	}

	@Test
	void onlyTheListingsFacultyCanSeeOrDecideApplications() throws Exception {
		String listing = createListing(faculty());
		TestUser applicant = student();
		String appId = json(postAs(applicant, "/api/v1/listings/" + listing + "/applications", applyJson()), "$.id");

		getAs(faculty(), "/api/v1/listings/" + listing + "/applications").andExpect(status().isForbidden());
		getAs(applicant, "/api/v1/listings/" + listing + "/applications").andExpect(status().isForbidden());
		patchAs(faculty(), "/api/v1/applications/" + appId + "/status", "{\"status\":\"APPROVED\"}")
			.andExpect(status().isForbidden());
		patchAs(applicant, "/api/v1/applications/" + appId + "/status", "{\"status\":\"APPROVED\"}")
			.andExpect(status().isForbidden());
	}

	@Test
	void approvingEmailsTheApplicantAfterCommit() throws Exception {
		TestUser owner = faculty();
		String listing = createListing(owner, listingJson("Quantum Lab", List.of("Senior"), List.of("Fall 2027"),
				LocalDate.now().plusDays(10), List.of()));
		TestUser applicant = student();
		String appId = json(postAs(applicant, "/api/v1/listings/" + listing + "/applications", applyJson()), "$.id");

		patchAs(owner, "/api/v1/applications/" + appId + "/status", "{\"status\":\"APPROVED\"}")
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.status").value("APPROVED"))
			.andExpect(jsonPath("$.decidedAt").exists());

		MimeMessage email = awaitEmailTo(applicant.email());
		assertThat(email.getSubject()).isEqualTo("Application Status Change for Quantum Lab");
		assertThat(((String) email.getContent())).contains("Congratulations").contains("Dear Ada Lovelace");

		getAs(applicant, "/api/v1/me/applications")
			.andExpect(jsonPath("$[0].listingTitle").value("Quantum Lab"))
			.andExpect(jsonPath("$[0].status").value("APPROVED"));
	}

	@Test
	void denyingEmailsTheApplicant() throws Exception {
		TestUser owner = faculty();
		String listing = createListing(owner);
		TestUser applicant = student();
		String appId = json(postAs(applicant, "/api/v1/listings/" + listing + "/applications", applyJson()), "$.id");

		patchAs(owner, "/api/v1/applications/" + appId + "/status", "{\"status\":\"DENIED\"}")
			.andExpect(status().isOk());
		assertThat(((String) awaitEmailTo(applicant.email()).getContent())).contains("another candidate");
	}

	@Test
	void deletedListingsStayInTheApplicantsHistory() throws Exception {
		TestUser owner = faculty();
		String listing = createListing(owner);
		TestUser applicant = student();
		postAs(applicant, "/api/v1/listings/" + listing + "/applications", applyJson()).andExpect(status().isCreated());
		deleteAs(owner, "/api/v1/listings/" + listing).andExpect(status().isNoContent());

		getAs(applicant, "/api/v1/me/applications")
			.andExpect(jsonPath("$[0].listingId").value(listing))
			.andExpect(jsonPath("$[0].listingOpen").value(false));
	}

	private int rowsFor(String listingId) {
		return jdbc.queryForObject("select count(*) from application where listing_id = ?::uuid", Integer.class,
				listingId);
	}
}
