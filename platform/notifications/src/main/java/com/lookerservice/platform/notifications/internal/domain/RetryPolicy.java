package com.lookerservice.platform.notifications.internal.domain;

import java.time.Duration;

/** A failed message is tried again after 10 s, 40 s, 160 s and 640 s. Then we give up. */
public final class RetryPolicy {

	public static final int MAX_ATTEMPTS = 5;

	private RetryPolicy() {
	}

	public static boolean shouldGiveUp(int attempts) {
		return attempts >= MAX_ATTEMPTS;
	}

	public static Duration waitAfter(int attempts) {
		return Duration.ofSeconds(10L << (2 * (attempts - 1)));
	}

}
