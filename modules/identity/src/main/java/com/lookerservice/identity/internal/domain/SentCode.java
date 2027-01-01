package com.lookerservice.identity.internal.domain;

import java.time.OffsetDateTime;
import java.util.UUID;

/** What the client needs to enter the code. It looks the same whether or not a code was really sent. */
public record SentCode(UUID challengeId, OffsetDateTime expiresAt) {

	/** Used when no code is sent, so that nobody can find out who has an account. */
	public static SentCode pretend() {
		return new SentCode(UUID.randomUUID(), OffsetDateTime.now().plus(OtpChallenge.LIFETIME));
	}

}
