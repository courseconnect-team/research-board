package com.courseconnect.researchboard.faculty;

import java.time.Instant;
import java.util.UUID;

import com.courseconnect.researchboard.department.Department;
import com.courseconnect.researchboard.user.AppUser;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** A request to become FACULTY, waiting for an admin's decision. */
@Entity
@Table(name = "faculty_request")
public class FacultyRequest {

	public enum Status {
		PENDING, APPROVED, DENIED
	}

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id")
	private AppUser user;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "department_id")
	private Department department;

	@Column(nullable = false)
	private String title;

	private String note;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private Status status = Status.PENDING;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "reviewed_by")
	private AppUser reviewedBy;

	@Column(name = "reviewed_at")
	private Instant reviewedAt;

	@Column(name = "denial_reason")
	private String denialReason;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt = Instant.now();

	protected FacultyRequest() {
	}

	public FacultyRequest(AppUser user, Department department, String title, String note) {
		this.user = user;
		this.department = department;
		this.title = title;
		this.note = note;
	}

	public void decide(AppUser admin, Status decision, String denialReason) {
		this.status = decision;
		this.reviewedBy = admin;
		this.reviewedAt = Instant.now();
		this.denialReason = decision == Status.DENIED ? denialReason : null;
	}

	public UUID getId() {
		return id;
	}

	public AppUser getUser() {
		return user;
	}

	public Department getDepartment() {
		return department;
	}

	public String getTitle() {
		return title;
	}

	public String getNote() {
		return note;
	}

	public Status getStatus() {
		return status;
	}

	public AppUser getReviewedBy() {
		return reviewedBy;
	}

	public Instant getReviewedAt() {
		return reviewedAt;
	}

	public String getDenialReason() {
		return denialReason;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}
}
