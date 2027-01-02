package com.lookerservice.offering.internal.usecase.staff;

import java.util.Map;
import java.util.UUID;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.offering.internal.domain.OfferingErrors;
import com.lookerservice.offering.internal.domain.PermitStatus;
import com.lookerservice.offering.internal.persistence.ProviderServiceRepository;
import com.lookerservice.offering.models.ServicesChanged;
import com.lookerservice.platform.audit.AuditApi;

@Component
public class DecidePermit {

	private final ProviderServiceRepository services;
	private final AuditApi audit;
	private final ApplicationEventPublisher events;

	public DecidePermit(ProviderServiceRepository services, AuditApi audit, ApplicationEventPublisher events) {
		this.services = services;
		this.audit = audit;
		this.events = events;
	}

	@Transactional
	public void execute(UUID id, PermitStatus decision) {
		var service = services.lock(id).orElseThrow(OfferingErrors::serviceNotFound);
		if (service.permitStatus() == decision) {
			return;
		}
		services.changePermit(id, decision);
		audit.record("offering.permit_decided", "provider_service", id, Map.of("permit", service.permitStatus()),
				Map.of("permit", decision));
		events.publishEvent(new ServicesChanged(service.providerId()));
	}

}
