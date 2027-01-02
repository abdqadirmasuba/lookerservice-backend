package com.lookerservice.offering.models;

import java.util.List;
import java.util.UUID;

/**
 * A service that a provider sells.
 *
 * @param serviceId the service in the catalog
 * @param description can be null
 */
public record OfferedService(UUID id, UUID providerId, UUID serviceId, String name, String slug, UUID groupId,
		String groupName, String description, Price price, List<PortfolioItem> portfolio, OfferedServiceStatus status) {

	public boolean isVisible() {
		return status == OfferedServiceStatus.VISIBLE;
	}

}
