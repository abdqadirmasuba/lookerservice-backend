package com.lookerservice.staff.internal.usecase.password;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.platform.audit.AuditApi;
import com.lookerservice.platform.errors.ApiException;
import com.lookerservice.platform.security.models.SecretToken;
import com.lookerservice.staff.internal.domain.LinkPurpose;
import com.lookerservice.staff.internal.domain.StaffPasswordRule;
import com.lookerservice.staff.internal.persistence.EmailLinkRepository;
import com.lookerservice.staff.internal.persistence.SessionRepository;
import com.lookerservice.staff.internal.persistence.StaffRepository;
import com.lookerservice.staff.internal.usecase.link.CheckLink;
import com.lookerservice.staff.internal.usecase.signin.CheckSecondFactor;

@Component
public class ConfirmPasswordReset {

	private final CheckLink checkLink;
	private final CheckSecondFactor checkSecondFactor;
	private final StaffRepository staff;
	private final PasswordEncoder encoder;
	private final EmailLinkRepository links;
	private final SessionRepository sessions;
	private final AuditApi audit;

	public ConfirmPasswordReset(CheckLink checkLink, CheckSecondFactor checkSecondFactor, StaffRepository staff,
			PasswordEncoder encoder, EmailLinkRepository links, SessionRepository sessions, AuditApi audit) {
		this.checkLink = checkLink;
		this.checkSecondFactor = checkSecondFactor;
		this.staff = staff;
		this.encoder = encoder;
		this.links = links;
		this.sessions = sessions;
		this.audit = audit;
	}

	/** Needs the second factor too, so that someone who can read the email cannot get in. */
	@Transactional(noRollbackFor = ApiException.class)
	public void execute(SecretToken token, String newPassword, String code, String ip) {
		StaffPasswordRule.check(newPassword);
		var staffId = checkLink.execute(token, LinkPurpose.RESET_PASSWORD, ip);
		checkSecondFactor.execute(staffId, code);
		staff.changePassword(staffId, encoder.encode(newPassword));
		links.deleteAll(staffId);
		sessions.revokeAll(staffId);
		audit.record("staff.password_reset", "staff", staffId, null, null);
	}

}
