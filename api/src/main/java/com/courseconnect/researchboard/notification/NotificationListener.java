package com.courseconnect.researchboard.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Best-effort email: sent only after the change commits, off the request
 * thread, and a mail failure is logged but never undoes the change.
 */
@Component
public class NotificationListener {

	private static final Logger log = LoggerFactory.getLogger(NotificationListener.class);
	private static final String SIGN_OFF = "\n\nBest regards,\nResearch Board Team";

	private final JavaMailSender mail;
	private final String from;

	NotificationListener(JavaMailSender mail, @Value("${app.mail.from}") String from) {
		this.mail = mail;
		this.from = from;
	}

	@Async
	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void on(Events.ApplicationDecided e) {
		String body = e.approved()
				? """
						Dear %s,

						Congratulations! We are delighted to offer you the %s position. \
						A member of the department will reach out with next steps.""".formatted(e.applicantName(),
						e.projectTitle())
				: """
						Dear %s,

						Thank you for taking the time to apply for the %s role. After careful \
						consideration, we have decided to move forward with another candidate. We \
						appreciate your interest and wish you success in your future endeavors.""".formatted(
						e.applicantName(), e.projectTitle());
		send(e.applicantEmail(), "Application Status Change for " + e.projectTitle(), body);
	}

	@Async
	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void on(Events.FacultyRequestSubmitted e) {
		String body = """
				Hi,

				%s (%s) has asked for a faculty account.
				Department: %s
				Title: %s

				Review it on the admin page under Faculty requests.""".formatted(e.requesterName(),
				e.requesterEmail(), e.department(), e.title());
		for (String admin : e.adminEmails()) {
			send(admin, "Faculty account request from " + e.requesterName(), body);
		}
	}

	@Async
	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void on(Events.FacultyRequestDecided e) {
		String body = e.approved()
				? """
						Dear %s,

						Your faculty account on the Research Board has been approved. You can now post \
						research positions and review applicants.""".formatted(e.requesterName())
				: """
						Dear %s,

						Your request for a faculty account on the Research Board was not approved.%s

						If you think this is a mistake, please contact your department.""".formatted(
						e.requesterName(),
						e.denialReason() == null || e.denialReason().isBlank() ? ""
								: "\nReason: " + e.denialReason());
		send(e.requesterEmail(),
				e.approved() ? "Your faculty account is approved" : "Your faculty account request", body);
	}

	private void send(String to, String subject, String body) {
		try {
			SimpleMailMessage message = new SimpleMailMessage();
			message.setFrom(from);
			message.setTo(to);
			message.setSubject(subject);
			message.setText(body + SIGN_OFF);
			mail.send(message);
		}
		catch (RuntimeException ex) {
			log.error("Failed to send '{}' email to {}", subject, to, ex);
		}
	}
}
