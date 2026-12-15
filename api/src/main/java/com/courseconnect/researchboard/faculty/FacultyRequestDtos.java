package com.courseconnect.researchboard.faculty;

import java.time.Instant;
import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class FacultyRequestDtos {

	private FacultyRequestDtos() {
	}

	public record CreateFacultyRequest(
			@NotBlank(message = "Select a department.") String departmentId,
			@NotBlank(message = "Title is required.") @Size(max = 150) String title,
			@Size(max = 1000) String note) {
	}

	public record DenyRequest(@Size(max = 1000) String reason) {
	}

	public record FacultyRequestResponse(UUID id, UUID userId, String name, String email, String departmentId,
			String departmentCode, String title, String note, FacultyRequest.Status status, String denialReason,
			String reviewedBy, Instant reviewedAt, Instant createdAt) {

		public static FacultyRequestResponse of(FacultyRequest r) {
			return new FacultyRequestResponse(r.getId(), r.getUser().getId(), r.getUser().displayName(),
					r.getUser().getEmail(), r.getDepartment().getId(), r.getDepartment().getCode(), r.getTitle(),
					r.getNote(), r.getStatus(), r.getDenialReason(),
					r.getReviewedBy() == null ? null : r.getReviewedBy().displayName(), r.getReviewedAt(),
					r.getCreatedAt());
		}
	}

	public record PendingCountResponse(long pending) {
	}
}
