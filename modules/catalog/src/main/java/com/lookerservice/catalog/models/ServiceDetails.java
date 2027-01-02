package com.lookerservice.catalog.models;

import java.util.UUID;

/**
 * @param permitRequired whether a provider must show a trade permit
 * @param active whether providers can still choose it
 * @param mergedIntoId the service that replaced this one, or null
 */
public record ServiceDetails(UUID id, String name, String slug, UUID groupId, String groupName, boolean permitRequired,
		boolean active, UUID mergedIntoId) {
}
