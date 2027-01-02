package com.lookerservice.offering.internal.usecase.staff;

import java.util.List;

import org.springframework.stereotype.Component;

import com.lookerservice.offering.internal.persistence.ProviderServiceRepository;
import com.lookerservice.offering.internal.usecase.view.DescribeServices;
import com.lookerservice.offering.models.OfferedService;

/** Services whose description or captions may hold a phone number. Oldest first. */
@Component
public class ListFlagged {

	private final ProviderServiceRepository services;
	private final DescribeServices describeServices;

	public ListFlagged(ProviderServiceRepository services, DescribeServices describeServices) {
		this.services = services;
		this.describeServices = describeServices;
	}

	public List<OfferedService> execute(int page, int size) {
		return describeServices.execute(services.findFlagged(page, size));
	}

}
