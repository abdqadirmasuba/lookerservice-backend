package com.lookerservice.catalog.internal.usecase.service;

import java.util.UUID;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.catalog.internal.persistence.ServiceRepository;
import com.lookerservice.catalog.models.ServiceRetired;
import com.lookerservice.platform.audit.AuditApi;

@Component
public class RetireService {

	private final LockService lockService;
	private final ServiceRepository services;
	private final AuditApi audit;
	private final ApplicationEventPublisher events;

	public RetireService(LockService lockService, ServiceRepository services, AuditApi audit,
			ApplicationEventPublisher events) {
		this.lockService = lockService;
		this.services = services;
		this.audit = audit;
		this.events = events;
	}

	@Transactional
	public void execute(UUID serviceId) {
		if (!lockService.execute(serviceId).active()) {
			return;
		}
		services.changeActive(serviceId, false);
		audit.record("service.retired", "service", serviceId, null, null);
		events.publishEvent(new ServiceRetired(serviceId));
	}

}
