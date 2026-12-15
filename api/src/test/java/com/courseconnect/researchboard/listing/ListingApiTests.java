package com.courseconnect.researchboard.listing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.courseconnect.researchboard.IntegrationTest;

class ListingApiTests extends IntegrationTest {

	@Test
	void studentsCannotPostListings() throws Exception {
		postAs(student(), "/api/v1/listings", listingJson("Nope"))
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.code").value("forbidden"));
	}

	@Test
	void facultyPostsAListingThatStudentsCanSee() throws Exception {
		TestUser owner = faculty();
		String title = "Robotics " + UUID.randomUUID();
		String id = createListing(owner, listingJson(title));

		getAs(student(), "/api/v1/listings/" + id)
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.title").value(title))
			.andExpect(jsonPath("$.department.code").value("CISE"))
			.andExpect(jsonPath("$.studentLevels[0]").value("Junior"))
			.andExpect(jsonPath("$.applicationCount").value(0))
			.andExpect(jsonPath("$.myApplication").doesNotExist())
			.andExpect(jsonPath("$.canManage").value(false));

		getAs(owner, "/api/v1/listings/" + id).andExpect(jsonPath("$.canManage").value(true));
	}

	@Test
	void searchFiltersByLevelTermAndTextWithoutDuplicates() throws Exception {
		TestUser owner = faculty();
		String marker = UUID.randomUUID().toString().substring(0, 8);
		String both = createListing(owner, listingJson("Graph theory " + marker, List.of("Junior", "Senior"),
				List.of("Fall 2027", "Spring 2028"), LocalDate.now().plusDays(10), List.of()));
		createListing(owner, listingJson("Graph theory " + marker + " grad", List.of("Graduate"),
				List.of("Fall 2027"), LocalDate.now().plusDays(10), List.of()));

		TestUser me = student();
		var bySenior = getAs(me, "/api/v1/listings?q=" + marker + "&level=Senior").andExpect(status().isOk());
		assertThat(json(bySenior, "$.items[*].id").toString()).contains(both);
		assertThat((Integer) json(bySenior, "$.totalElements")).isEqualTo(1);

		var byTerm = getAs(me, "/api/v1/listings?q=" + marker + "&term=Fall 2027");
		assertThat((Integer) json(byTerm, "$.totalElements")).isEqualTo(2);

		var byTermAndLevel = getAs(me, "/api/v1/listings?q=" + marker + "&term=Spring 2028&level=Junior");
		assertThat((Integer) json(byTermAndLevel, "$.totalElements")).isEqualTo(1);
	}

	@Test
	void mineReturnsOwnedAndCoManagedListingsOnly() throws Exception {
		TestUser owner = faculty();
		TestUser coFaculty = faculty();
		String owned = createListing(owner);
		String shared = createListing(faculty(), listingJson("Shared", List.of("Senior"), List.of("Fall 2027"),
				LocalDate.now().plusDays(10), List.of(owner.email(), coFaculty.email())));
		createListing(faculty()); // someone else's

		var mine = getAs(owner, "/api/v1/listings?mine=true&size=100").andExpect(status().isOk());
		assertThat((Integer) json(mine, "$.totalElements")).isEqualTo(2);
		assertThat(json(mine, "$.items[*].id").toString()).contains(owned).contains(shared);

		var theirs = getAs(coFaculty, "/api/v1/listings?mine=true&size=100");
		assertThat((Integer) json(theirs, "$.totalElements")).isEqualTo(1);
		assertThat(json(theirs, "$.items[*].id").toString()).contains(shared);
	}

	@Test
	void onlyTheListingsFacultyCanEditIt() throws Exception {
		TestUser owner = faculty();
		TestUser coFaculty = faculty();
		TestUser stranger = faculty();
		String id = createListing(owner, listingJson("Shared lab", List.of("Senior"), List.of("Fall 2027"),
				LocalDate.now().plusDays(10), List.of(coFaculty.email())));

		putAs(stranger, "/api/v1/listings/" + id, listingJson("Hijacked")).andExpect(status().isForbidden());
		putAs(coFaculty, "/api/v1/listings/" + id, listingJson("Renamed by co-faculty"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.title").value("Renamed by co-faculty"))
			.andExpect(jsonPath("$.facultyMembers").isEmpty()); // the PUT body dropped them
	}

	@Test
	void facultyMembersMustBeApprovedFaculty() throws Exception {
		TestUser owner = faculty();
		TestUser aStudent = student();
		postAs(owner, "/api/v1/listings", listingJson("Lab", List.of("Senior"), List.of("Fall 2027"),
				LocalDate.now().plusDays(10), List.of(aStudent.email())))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("unknown-faculty"));
	}

	@Test
	void onlyTheOwnerOrAnAdminCanDelete() throws Exception {
		TestUser owner = faculty();
		TestUser coFaculty = faculty();
		String id = createListing(owner, listingJson("Temp", List.of("Senior"), List.of("Fall 2027"),
				LocalDate.now().plusDays(10), List.of(coFaculty.email())));

		deleteAs(coFaculty, "/api/v1/listings/" + id).andExpect(status().isForbidden());
		deleteAs(owner, "/api/v1/listings/" + id).andExpect(status().isNoContent());
		getAs(owner, "/api/v1/listings/" + id).andExpect(status().isNotFound());

		String other = createListing(owner);
		deleteAs(admin(), "/api/v1/listings/" + other).andExpect(status().isNoContent());
	}

	@Test
	void invalidListingsGetFieldErrors() throws Exception {
		postAs(faculty(), "/api/v1/listings", """
				{ "title": " ", "terms": [], "studentLevels": ["Senior"] }
				""")
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("validation"))
			.andExpect(jsonPath("$.errors.title").value("Title is required."))
			.andExpect(jsonPath("$.errors.terms").value("Pick at least one term."));
	}
}
