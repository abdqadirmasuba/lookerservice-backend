package com.lookerservice.catalog.internal.domain;

import java.time.OffsetDateTime;
import java.util.UUID;

/** @param serviceId the service it became or was merged into, or null */
public record Suggestion(UUID id, UUID providerId, String name, SuggestionStatus status, UUID serviceId,
		OffsetDateTime createdAt) {
}
