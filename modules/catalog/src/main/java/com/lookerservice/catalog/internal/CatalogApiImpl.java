package com.lookerservice.catalog.internal;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.lookerservice.catalog.CatalogApi;
import com.lookerservice.catalog.internal.usecase.service.FindServices;
import com.lookerservice.catalog.internal.usecase.suggestion.SuggestService;
import com.lookerservice.catalog.models.ServiceDetails;

@Component
class CatalogApiImpl implements CatalogApi {

	private final FindServices findServices;
	private final SuggestService suggestService;

	CatalogApiImpl(FindServices findServices, SuggestService suggestService) {
		this.findServices = findServices;
		this.suggestService = suggestService;
	}

	@Override
	public Optional<ServiceDetails> findService(UUID serviceId) {
		return findServices.execute(List.of(serviceId)).stream().findFirst();
	}

	@Override
	public List<ServiceDetails> findServices(Collection<UUID> serviceIds) {
		return findServices.execute(serviceIds);
	}

	@Override
	public UUID suggestService(UUID providerId, String name) {
		return suggestService.execute(providerId, name);
	}

}
