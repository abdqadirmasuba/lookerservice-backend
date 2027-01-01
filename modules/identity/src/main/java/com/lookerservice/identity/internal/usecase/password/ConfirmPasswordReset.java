package com.lookerservice.identity.internal.usecase.password;

import java.util.UUID;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.identity.internal.domain.OtpPurpose;
import com.lookerservice.identity.internal.domain.PasswordRule;
import com.lookerservice.identity.internal.persistence.SessionRepository;
import com.lookerservice.identity.internal.persistence.UserRepository;
import com.lookerservice.identity.internal.usecase.code.CheckCode;
import com.lookerservice.platform.audit.AuditApi;
import com.lookerservice.platform.errors.ApiException;

@Component
public class ConfirmPasswordReset {

	private final CheckCode checkCode;
	private final UserRepository users;
	private final PasswordEncoder encoder;
	private final SessionRepository sessions;
	private final AuditApi audit;

	public ConfirmPasswordReset(CheckCode checkCode, UserRepository users, PasswordEncoder encoder,
			SessionRepository sessions, AuditApi audit) {
		this.checkCode = checkCode;
		this.users = users;
		this.encoder = encoder;
		this.sessions = sessions;
		this.audit = audit;
	}

	/** Signs out every device, in case someone else was using the account. */
	@Transactional(noRollbackFor = ApiException.class)
	public void execute(UUID challengeId, String code, String newPassword) {
		PasswordRule.check(newPassword);
		var userId = checkCode.execute(challengeId, OtpPurpose.RESET_PASSWORD, code).userId();
		users.changePassword(userId, encoder.encode(newPassword));
		sessions.revokeAll(userId);
		audit.record("user.password_reset", "user", userId, null, null);
	}

}
