package com.lookerservice.catalog.internal.domain;

import java.util.UUID;

/** @param mergedIntoId the service that replaced this one, or null */
public record CatalogService(UUID id, UUID groupId, String name, String slug, boolean permitRequired, boolean active,
		UUID mergedIntoId) {
}
