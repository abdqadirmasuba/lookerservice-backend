package com.lookerservice.staff.internal.domain;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.UUID;

import com.lookerservice.platform.security.models.SecretToken;

public record Session(UUID id, UUID staffId, String refreshTokenHash, OffsetDateTime refreshedAt,
		OffsetDateTime expiresAt, OffsetDateTime revokedAt) {

	/** On a weak connection the portal may not receive its new token, and tries once more with the old one. */
	private static final Duration RETRY_TIME = Duration.ofMinutes(1);

	public boolean isOpen(OffsetDateTime now) {
		return revokedAt == null && now.isBefore(expiresAt);
	}

	/** An older token used later than a quick retry means that someone may have copied it. */
	public boolean isReplayed(SecretToken token, OffsetDateTime now) {
		return !refreshTokenHash.equals(token.hash()) && now.isAfter(refreshedAt.plus(RETRY_TIME));
	}

}
