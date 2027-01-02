package com.lookerservice.offering.internal.usecase.view;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.lookerservice.offering.internal.persistence.ProviderServiceRepository;
import com.lookerservice.offering.models.OfferedService;

/** All services of a provider, in the order they were added. */
@Component
public class FindServices {

	private final ProviderServiceRepository services;
	private final DescribeServices describeServices;

	public FindServices(ProviderServiceRepository services, DescribeServices describeServices) {
		this.services = services;
		this.describeServices = describeServices;
	}

	public List<OfferedService> execute(UUID providerId) {
		return describeServices.execute(services.findOfProvider(providerId));
	}

}
