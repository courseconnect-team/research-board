package com.courseconnect.researchboard.faculty;

import java.util.Optional;
import java.util.UUID;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.courseconnect.researchboard.common.ApiException;
import com.courseconnect.researchboard.common.Constraints;
import com.courseconnect.researchboard.common.PageResponse;
import com.courseconnect.researchboard.department.Department;
import com.courseconnect.researchboard.department.DepartmentRepository;
import com.courseconnect.researchboard.faculty.FacultyRequestDtos.CreateFacultyRequest;
import com.courseconnect.researchboard.faculty.FacultyRequestDtos.FacultyRequestResponse;
import com.courseconnect.researchboard.notification.Events;
import com.courseconnect.researchboard.security.CurrentUser;
import com.courseconnect.researchboard.user.AppUser;
import com.courseconnect.researchboard.user.AppUserRepository;
import com.courseconnect.researchboard.user.Role;

/**
 * Faculty accounts need an admin's approval. Until then the requester is a
 * STUDENT: they can browse but can't post listings.
 */
@Service
public class FacultyRequestService {

	private static final String PENDING_INDEX = "uq_faculty_request_pending";

	private final FacultyRequestRepository requests;
	private final AppUserRepository users;
	private final DepartmentRepository departments;
	private final ApplicationEventPublisher events;

	FacultyRequestService(FacultyRequestRepository requests, AppUserRepository users,
			DepartmentRepository departments, ApplicationEventPublisher events) {
		this.requests = requests;
		this.users = users;
		this.departments = departments;
		this.events = events;
	}

	@Transactional
	public FacultyRequestResponse submit(CurrentUser me, CreateFacultyRequest req) {
		if (me.role() != Role.STUDENT) {
			throw ApiException.conflict("already-faculty", "Your account already has faculty access.");
		}
		if (requests.existsByUserIdAndStatus(me.id(), FacultyRequest.Status.PENDING)) {
			throw pendingConflict();
		}
		AppUser user = users.require(me.id());
		Department department = departments.require(req.departmentId());
		FacultyRequest request = new FacultyRequest(user, department, req.title().trim(),
				req.note() == null || req.note().isBlank() ? null : req.note().trim());
		try {
			requests.saveAndFlush(request);
		}
		catch (DataIntegrityViolationException ex) {
			// Two submits raced past the exists check; the partial unique index caught it.
			if (Constraints.isViolation(ex, PENDING_INDEX)) throw pendingConflict();
			throw ex;
		}

		events.publishEvent(new Events.FacultyRequestSubmitted(user.displayName(), user.getEmail(),
				department.getCode(), request.getTitle(),
				users.findByRole(Role.ADMIN).stream().map(AppUser::getEmail).toList()));
		return FacultyRequestResponse.of(request);
	}

	@Transactional(readOnly = true)
	public Optional<FacultyRequestResponse> latestFor(UUID userId) {
		return requests.findFirstByUserIdOrderByCreatedAtDesc(userId).map(FacultyRequestResponse::of);
	}

	@Transactional(readOnly = true)
	public PageResponse<FacultyRequestResponse> list(FacultyRequest.Status status, Pageable pageable) {
		return PageResponse.of(requests.findByStatus(status, pageable), FacultyRequestResponse::of);
	}

	@Transactional(readOnly = true)
	public long pendingCount() {
		return requests.countByStatus(FacultyRequest.Status.PENDING);
	}

	@Transactional
	public FacultyRequestResponse approve(CurrentUser admin, UUID requestId) {
		FacultyRequest request = requirePending(requestId);
		request.decide(users.require(admin.id()), FacultyRequest.Status.APPROVED, null);
		AppUser user = request.getUser();
		if (user.getRole() == Role.STUDENT) {
			user.setRole(Role.FACULTY); // never downgrade an ADMIN
		}
		user.setDepartment(request.getDepartment());
		events.publishEvent(new Events.FacultyRequestDecided(user.getEmail(), user.displayName(), true, null));
		return FacultyRequestResponse.of(request);
	}

	@Transactional
	public FacultyRequestResponse deny(CurrentUser admin, UUID requestId, String reason) {
		FacultyRequest request = requirePending(requestId);
		String trimmed = reason == null || reason.isBlank() ? null : reason.trim();
		request.decide(users.require(admin.id()), FacultyRequest.Status.DENIED, trimmed);
		AppUser user = request.getUser();
		events.publishEvent(new Events.FacultyRequestDecided(user.getEmail(), user.displayName(), false, trimmed));
		return FacultyRequestResponse.of(request);
	}

	private FacultyRequest requirePending(UUID id) {
		FacultyRequest request = requests.findById(id).orElseThrow(() -> ApiException.notFound("Faculty request"));
		if (request.getStatus() != FacultyRequest.Status.PENDING) {
			throw ApiException.conflict("already-decided", "This request has already been "
					+ request.getStatus().name().toLowerCase() + ".");
		}
		return request;
	}

	private static ApiException pendingConflict() {
		return ApiException.conflict("request-pending", "You already have a faculty request awaiting approval.");
	}
}
