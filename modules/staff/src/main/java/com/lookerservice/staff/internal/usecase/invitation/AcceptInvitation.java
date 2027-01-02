package com.lookerservice.staff.internal.usecase.invitation;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.platform.audit.AuditApi;
import com.lookerservice.platform.errors.ApiException;
import com.lookerservice.platform.security.models.SecretToken;
import com.lookerservice.staff.internal.domain.Joined;
import com.lookerservice.staff.internal.domain.LinkPurpose;
import com.lookerservice.staff.internal.domain.RecoveryCodes;
import com.lookerservice.staff.internal.domain.StaffPasswordRule;
import com.lookerservice.staff.internal.domain.StaffStatus;
import com.lookerservice.staff.internal.persistence.EmailLinkRepository;
import com.lookerservice.staff.internal.persistence.RecoveryCodeRepository;
import com.lookerservice.staff.internal.persistence.StaffRepository;
import com.lookerservice.staff.internal.usecase.link.CheckLink;
import com.lookerservice.staff.internal.usecase.signin.CheckSecondFactor;
import com.lookerservice.staff.internal.usecase.signin.OpenSession;

/** Second step of joining: a password, and a code that proves the authenticator app works. */
@Component
public class AcceptInvitation {

	private final CheckLink checkLink;
	private final CheckSecondFactor checkSecondFactor;
	private final StaffRepository staff;
	private final PasswordEncoder encoder;
	private final EmailLinkRepository links;
	private final RecoveryCodeRepository recoveryCodes;
	private final AuditApi audit;
	private final OpenSession openSession;

	public AcceptInvitation(CheckLink checkLink, CheckSecondFactor checkSecondFactor, StaffRepository staff,
			PasswordEncoder encoder, EmailLinkRepository links, RecoveryCodeRepository recoveryCodes, AuditApi audit,
			OpenSession openSession) {
		this.checkLink = checkLink;
		this.checkSecondFactor = checkSecondFactor;
		this.staff = staff;
		this.encoder = encoder;
		this.links = links;
		this.recoveryCodes = recoveryCodes;
		this.audit = audit;
		this.openSession = openSession;
	}

	@Transactional(noRollbackFor = ApiException.class)
	public Joined execute(SecretToken token, String password, String code, String ip) {
		StaffPasswordRule.check(password);
		var staffId = checkLink.execute(token, LinkPurpose.INVITATION, ip);
		checkSecondFactor.execute(staffId, code);
		staff.changePassword(staffId, encoder.encode(password));
		staff.changeStatus(staffId, StaffStatus.ACTIVE);
		links.deleteAll(staffId);
		var codes = RecoveryCodes.create();
		recoveryCodes.replace(staffId, codes);
		audit.record("staff.joined", "staff", staffId, null, null);
		return new Joined(openSession.execute(staffId), codes);
	}

}
