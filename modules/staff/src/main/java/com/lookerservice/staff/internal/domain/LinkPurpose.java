package com.lookerservice.staff.internal.domain;

import java.time.Duration;

public enum LinkPurpose {

	INVITATION(Duration.ofDays(3), "invitation"),
	RESET_PASSWORD(Duration.ofMinutes(30), "reset-password");

	private final Duration lifetime;
	private final String page;

	LinkPurpose(Duration lifetime, String page) {
		this.lifetime = lifetime;
		this.page = page;
	}

	public Duration lifetime() {
		return lifetime;
	}

	/** The page of the admin portal that the link opens. */
	public String page() {
		return page;
	}

}
