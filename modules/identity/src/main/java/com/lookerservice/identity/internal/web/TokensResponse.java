package com.lookerservice.identity.internal.web;

import java.time.Instant;
import java.time.OffsetDateTime;

import com.lookerservice.identity.internal.domain.SignedIn;

record TokensResponse(String accessToken, Instant accessTokenExpiresAt, String refreshToken,
		OffsetDateTime refreshTokenExpiresAt) {

	static TokensResponse of(SignedIn signedIn) {
		return new TokensResponse(signedIn.accessToken().value(), signedIn.accessToken().expiresAt(),
				signedIn.refreshToken().value(), signedIn.refreshTokenExpiresAt());
	}

}
