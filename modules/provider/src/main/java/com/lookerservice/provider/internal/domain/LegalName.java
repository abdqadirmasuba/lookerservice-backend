package com.lookerservice.provider.internal.domain;

public final class LegalName {

	private LegalName() {
	}

	/** An empty name becomes null. */
	public static String clean(String name) {
		return name == null || name.isBlank() ? null : name.strip().replaceAll("\\s+", " ");
	}

}
