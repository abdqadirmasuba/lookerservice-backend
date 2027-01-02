package com.lookerservice.staff.internal.usecase.invitation;

import java.util.List;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.platform.audit.AuditApi;
import com.lookerservice.staff.internal.config.StaffProperties;
import com.lookerservice.staff.internal.domain.LinkPurpose;
import com.lookerservice.staff.internal.domain.StaffEmail;
import com.lookerservice.staff.internal.domain.StaffStatus;
import com.lookerservice.staff.internal.persistence.EmailLinkRepository;
import com.lookerservice.staff.internal.persistence.RoleRepository;
import com.lookerservice.staff.internal.persistence.StaffRepository;
import com.lookerservice.staff.internal.usecase.link.SendLink;

/** Lets the very first super admin in, because nobody else can invite them. */
@Component
public class InviteFirstStaff {

	private final StaffProperties properties;
	private final StaffRepository staff;
	private final EmailLinkRepository links;
	private final RoleRepository roles;
	private final SendLink sendLink;
	private final AuditApi audit;

	public InviteFirstStaff(StaffProperties properties, StaffRepository staff, EmailLinkRepository links,
			RoleRepository roles, SendLink sendLink, AuditApi audit) {
		this.properties = properties;
		this.staff = staff;
		this.links = links;
		this.roles = roles;
		this.sendLink = sendLink;
		this.audit = audit;
	}

	/** Does nothing once someone is active, or while an invitation is still open. */
	@EventListener(ApplicationReadyEvent.class)
	@Transactional
	public void execute() {
		if (properties.firstEmail().isBlank() || staff.existsActive() || links.hasOpen(LinkPurpose.INVITATION)) {
			return;
		}
		var email = StaffEmail.normalize(properties.firstEmail());
		var first = staff.findByEmail(email).orElseGet(() -> staff.add(email, "Super admin"));
		if (first.status() != StaffStatus.INVITED) {
			return;
		}
		roles.give(first.id(), List.of(roles.findSuperAdmin()));
		sendLink.execute(first, LinkPurpose.INVITATION);
		audit.record("staff.invited", "staff", first.id(), null, null);
	}

}
