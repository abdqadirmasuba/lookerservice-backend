package com.lookerservice.identity.internal.domain;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.UUID;

/** A code that was sent and can be entered. The user ID is null at sign-up. */
public record OtpChallenge(UUID id, OtpPurpose purpose, Contact contact, UUID userId, String codeHash, int attempts,
		OffsetDateTime expiresAt, OffsetDateTime usedAt) {

	public static final Duration LIFETIME = Duration.ofMinutes(10);

	private static final int MAX_ATTEMPTS = 5;

	public boolean isOpen(OffsetDateTime now) {
		return usedAt == null && attempts < MAX_ATTEMPTS && now.isBefore(expiresAt);
	}

}
