package com.lookerservice.offering.internal.usecase.service;

import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.offering.internal.persistence.ProviderServiceRepository;

/** For a provider that is gone. Doing it twice is fine. */
@Component
public class DeleteAllServices {

	private final ProviderServiceRepository services;
	private final DeleteService deleteService;

	public DeleteAllServices(ProviderServiceRepository services, DeleteService deleteService) {
		this.services = services;
		this.deleteService = deleteService;
	}

	@Transactional
	public void execute(UUID providerId) {
		services.findOfProvider(providerId).forEach(service -> deleteService.execute(service.id()));
	}

}
