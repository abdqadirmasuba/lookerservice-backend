package com.lookerservice.membership.internal.usecase.owner;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.membership.internal.persistence.ManagerRepository;
import com.lookerservice.membership.models.ProfileRef;
import com.lookerservice.platform.audit.AuditApi;

@Component
public class EndManagers {

	private final ManagerRepository managers;
	private final AuditApi audit;

	public EndManagers(ManagerRepository managers, AuditApi audit) {
		this.managers = managers;
		this.audit = audit;
	}

	@Transactional
	public void execute(ProfileRef profile) {
		if (managers.endAll(profile)) {
			audit.record("membership.ended", profile.type().name().toLowerCase(), profile.id(), null, null);
		}
	}

}
