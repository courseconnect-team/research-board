package com.courseconnect.researchboard.application;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

import com.courseconnect.researchboard.common.PhoneNumber;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class ApplicationDtos {

	private ApplicationDtos() {
	}

	/**
	 * Same fields and rules as CourseConnect's research application form.
	 * The profile fields also update the applicant's saved profile.
	 */
	public record ApplyRequest(
			@NotBlank(message = "First name is required.") @Size(max = 100) String firstName,
			@NotBlank(message = "Last name is required.") @Size(max = 100) String lastName,
			@NotBlank(message = "Phone number is required.") @PhoneNumber String phone,
			@NotBlank(message = "Select a department.") String departmentId,
			@NotBlank(message = "Degree is required.") @Size(max = 100) String degree,
			@NotNull(message = "GPA is required.")
			@DecimalMin(value = "0.0", message = "GPA must be a number between 0.0 and 4.0.")
			@DecimalMax(value = "4.0", message = "GPA must be a number between 0.0 and 4.0.") BigDecimal gpa,
			@NotNull(message = "Graduation date is required.") LocalDate graduationDate,
			@NotBlank(message = "Resume URL is required.") @Size(max = 2000)
			@Pattern(regexp = "^https?://[\\w.-]+\\.[a-zA-Z]{2,}.*$",
					message = "Enter a full URL starting with http:// or https://.") String resumeUrl,
			@NotBlank(message = "Please describe your qualifications.") @Size(max = 5000) String qualifications,
			@NotNull(message = "Weekly hours are required.")
			@Min(value = 1, message = "Enter a whole number of hours between 1 and 40.")
			@Max(value = 40, message = "Enter a whole number of hours between 1 and 40.") Integer weeklyHours) {
	}

	public record StatusUpdateRequest(@NotNull ApplicationStatus status) {
	}

	public record ApplicantRef(UUID id, String name, String email) {
	}

	/** What the listing's faculty see. */
	public record ApplicationResponse(UUID id, UUID listingId, ApplicantRef applicant, ApplicationStatus status,
			Map<String, Object> answers, String resumeUrl, Instant submittedAt, Instant decidedAt) {

		static ApplicationResponse of(Application a) {
			var u = a.getApplicant();
			return new ApplicationResponse(a.getId(), a.getListing().getId(),
					new ApplicantRef(u.getId(), u.displayName(), u.getEmail()), a.getStatus(), a.getAnswers(),
					a.getResumeUrl(), a.getSubmittedAt(), a.getDecidedAt());
		}
	}

	/** What the applicant sees on My Applications. */
	public record MyApplicationResponse(UUID id, UUID listingId, String listingTitle, boolean listingOpen,
			ApplicationStatus status, Instant submittedAt, Instant decidedAt) {

		static MyApplicationResponse of(Application a) {
			var l = a.getListing();
			return new MyApplicationResponse(a.getId(), l.getId(), l.getTitle(), !l.isDeleted(), a.getStatus(),
					a.getSubmittedAt(), a.getDecidedAt());
		}
	}
}
