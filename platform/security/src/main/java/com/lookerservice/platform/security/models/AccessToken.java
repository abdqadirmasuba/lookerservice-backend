package com.lookerservice.platform.security.models;

import java.time.Instant;

/** The short-lived token sent with each request. */
public record AccessToken(String value, Instant expiresAt) {
}
