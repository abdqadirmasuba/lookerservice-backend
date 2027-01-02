package com.lookerservice.offering.internal.usecase.view;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.lookerservice.offering.internal.domain.OfferingErrors;
import com.lookerservice.offering.models.OfferedService;
import com.lookerservice.provider.ProviderApi;
import com.lookerservice.provider.models.ProviderDetails;

/** What clients see of a listed provider. */
@Component
public class ShowPublicServices {

	private final ProviderApi providers;
	private final FindServices findServices;

	public ShowPublicServices(ProviderApi providers, FindServices findServices) {
		this.providers = providers;
		this.findServices = findServices;
	}

	public List<OfferedService> execute(UUID providerId) {
		if (!providers.findProvider(providerId).map(ProviderDetails::isListed).orElse(false)) {
			throw OfferingErrors.providerNotFound();
		}
		return findServices.execute(providerId).stream().filter(OfferedService::isVisible).toList();
	}

}
