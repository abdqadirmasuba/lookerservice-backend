package com.lookerservice.offering.internal.usecase.view;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.lookerservice.offering.internal.persistence.ProviderServiceRepository;
import com.lookerservice.offering.models.OfferedService;

@Component
public class FindService {

	private final ProviderServiceRepository services;
	private final DescribeServices describeServices;

	public FindService(ProviderServiceRepository services, DescribeServices describeServices) {
		this.services = services;
		this.describeServices = describeServices;
	}

	public Optional<OfferedService> execute(UUID offeredServiceId) {
		return services.find(offeredServiceId).map(saved -> describeServices.execute(List.of(saved)).getFirst());
	}

}
