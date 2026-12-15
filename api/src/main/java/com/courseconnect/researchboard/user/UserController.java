package com.courseconnect.researchboard.user;

import java.util.UUID;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.courseconnect.researchboard.common.PageResponse;
import com.courseconnect.researchboard.security.CurrentUser;
import com.courseconnect.researchboard.user.UserDtos.ChangeRoleRequest;
import com.courseconnect.researchboard.user.UserDtos.UpdateProfileRequest;
import com.courseconnect.researchboard.user.UserDtos.UserResponse;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

@RestController
@RequestMapping("/api/v1")
public class UserController {

	private final UserService service;

	UserController(UserService service) {
		this.service = service;
	}

	@GetMapping("/me")
	UserResponse me(@AuthenticationPrincipal CurrentUser me) {
		return service.get(me.id());
	}

	@PatchMapping("/me")
	UserResponse updateMe(@AuthenticationPrincipal CurrentUser me, @Valid @RequestBody UpdateProfileRequest req) {
		return service.updateProfile(me.id(), req);
	}

	@GetMapping("/admin/users")
	@PreAuthorize("hasRole('ADMIN')")
	PageResponse<UserResponse> users(@RequestParam(required = false) String q,
			@RequestParam(required = false) Role role, @RequestParam(defaultValue = "0") @Min(0) int page,
			@RequestParam(defaultValue = "25") @Min(1) @Max(100) int size) {
		return service.search(q, role, PageRequest.of(page, size, Sort.by("email")));
	}

	@PatchMapping("/admin/users/{id}/role")
	@PreAuthorize("hasRole('ADMIN')")
	UserResponse changeRole(@AuthenticationPrincipal CurrentUser me, @PathVariable UUID id,
			@Valid @RequestBody ChangeRoleRequest req) {
		return service.changeRole(me, id, req.role());
	}
}
