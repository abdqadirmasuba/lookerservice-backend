package com.lookerservice.platform.audit.internal.domain;

import java.time.OffsetDateTime;
import java.util.UUID;

/** What to search for. Each part is optional. */
public record AuditFilter(UUID actorId, String action, String targetType, String targetId, OffsetDateTime from,
		OffsetDateTime to) {
}
