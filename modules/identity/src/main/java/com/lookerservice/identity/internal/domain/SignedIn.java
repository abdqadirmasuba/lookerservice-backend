package com.lookerservice.identity.internal.domain;

import java.time.OffsetDateTime;

import com.lookerservice.platform.security.models.AccessToken;
import com.lookerservice.platform.security.models.SecretToken;

/** The tokens a client keeps after sign-in. */
public record SignedIn(AccessToken accessToken, SecretToken refreshToken, OffsetDateTime refreshTokenExpiresAt) {
}
