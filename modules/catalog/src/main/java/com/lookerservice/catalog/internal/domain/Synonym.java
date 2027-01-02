package com.lookerservice.catalog.internal.domain;

import java.util.Locale;

/**
 * Another word for a service.
 *
 * @param language a code such as {@code en} or {@code lg}
 */
public record Synonym(String term, String language) {

	public Synonym {
		term = term.strip().toLowerCase(Locale.ROOT);
	}

}
