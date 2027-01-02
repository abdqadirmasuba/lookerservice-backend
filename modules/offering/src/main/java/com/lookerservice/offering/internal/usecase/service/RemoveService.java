package com.lookerservice.offering.internal.usecase.service;

import java.util.UUID;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.offering.internal.domain.OfferingErrors;
import com.lookerservice.offering.internal.persistence.ProviderServiceRepository;
import com.lookerservice.offering.internal.usecase.access.CheckEditable;
import com.lookerservice.offering.models.ServicesChanged;
import com.lookerservice.platform.audit.AuditApi;

@Component
public class RemoveService {

	private final CheckEditable checkEditable;
	private final ProviderServiceRepository services;
	private final DeleteService deleteService;
	private final AuditApi audit;
	private final ApplicationEventPublisher events;

	public RemoveService(CheckEditable checkEditable, ProviderServiceRepository services,
			DeleteService deleteService, AuditApi audit, ApplicationEventPublisher events) {
		this.checkEditable = checkEditable;
		this.services = services;
		this.deleteService = deleteService;
		this.audit = audit;
		this.events = events;
	}

	@Transactional
	public void execute(UUID providerId, UUID id) {
		checkEditable.execute(providerId);
		var service = services.lock(id).filter(found -> found.providerId().equals(providerId))
				.orElseThrow(OfferingErrors::serviceNotFound);
		deleteService.execute(id);
		audit.record("offering.service_removed", "provider", providerId, service, null);
		events.publishEvent(new ServicesChanged(providerId));
	}

}
