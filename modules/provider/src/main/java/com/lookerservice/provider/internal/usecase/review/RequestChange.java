package com.lookerservice.provider.internal.usecase.review;

import java.util.UUID;
import java.util.function.UnaryOperator;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.membership.models.ProfileRef;
import com.lookerservice.platform.audit.AuditApi;
import com.lookerservice.provider.internal.persistence.RequestedChangeRepository;
import com.lookerservice.provider.models.ChangeRequested;
import com.lookerservice.provider.models.RequestedChange;

/** Keeps a new name or place until staff reviewed it. Adds to what was requested before. */
@Component
public class RequestChange {

	private static final RequestedChange NOTHING = new RequestedChange(null, null, null, null, null, null);

	private final RequestedChangeRepository changes;
	private final AuditApi audit;
	private final ApplicationEventPublisher events;

	public RequestChange(RequestedChangeRepository changes, AuditApi audit, ApplicationEventPublisher events) {
		this.changes = changes;
		this.audit = audit;
		this.events = events;
	}

	/** @param addition adds to the earlier request; the id it gives is not used */
	@Transactional(propagation = Propagation.MANDATORY)
	public void execute(ProfileRef profile, UnaryOperator<RequestedChange> addition) {
		var before = changes.find(profile).orElse(null);
		var change = addition.apply(before == null ? NOTHING : before);
		var after = new RequestedChange(UUID.randomUUID(), change.name(), change.legalName(), change.areaId(),
				change.address(), change.pin());
		changes.save(profile, after);
		audit.record(profile.type().name().toLowerCase() + ".change_requested", profile.type().name().toLowerCase(),
				profile.id(), before, after);
		events.publishEvent(new ChangeRequested(profile, after.id()));
	}

}
