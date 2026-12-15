package com.courseconnect.researchboard.application;

import java.time.Clock;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.courseconnect.researchboard.application.ApplicationDtos.ApplicationResponse;
import com.courseconnect.researchboard.application.ApplicationDtos.ApplyRequest;
import com.courseconnect.researchboard.application.ApplicationDtos.MyApplicationResponse;
import com.courseconnect.researchboard.common.ApiException;
import com.courseconnect.researchboard.common.Constraints;
import com.courseconnect.researchboard.listing.Listing;
import com.courseconnect.researchboard.listing.ListingRepository;
import com.courseconnect.researchboard.notification.Events;
import com.courseconnect.researchboard.security.CurrentUser;
import com.courseconnect.researchboard.user.AppUser;
import com.courseconnect.researchboard.user.AppUserRepository;
import com.courseconnect.researchboard.user.Role;
import com.courseconnect.researchboard.user.UserDtos.UpdateProfileRequest;
import com.courseconnect.researchboard.user.UserService;

@Service
public class ApplicationService {

	private final ApplicationRepository applications;
	private final ListingRepository listings;
	private final AppUserRepository users;
	private final UserService userService;
	private final ApplicationEventPublisher events;
	private final Clock clock;

	ApplicationService(ApplicationRepository applications, ListingRepository listings, AppUserRepository users,
			UserService userService, ApplicationEventPublisher events, Clock clock) {
		this.applications = applications;
		this.listings = listings;
		this.users = users;
		this.userService = userService;
		this.events = events;
		this.clock = clock;
	}

	/**
	 * One application per user per listing. The exists check gives a clean 409
	 * in the normal case; the unique constraint catches two submits that race
	 * past it, and maps to the same 409.
	 */
	@Transactional
	public MyApplicationResponse submit(CurrentUser me, UUID listingId, ApplyRequest req) {
		if (me.role() != Role.STUDENT) {
			throw ApiException.forbidden("Only student accounts can apply to research positions.");
		}
		Listing listing = listings.requireActive(listingId);
		LocalDate deadline = listing.getApplicationDeadline();
		if (deadline != null && LocalDate.now(clock).isAfter(deadline)) {
			throw ApiException.conflict("deadline-passed", "The application deadline for this position has passed.");
		}
		if (applications.existsByListingIdAndApplicantId(listingId, me.id())) {
			throw alreadyApplied();
		}

		AppUser applicant = userService.applyProfile(me.id(), new UpdateProfileRequest(req.firstName(),
				req.lastName(), req.phone(), req.departmentId(), req.degree(), req.gpa(), req.graduationDate()));

		Map<String, Object> answers = new LinkedHashMap<>();
		answers.put("firstName", applicant.getFirstName());
		answers.put("lastName", applicant.getLastName());
		answers.put("phone", applicant.getPhone());
		answers.put("department", applicant.getDepartment().getCode());
		answers.put("degree", applicant.getDegree());
		answers.put("gpa", applicant.getGpa());
		answers.put("graduationDate", applicant.getGraduationDate().toString());
		answers.put("qualifications", req.qualifications().trim());
		answers.put("weeklyHours", req.weeklyHours());

		Application application = new Application(listing, applicant, answers, req.resumeUrl().trim());
		try {
			applications.saveAndFlush(application);
		}
		catch (DataIntegrityViolationException ex) {
			if (Constraints.isViolation(ex, Application.UNIQUE_CONSTRAINT)) throw alreadyApplied();
			throw ex;
		}
		return MyApplicationResponse.of(application);
	}

	@Transactional(readOnly = true)
	public List<ApplicationResponse> listForListing(CurrentUser me, UUID listingId) {
		Listing listing = listings.requireActive(listingId);
		requireManager(me, listing);
		return applications.findByListingIdOrderBySubmittedAtAsc(listingId).stream()
			.map(ApplicationResponse::of)
			.toList();
	}

	/** Approving or denying emails the applicant once the change commits. */
	@Transactional
	public ApplicationResponse updateStatus(CurrentUser me, UUID applicationId, ApplicationStatus status) {
		Application application = applications.findById(applicationId)
			.orElseThrow(() -> ApiException.notFound("Application"));
		Listing listing = application.getListing();
		if (listing.isDeleted()) {
			throw ApiException.notFound("Application");
		}
		requireManager(me, listing);

		if (application.getStatus() != status) {
			application.setStatus(status, users.require(me.id()));
			if (status != ApplicationStatus.PENDING) {
				AppUser applicant = application.getApplicant();
				events.publishEvent(new Events.ApplicationDecided(applicant.getEmail(), applicant.displayName(),
						listing.getTitle(), status == ApplicationStatus.APPROVED));
			}
		}
		return ApplicationResponse.of(application);
	}

	@Transactional(readOnly = true)
	public List<MyApplicationResponse> mine(CurrentUser me) {
		return applications.findByApplicantIdOrderBySubmittedAtDesc(me.id()).stream()
			.map(MyApplicationResponse::of)
			.toList();
	}

	private static void requireManager(CurrentUser me, Listing listing) {
		if (!listing.canBeManagedBy(me.id(), me.isAdmin())) {
			throw ApiException.forbidden("Only this listing's faculty can review its applications.");
		}
	}

	private static ApiException alreadyApplied() {
		return ApiException.conflict("already-applied", "You've already applied to this position.");
	}
}
