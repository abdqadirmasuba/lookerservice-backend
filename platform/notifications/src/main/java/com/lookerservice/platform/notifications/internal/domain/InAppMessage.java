package com.lookerservice.platform.notifications.internal.domain;

import java.time.OffsetDateTime;
import java.util.UUID;

public record InAppMessage(UUID id, String template, String title, String body, OffsetDateTime createdAt,
		OffsetDateTime readAt) {
}
