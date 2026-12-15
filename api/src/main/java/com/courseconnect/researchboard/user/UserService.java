package com.courseconnect.researchboard.user;

import java.util.UUID;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.courseconnect.researchboard.common.ApiException;
import com.courseconnect.researchboard.common.PageResponse;
import com.courseconnect.researchboard.department.DepartmentRepository;
import com.courseconnect.researchboard.security.CurrentUser;
import com.courseconnect.researchboard.user.UserDtos.UpdateProfileRequest;
import com.courseconnect.researchboard.user.UserDtos.UserResponse;

@Service
public class UserService {

	private final AppUserRepository users;
	private final DepartmentRepository departments;

	UserService(AppUserRepository users, DepartmentRepository departments) {
		this.users = users;
		this.departments = departments;
	}

	@Transactional(readOnly = true)
	public UserResponse get(UUID id) {
		return UserResponse.of(users.require(id));
	}

	@Transactional
	public UserResponse updateProfile(UUID userId, UpdateProfileRequest req) {
		return UserResponse.of(applyProfile(userId, req));
	}

	/** Applies the non-null fields; also used by the application form. */
	@Transactional
	public AppUser applyProfile(UUID userId, UpdateProfileRequest req) {
		AppUser user = users.require(userId);
		if (req.firstName() != null) user.setFirstName(req.firstName().trim());
		if (req.lastName() != null) user.setLastName(req.lastName().trim());
		if (req.phone() != null) user.setPhone(req.phone().trim());
		if (req.departmentId() != null) user.setDepartment(departments.require(req.departmentId()));
		if (req.degree() != null) user.setDegree(req.degree().trim());
		if (req.gpa() != null) user.setGpa(req.gpa());
		if (req.graduationDate() != null) user.setGraduationDate(req.graduationDate());
		return user;
	}

	@Transactional(readOnly = true)
	public PageResponse<UserResponse> search(String q, Role role, Pageable pageable) {
		return PageResponse.of(users.search(q == null || q.isBlank() ? null : q.trim(), role, pageable),
				UserResponse::of);
	}

	@Transactional
	public UserResponse changeRole(CurrentUser admin, UUID userId, Role role) {
		if (admin.id().equals(userId)) {
			// Stops the last admin from locking everyone out by demoting themselves.
			throw ApiException.conflict("own-role", "You can't change your own role.");
		}
		AppUser user = users.require(userId);
		user.setRole(role);
		return UserResponse.of(user);
	}
}
