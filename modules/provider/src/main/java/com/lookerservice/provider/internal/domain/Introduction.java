package com.lookerservice.provider.internal.domain;

import java.util.UUID;
import java.util.regex.Pattern;

import com.lookerservice.platform.errors.ApiException;

/**
 * The name, short description and photo of a provider or company, cleaned up.
 *
 * @param about can be null
 * @param photoId can be null
 */
public record Introduction(String name, String about, UUID photoId) {

	/** Nine digits or more, also with spaces, dots, dashes or brackets between them. */
	private static final Pattern PHONE = Pattern.compile("\\d(?:[\\s().-]*\\d){8,}");

	public Introduction {
		name = name.strip().replaceAll("\\s+", " ");
		about = about == null || about.isBlank() ? null : about.strip();
		if (!Slug.canBeMadeFrom(name)) {
			throw ApiException.invalid("name_invalid", "This name needs at least one letter or number.");
		}
	}

	/** Clients sign in to see contacts, so a phone number in the text is something for staff to look at. */
	public boolean hasPhoneNumber() {
		return PHONE.matcher(name).find() || about != null && PHONE.matcher(about).find();
	}

}
