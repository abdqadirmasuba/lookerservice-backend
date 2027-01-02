package com.lookerservice.media.models;

import java.time.Instant;

/** Opens one private file for anyone who has the link, until it expires. Never store it. */
public record PrivateLink(String url, Instant expiresAt) {
}
