package com.lookerservice.platform.audit.internal.domain;

import java.time.OffsetDateTime;
import java.util.UUID;

import tools.jackson.databind.JsonNode;

public record AuditEntry(UUID id, ActorKind actorKind, UUID actorId, String action, String targetType, String targetId,
		JsonNode before, JsonNode after, String ip, OffsetDateTime createdAt) {
}
