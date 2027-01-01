package com.lookerservice.identity.internal.usecase.account;

import java.util.Objects;
import java.util.stream.Stream;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import com.lookerservice.identity.internal.persistence.OtpChallengeRepository;
import com.lookerservice.identity.internal.persistence.SessionRepository;
import com.lookerservice.identity.internal.persistence.UserRepository;
import com.lookerservice.identity.models.UserDeleted;
import com.lookerservice.platform.audit.AuditApi;
import com.lookerservice.platform.notifications.NotificationsApi;
import com.lookerservice.platform.security.SecurityApi;

/** Erases everything that says who the user is. Other modules clean up when they receive UserDeleted. */
@Component
public class DeleteAccount {

	private final SecurityApi security;
	private final ConfirmPerson confirmPerson;
	private final TransactionTemplate transaction;
	private final UserRepository users;
	private final SessionRepository sessions;
	private final OtpChallengeRepository challenges;
	private final NotificationsApi notifications;
	private final AuditApi audit;
	private final ApplicationEventPublisher events;

	public DeleteAccount(SecurityApi security, ConfirmPerson confirmPerson, TransactionTemplate transaction,
			UserRepository users, SessionRepository sessions, OtpChallengeRepository challenges,
			NotificationsApi notifications, AuditApi audit, ApplicationEventPublisher events) {
		this.security = security;
		this.confirmPerson = confirmPerson;
		this.transaction = transaction;
		this.users = users;
		this.sessions = sessions;
		this.challenges = challenges;
		this.notifications = notifications;
		this.audit = audit;
		this.events = events;
	}

	public void execute(String password, String googleIdToken) {
		var userId = security.requireAccount().id();
		confirmPerson.execute(userId, password, googleIdToken);
		transaction.executeWithoutResult(status -> {
			var user = users.find(userId).orElseThrow();
			challenges.deleteAll(Stream.of(user.email(), user.phone()).filter(Objects::nonNull).toList());
			users.erase(userId);
			sessions.deleteAll(userId);
			notifications.forget(userId);
			audit.record("user.deleted", "user", userId, null, null);
			events.publishEvent(new UserDeleted(userId));
		});
	}

}
