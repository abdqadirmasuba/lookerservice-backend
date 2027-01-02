package com.lookerservice.catalog.internal.usecase.service;

import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.catalog.internal.persistence.ServiceRepository;
import com.lookerservice.platform.audit.AuditApi;
import com.lookerservice.platform.errors.ApiException;

@Component
public class RestoreService {

	private final LockService lockService;
	private final ServiceRepository services;
	private final AuditApi audit;

	public RestoreService(LockService lockService, ServiceRepository services, AuditApi audit) {
		this.lockService = lockService;
		this.services = services;
		this.audit = audit;
	}

	/** Providers can choose the service again. */
	@Transactional
	public void execute(UUID serviceId) {
		var service = lockService.execute(serviceId);
		if (service.mergedIntoId() != null) {
			throw ApiException.conflict("service_merged", "This service was merged into another one.");
		}
		if (service.active()) {
			return;
		}
		services.changeActive(serviceId, true);
		audit.record("service.restored", "service", serviceId, null, null);
	}

}
