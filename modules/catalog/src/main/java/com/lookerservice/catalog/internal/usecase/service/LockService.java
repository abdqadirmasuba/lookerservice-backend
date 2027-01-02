package com.lookerservice.catalog.internal.usecase.service;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.catalog.internal.domain.CatalogService;
import com.lookerservice.catalog.internal.persistence.ServiceRepository;
import com.lookerservice.platform.errors.ApiException;

/** Finds a service to change, and makes other changes to it wait. */
@Component
public class LockService {

	private final ServiceRepository services;

	public LockService(ServiceRepository services) {
		this.services = services;
	}

	@Transactional(propagation = Propagation.MANDATORY)
	public CatalogService execute(UUID serviceId) {
		return services.lock(List.of(serviceId)).stream().findFirst()
				.orElseThrow(() -> ApiException.notFound("service_not_found", "This service does not exist."));
	}

}
