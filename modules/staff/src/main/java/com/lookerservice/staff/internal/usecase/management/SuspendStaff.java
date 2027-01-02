package com.lookerservice.staff.internal.usecase.management;

import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.platform.audit.AuditApi;
import com.lookerservice.staff.internal.domain.StaffStatus;
import com.lookerservice.staff.internal.persistence.EmailLinkRepository;
import com.lookerservice.staff.internal.persistence.PendingSignInRepository;
import com.lookerservice.staff.internal.persistence.SessionRepository;
import com.lookerservice.staff.internal.persistence.StaffRepository;

@Component
public class SuspendStaff {

	private final LockStaffToChange lockStaffToChange;
	private final StaffRepository staff;
	private final SessionRepository sessions;
	private final PendingSignInRepository signIns;
	private final EmailLinkRepository links;
	private final AuditApi audit;

	public SuspendStaff(LockStaffToChange lockStaffToChange, StaffRepository staff, SessionRepository sessions,
			PendingSignInRepository signIns, EmailLinkRepository links, AuditApi audit) {
		this.lockStaffToChange = lockStaffToChange;
		this.staff = staff;
		this.sessions = sessions;
		this.signIns = signIns;
		this.links = links;
		this.audit = audit;
	}

	@Transactional
	public void execute(UUID staffId) {
		if (lockStaffToChange.execute(staffId).staff().status() == StaffStatus.SUSPENDED) {
			return;
		}
		staff.changeStatus(staffId, StaffStatus.SUSPENDED);
		sessions.revokeAll(staffId);
		signIns.deleteAll(staffId);
		links.deleteAll(staffId);
		audit.record("staff.suspended", "staff", staffId, null, null);
	}

}
