package com.lookerservice.staff.internal.domain;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.UUID;

/** The password was right. The client sends this ID back with the second factor. */
public record PendingSignIn(UUID signInId, OffsetDateTime expiresAt) {

	public static final Duration LIFETIME = Duration.ofMinutes(5);

}
