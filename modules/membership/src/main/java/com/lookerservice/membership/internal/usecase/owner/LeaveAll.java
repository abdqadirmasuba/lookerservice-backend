package com.lookerservice.membership.internal.usecase.owner;

import java.util.UUID;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.membership.internal.persistence.ManagerRepository;
import com.lookerservice.membership.models.OwnerLeft;
import com.lookerservice.platform.audit.AuditApi;

/** For someone who deleted their account. Doing it twice is fine. */
@Component
public class LeaveAll {

	private final ManagerRepository managers;
	private final AuditApi audit;
	private final ApplicationEventPublisher events;

	public LeaveAll(ManagerRepository managers, AuditApi audit, ApplicationEventPublisher events) {
		this.managers = managers;
		this.audit = audit;
		this.events = events;
	}

	@Transactional
	public void execute(UUID userId) {
		var owned = managers.findOwned(userId);
		if (managers.endAll(userId)) {
			audit.record("membership.account_deleted", "user", userId, null, null);
		}
		owned.ifPresent(profile -> events.publishEvent(new OwnerLeft(profile)));
	}

}
