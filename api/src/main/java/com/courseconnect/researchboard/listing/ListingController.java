package com.courseconnect.researchboard.listing;

import java.util.UUID;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.courseconnect.researchboard.common.PageResponse;
import com.courseconnect.researchboard.listing.ListingDtos.ListingRequest;
import com.courseconnect.researchboard.listing.ListingDtos.ListingResponse;
import com.courseconnect.researchboard.security.CurrentUser;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

@RestController
@RequestMapping("/api/v1/listings")
@Validated
public class ListingController {

	private final ListingService service;

	ListingController(ListingService service) {
		this.service = service;
	}

	@GetMapping
	PageResponse<ListingResponse> search(@AuthenticationPrincipal CurrentUser me,
			@RequestParam(required = false) String department, @RequestParam(required = false) String level,
			@RequestParam(required = false) String term, @RequestParam(required = false) String q,
			/** Only listings the caller owns or co-manages (the faculty "Manage" page). */
			@RequestParam(defaultValue = "false") boolean mine,
			@RequestParam(defaultValue = "0") @Min(0) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		return service.search(me, department, level, term, q, mine,
				PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));
	}

	@GetMapping("/{id}")
	ListingResponse get(@AuthenticationPrincipal CurrentUser me, @PathVariable UUID id) {
		return service.get(me, id);
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasAnyRole('FACULTY', 'ADMIN')")
	ListingResponse create(@AuthenticationPrincipal CurrentUser me, @Valid @RequestBody ListingRequest req) {
		return service.create(me, req);
	}

	@PutMapping("/{id}")
	@PreAuthorize("hasAnyRole('FACULTY', 'ADMIN')")
	ListingResponse update(@AuthenticationPrincipal CurrentUser me, @PathVariable UUID id,
			@Valid @RequestBody ListingRequest req) {
		return service.update(me, id, req);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@PreAuthorize("hasAnyRole('FACULTY', 'ADMIN')")
	void delete(@AuthenticationPrincipal CurrentUser me, @PathVariable UUID id) {
		service.delete(me, id);
	}
}
