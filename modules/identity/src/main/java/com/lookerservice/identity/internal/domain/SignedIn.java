package com.lookerservice.identity.internal.domain;

import java.time.OffsetDateTime;

import com.lookerservice.platform.security.models.AccessToken;

/** The tokens a client keeps after sign-in. */
public record SignedIn(AccessToken accessToken, RefreshToken refreshToken, OffsetDateTime refreshTokenExpiresAt) {
}
