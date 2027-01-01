package com.lookerservice.identity.internal.domain;

/** The last name is optional, and null when it is left out. */
public record PersonName(String first, String last) {

	public PersonName {
		first = first.strip();
		last = last == null || last.isBlank() ? null : last.strip();
	}

}
