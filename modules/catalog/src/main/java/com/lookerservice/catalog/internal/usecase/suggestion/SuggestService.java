package com.lookerservice.catalog.internal.usecase.suggestion;

import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.catalog.internal.persistence.SuggestionRepository;
import com.lookerservice.platform.errors.ApiException;

@Component
public class SuggestService {

	private static final int MAX_LENGTH = 100;

	private final SuggestionRepository suggestions;

	public SuggestService(SuggestionRepository suggestions) {
		this.suggestions = suggestions;
	}

	/** Suggesting the same again while it waits changes nothing. */
	@Transactional
	public UUID execute(UUID providerId, String name) {
		var wanted = name.strip();
		if (wanted.isEmpty() || wanted.length() > MAX_LENGTH) {
			throw ApiException.invalid("name_invalid", "Use between 1 and 100 characters for the service.");
		}
		return suggestions.findPending(providerId, wanted).orElseGet(() -> suggestions.add(providerId, wanted));
	}

}
