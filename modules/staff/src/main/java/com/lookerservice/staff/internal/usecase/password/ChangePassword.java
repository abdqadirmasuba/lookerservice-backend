package com.lookerservice.staff.internal.usecase.password;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import com.lookerservice.platform.audit.AuditApi;
import com.lookerservice.platform.errors.ApiException;
import com.lookerservice.platform.ratelimits.RateLimitsApi;
import com.lookerservice.platform.security.SecurityApi;
import com.lookerservice.staff.internal.domain.StaffLimits;
import com.lookerservice.staff.internal.domain.StaffPasswordRule;
import com.lookerservice.staff.internal.domain.StaffUser;
import com.lookerservice.staff.internal.persistence.SessionRepository;
import com.lookerservice.staff.internal.persistence.StaffRepository;

@Component
public class ChangePassword {

	private final SecurityApi security;
	private final RateLimitsApi rateLimits;
	private final StaffRepository staff;
	private final PasswordEncoder encoder;
	private final SessionRepository sessions;
	private final AuditApi audit;
	private final TransactionTemplate transaction;

	public ChangePassword(SecurityApi security, RateLimitsApi rateLimits, StaffRepository staff,
			PasswordEncoder encoder, SessionRepository sessions, AuditApi audit, TransactionTemplate transaction) {
		this.security = security;
		this.rateLimits = rateLimits;
		this.staff = staff;
		this.encoder = encoder;
		this.sessions = sessions;
		this.audit = audit;
		this.transaction = transaction;
	}

	/** Signs out the person's other browsers. */
	public void execute(String currentPassword, String newPassword) {
		StaffPasswordRule.check(newPassword);
		var account = security.requireAccount();
		rateLimits.check(StaffLimits.PASSWORD_CHECKS, account.id().toString());
		staff.find(account.id()).filter(StaffUser::isActive)
				.filter(found -> encoder.matches(currentPassword, found.passwordHash()))
				.orElseThrow(() -> ApiException.forbidden("not_confirmed", "Your current password is not correct."));
		var hash = encoder.encode(newPassword);
		transaction.executeWithoutResult(status -> {
			staff.changePassword(account.id(), hash);
			sessions.revokeOthers(account.id(), account.sessionId());
			audit.record("staff.password_changed", "staff", account.id(), null, null);
		});
	}

}
