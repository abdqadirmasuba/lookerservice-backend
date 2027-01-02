package com.lookerservice.staff.internal.web;

import java.time.Instant;
import java.time.OffsetDateTime;

import com.lookerservice.staff.internal.domain.SignedIn;

record StaffTokensResponse(String accessToken, Instant accessTokenExpiresAt, String refreshToken,
		OffsetDateTime refreshTokenExpiresAt) {

	static StaffTokensResponse of(SignedIn signedIn) {
		return new StaffTokensResponse(signedIn.accessToken().value(), signedIn.accessToken().expiresAt(),
				signedIn.refreshToken().value(), signedIn.refreshTokenExpiresAt());
	}

}
