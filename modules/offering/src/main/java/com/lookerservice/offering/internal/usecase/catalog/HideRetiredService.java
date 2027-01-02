package com.lookerservice.offering.internal.usecase.catalog;

import java.util.UUID;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.offering.internal.persistence.ProviderServiceRepository;
import com.lookerservice.offering.models.ServicesChanged;

/** Nothing is deleted, so everything is back when staff restore the service. */
@Component
public class HideRetiredService {

	private final ProviderServiceRepository services;
	private final ApplicationEventPublisher events;

	public HideRetiredService(ProviderServiceRepository services, ApplicationEventPublisher events) {
		this.services = services;
		this.events = events;
	}

	@Transactional
	public void execute(UUID serviceId) {
		services.findProvidersOf(serviceId).forEach(providerId -> events.publishEvent(new ServicesChanged(providerId)));
	}

}
