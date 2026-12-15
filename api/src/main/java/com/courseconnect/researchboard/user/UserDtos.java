package com.courseconnect.researchboard.user;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import com.courseconnect.researchboard.common.PhoneNumber;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class UserDtos {

	private UserDtos() {
	}

	public record UserResponse(UUID id, String email, String firstName, String lastName, Role role,
			String departmentId, String phone, String degree, BigDecimal gpa, LocalDate graduationDate,
			Instant createdAt) {

		public static UserResponse of(AppUser u) {
			return new UserResponse(u.getId(), u.getEmail(), u.getFirstName(), u.getLastName(), u.getRole(),
					u.getDepartment() == null ? null : u.getDepartment().getId(), u.getPhone(), u.getDegree(),
					u.getGpa(), u.getGraduationDate(), u.getCreatedAt());
		}
	}

	/** PATCH /me: a null field is left unchanged. */
	public record UpdateProfileRequest(
			@Size(max = 100) String firstName,
			@Size(max = 100) String lastName,
			@PhoneNumber String phone,
			String departmentId,
			@Size(max = 100) String degree,
			@DecimalMin(value = "0.0", message = "GPA must be a number between 0.0 and 4.0.")
			@DecimalMax(value = "4.0", message = "GPA must be a number between 0.0 and 4.0.") BigDecimal gpa,
			LocalDate graduationDate) {
	}

	public record ChangeRoleRequest(@NotNull Role role) {
	}
}
