package com.lookerservice.staff.internal.usecase.management;

import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.platform.audit.AuditApi;
import com.lookerservice.platform.errors.ApiException;
import com.lookerservice.staff.internal.domain.LinkPurpose;
import com.lookerservice.staff.internal.domain.StaffStatus;
import com.lookerservice.staff.internal.persistence.PendingSignInRepository;
import com.lookerservice.staff.internal.persistence.RecoveryCodeRepository;
import com.lookerservice.staff.internal.persistence.SessionRepository;
import com.lookerservice.staff.internal.persistence.StaffRepository;
import com.lookerservice.staff.internal.usecase.link.SendLink;

/** For someone who lost their phone and recovery codes, or whose invitation expired: they join again. */
@Component
public class ResetStaffAccess {

	private final LockStaffToChange lockStaffToChange;
	private final StaffRepository staff;
	private final RecoveryCodeRepository recoveryCodes;
	private final SessionRepository sessions;
	private final PendingSignInRepository signIns;
	private final SendLink sendLink;
	private final AuditApi audit;

	public ResetStaffAccess(LockStaffToChange lockStaffToChange, StaffRepository staff,
			RecoveryCodeRepository recoveryCodes, SessionRepository sessions, PendingSignInRepository signIns,
			SendLink sendLink, AuditApi audit) {
		this.lockStaffToChange = lockStaffToChange;
		this.staff = staff;
		this.recoveryCodes = recoveryCodes;
		this.sessions = sessions;
		this.signIns = signIns;
		this.sendLink = sendLink;
		this.audit = audit;
	}

	@Transactional
	public void execute(UUID staffId) {
		var person = lockStaffToChange.execute(staffId).staff();
		if (person.status() == StaffStatus.SUSPENDED) {
			throw ApiException.conflict("staff_suspended", "Restore this staff member first.");
		}
		staff.clearAccess(staffId);
		recoveryCodes.deleteAll(staffId);
		sessions.revokeAll(staffId);
		signIns.deleteAll(staffId);
		sendLink.execute(person, LinkPurpose.INVITATION);
		audit.record("staff.access_reset", "staff", staffId, null, null);
	}

}
