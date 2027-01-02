package com.lookerservice.provider.internal.domain;

import java.util.UUID;

import com.lookerservice.platform.errors.ApiException;
import com.lookerservice.provider.models.HiddenPhoneNumber;

/**
 * The name, short description and photo of a provider or company, cleaned up.
 *
 * @param about can be null
 * @param photoId can be null
 */
public record Introduction(String name, String about, UUID photoId) {

	public Introduction {
		name = name.strip().replaceAll("\\s+", " ");
		about = about == null || about.isBlank() ? null : about.strip();
		if (!Slug.canBeMadeFrom(name)) {
			throw ApiException.invalid("name_invalid", "This name needs at least one letter or number.");
		}
	}

	public boolean hasPhoneNumber() {
		return HiddenPhoneNumber.isIn(name) || about != null && HiddenPhoneNumber.isIn(about);
	}

}
