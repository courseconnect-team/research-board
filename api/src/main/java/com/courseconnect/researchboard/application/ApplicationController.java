package com.courseconnect.researchboard.application;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.courseconnect.researchboard.application.ApplicationDtos.ApplicationResponse;
import com.courseconnect.researchboard.application.ApplicationDtos.ApplyRequest;
import com.courseconnect.researchboard.application.ApplicationDtos.MyApplicationResponse;
import com.courseconnect.researchboard.application.ApplicationDtos.StatusUpdateRequest;
import com.courseconnect.researchboard.security.CurrentUser;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1")
public class ApplicationController {

	private final ApplicationService service;

	ApplicationController(ApplicationService service) {
		this.service = service;
	}

	/** 409 with code "already-applied" if the caller has applied before. */
	@PostMapping("/listings/{listingId}/applications")
	@ResponseStatus(HttpStatus.CREATED)
	MyApplicationResponse apply(@AuthenticationPrincipal CurrentUser me, @PathVariable UUID listingId,
			@Valid @RequestBody ApplyRequest req) {
		return service.submit(me, listingId, req);
	}

	@GetMapping("/listings/{listingId}/applications")
	List<ApplicationResponse> forListing(@AuthenticationPrincipal CurrentUser me, @PathVariable UUID listingId) {
		return service.listForListing(me, listingId);
	}

	@PatchMapping("/applications/{id}/status")
	ApplicationResponse updateStatus(@AuthenticationPrincipal CurrentUser me, @PathVariable UUID id,
			@Valid @RequestBody StatusUpdateRequest req) {
		return service.updateStatus(me, id, req.status());
	}

	@GetMapping("/me/applications")
	List<MyApplicationResponse> mine(@AuthenticationPrincipal CurrentUser me) {
		return service.mine(me);
	}
}
