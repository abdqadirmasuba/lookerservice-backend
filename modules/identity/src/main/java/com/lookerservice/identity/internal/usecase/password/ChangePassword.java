package com.lookerservice.identity.internal.usecase.password;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import com.lookerservice.identity.internal.domain.PasswordRule;
import com.lookerservice.identity.internal.persistence.SessionRepository;
import com.lookerservice.identity.internal.persistence.UserRepository;
import com.lookerservice.identity.internal.usecase.account.ConfirmPerson;
import com.lookerservice.platform.audit.AuditApi;
import com.lookerservice.platform.security.SecurityApi;

@Component
public class ChangePassword {

	private final SecurityApi security;
	private final ConfirmPerson confirmPerson;
	private final UserRepository users;
	private final PasswordEncoder encoder;
	private final SessionRepository sessions;
	private final AuditApi audit;
	private final TransactionTemplate transaction;

	public ChangePassword(SecurityApi security, ConfirmPerson confirmPerson, UserRepository users,
			PasswordEncoder encoder, SessionRepository sessions, AuditApi audit, TransactionTemplate transaction) {
		this.security = security;
		this.confirmPerson = confirmPerson;
		this.users = users;
		this.encoder = encoder;
		this.sessions = sessions;
		this.audit = audit;
		this.transaction = transaction;
	}

	/** Signs out the user's other devices. */
	public void execute(String currentPassword, String newPassword) {
		PasswordRule.check(newPassword);
		var account = security.requireAccount();
		confirmPerson.execute(account.id(), currentPassword, null);
		var hash = encoder.encode(newPassword);
		transaction.executeWithoutResult(status -> {
			users.changePassword(account.id(), hash);
			sessions.revokeOthers(account.id(), account.sessionId());
			audit.record("user.password_changed", "user", account.id(), null, null);
		});
	}

}
