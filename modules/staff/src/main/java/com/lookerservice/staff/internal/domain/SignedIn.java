package com.lookerservice.staff.internal.domain;

import java.time.OffsetDateTime;

import com.lookerservice.platform.security.models.AccessToken;
import com.lookerservice.platform.security.models.SecretToken;

/** The tokens the admin portal keeps after sign-in. */
public record SignedIn(AccessToken accessToken, SecretToken refreshToken, OffsetDateTime refreshTokenExpiresAt) {
}
