package com.lookerservice.media.internal.domain;

import java.time.Duration;

import com.lookerservice.platform.ratelimits.models.RateLimit;

/** How often one person can upload. */
public final class MediaLimits {

	/** Each time up to ten files. */
	public static final RateLimit UPLOADS = new RateLimit("media.upload", 100, Duration.ofHours(1));
	/** Checking a file is the expensive part. This leaves room to try again after a bad connection. */
	public static final RateLimit CHECKS = new RateLimit("media.check", 200, Duration.ofHours(1));

	private MediaLimits() {
	}

}
