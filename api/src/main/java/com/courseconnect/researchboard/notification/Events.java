package com.courseconnect.researchboard.notification;

import java.util.List;

/**
 * Domain events published inside a transaction and turned into emails only
 * after it commits. They carry plain values, not entities, so the listener
 * never touches a closed persistence context.
 */
public final class Events {

	private Events() {
	}

	public record ApplicationDecided(String applicantEmail, String applicantName, String projectTitle,
			boolean approved) {
	}

	public record FacultyRequestSubmitted(String requesterName, String requesterEmail, String department,
			String title, List<String> adminEmails) {
	}

	public record FacultyRequestDecided(String requesterEmail, String requesterName, boolean approved,
			String denialReason) {
	}
}
