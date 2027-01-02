package com.lookerservice.offering.internal.usecase.service;

import java.util.UUID;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.offering.models.PermitNeeded;
import com.lookerservice.provider.ProviderApi;
import com.lookerservice.provider.models.ListingStatus;

/** Before its first approval, staff look at all services of a provider anyway. After that, only at the new one. */
@Component
public class AskForPermit {

	private final ProviderApi providers;
	private final ApplicationEventPublisher events;

	public AskForPermit(ProviderApi providers, ApplicationEventPublisher events) {
		this.providers = providers;
		this.events = events;
	}

	@Transactional(propagation = Propagation.MANDATORY)
	public void execute(UUID providerId, UUID offeredServiceId) {
		var status = providers.findProvider(providerId).orElseThrow().status();
		if (status == ListingStatus.LISTED || status == ListingStatus.HIDDEN) {
			events.publishEvent(new PermitNeeded(providerId, offeredServiceId));
		}
	}

}
