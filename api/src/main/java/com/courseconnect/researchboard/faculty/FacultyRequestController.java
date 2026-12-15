package com.courseconnect.researchboard.faculty;

import java.util.UUID;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.courseconnect.researchboard.common.PageResponse;
import com.courseconnect.researchboard.faculty.FacultyRequestDtos.CreateFacultyRequest;
import com.courseconnect.researchboard.faculty.FacultyRequestDtos.DenyRequest;
import com.courseconnect.researchboard.faculty.FacultyRequestDtos.FacultyRequestResponse;
import com.courseconnect.researchboard.faculty.FacultyRequestDtos.PendingCountResponse;
import com.courseconnect.researchboard.security.CurrentUser;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

@RestController
@RequestMapping("/api/v1")
public class FacultyRequestController {

	private final FacultyRequestService service;

	FacultyRequestController(FacultyRequestService service) {
		this.service = service;
	}

	@PostMapping("/me/faculty-request")
	@ResponseStatus(HttpStatus.CREATED)
	FacultyRequestResponse submit(@AuthenticationPrincipal CurrentUser me,
			@Valid @RequestBody CreateFacultyRequest req) {
		return service.submit(me, req);
	}

	/** The caller's latest request (drives the "awaiting approval" banner); 204 if none. */
	@GetMapping("/me/faculty-request")
	ResponseEntity<FacultyRequestResponse> mine(@AuthenticationPrincipal CurrentUser me) {
		return service.latestFor(me.id())
			.map(ResponseEntity::ok)
			.orElseGet(() -> ResponseEntity.noContent().build());
	}

	@GetMapping("/admin/faculty-requests")
	@PreAuthorize("hasRole('ADMIN')")
	PageResponse<FacultyRequestResponse> list(
			@RequestParam(defaultValue = "PENDING") FacultyRequest.Status status,
			@RequestParam(defaultValue = "0") @Min(0) int page,
			@RequestParam(defaultValue = "25") @Min(1) @Max(100) int size) {
		// Oldest first for the queue; newest first for decided history.
		Sort sort = status == FacultyRequest.Status.PENDING ? Sort.by("createdAt")
				: Sort.by(Sort.Direction.DESC, "reviewedAt");
		return service.list(status, PageRequest.of(page, size, sort));
	}

	/** For the pending badge on the admin nav link. */
	@GetMapping("/admin/faculty-requests/pending-count")
	@PreAuthorize("hasRole('ADMIN')")
	PendingCountResponse pendingCount() {
		return new PendingCountResponse(service.pendingCount());
	}

	@PostMapping("/admin/faculty-requests/{id}/approve")
	@PreAuthorize("hasRole('ADMIN')")
	FacultyRequestResponse approve(@AuthenticationPrincipal CurrentUser me, @PathVariable UUID id) {
		return service.approve(me, id);
	}

	@PostMapping("/admin/faculty-requests/{id}/deny")
	@PreAuthorize("hasRole('ADMIN')")
	FacultyRequestResponse deny(@AuthenticationPrincipal CurrentUser me, @PathVariable UUID id,
			@Valid @RequestBody(required = false) DenyRequest req) {
		return service.deny(me, id, req == null ? null : req.reason());
	}
}
