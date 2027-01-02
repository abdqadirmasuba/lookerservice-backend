package com.lookerservice.staff.internal.usecase.management;

import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.platform.audit.AuditApi;
import com.lookerservice.staff.internal.domain.LinkPurpose;
import com.lookerservice.staff.internal.domain.StaffStatus;
import com.lookerservice.staff.internal.persistence.StaffRepository;
import com.lookerservice.staff.internal.usecase.link.SendLink;

@Component
public class RestoreStaff {

	private final LockStaffToChange lockStaffToChange;
	private final StaffRepository staff;
	private final SendLink sendLink;
	private final AuditApi audit;

	public RestoreStaff(LockStaffToChange lockStaffToChange, StaffRepository staff, SendLink sendLink, AuditApi audit) {
		this.lockStaffToChange = lockStaffToChange;
		this.staff = staff;
		this.sendLink = sendLink;
		this.audit = audit;
	}

	/** Someone who was suspended before they joined gets a new invitation. */
	@Transactional
	public void execute(UUID staffId) {
		var person = lockStaffToChange.execute(staffId).staff();
		if (person.status() != StaffStatus.SUSPENDED) {
			return;
		}
		var joined = person.passwordHash() != null;
		staff.changeStatus(staffId, joined ? StaffStatus.ACTIVE : StaffStatus.INVITED);
		if (!joined) {
			sendLink.execute(person, LinkPurpose.INVITATION);
		}
		audit.record("staff.restored", "staff", staffId, null, null);
	}

}
