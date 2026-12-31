package com.lookerservice.platform.ratelimits.models;

import java.time.Duration;

/** For example {@code new RateLimit("identity.sign-in", 10, Duration.ofMinutes(15))}. */
public record RateLimit(String name, int max, Duration per) {
}
