package com.courseconnect.researchboard.application;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.courseconnect.researchboard.listing.Listing;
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

/**
 * A student's application to a listing. (listing, applicant) is unique in the
 * database: one application per user per listing, with no re-apply.
 */
@Entity
@Table(name = "application")
public class Application {

	public static final String UNIQUE_CONSTRAINT = "uq_application_listing_applicant";

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "listing_id", updatable = false)
	private Listing listing;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "applicant_id", updatable = false)
	private AppUser applicant;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private ApplicationStatus status = ApplicationStatus.PENDING;

	/** Form answers plus a snapshot of the applicant's profile at submission. */
	@JdbcTypeCode(SqlTypes.JSON)
	@Column(nullable = false, columnDefinition = "jsonb")
	private Map<String, Object> answers = new HashMap<>();

	@Column(name = "resume_url")
	private String resumeUrl;

	@Column(name = "submitted_at", nullable = false, updatable = false)
	private Instant submittedAt = Instant.now();

	@Column(name = "decided_at")
	private Instant decidedAt;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "decided_by")
	private AppUser decidedBy;

	protected Application() {
	}

	public Application(Listing listing, AppUser applicant, Map<String, Object> answers, String resumeUrl) {
		this.listing = listing;
		this.applicant = applicant;
		this.answers = answers;
		this.resumeUrl = resumeUrl;
	}

	public void setStatus(ApplicationStatus status, AppUser decider) {
		this.status = status;
		boolean decided = status != ApplicationStatus.PENDING;
		this.decidedAt = decided ? Instant.now() : null;
		this.decidedBy = decided ? decider : null;
	}

	public UUID getId() {
		return id;
	}

	public Listing getListing() {
		return listing;
	}

	public AppUser getApplicant() {
		return applicant;
	}

	public ApplicationStatus getStatus() {
		return status;
	}

	public Map<String, Object> getAnswers() {
		return answers;
	}

	public String getResumeUrl() {
		return resumeUrl;
	}

	public Instant getSubmittedAt() {
		return submittedAt;
	}

	public Instant getDecidedAt() {
		return decidedAt;
	}
}
