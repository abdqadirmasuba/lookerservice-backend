package com.lookerservice.catalog.internal.usecase.suggestion;

import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.catalog.internal.domain.Suggestion;
import com.lookerservice.catalog.internal.domain.SuggestionStatus;
import com.lookerservice.catalog.internal.persistence.SuggestionRepository;
import com.lookerservice.platform.errors.ApiException;

@Component
public class LockPendingSuggestion {

	private final SuggestionRepository suggestions;

	public LockPendingSuggestion(SuggestionRepository suggestions) {
		this.suggestions = suggestions;
	}

	@Transactional(propagation = Propagation.MANDATORY)
	public Suggestion execute(UUID suggestionId) {
		var suggestion = suggestions.lock(suggestionId)
				.orElseThrow(() -> ApiException.notFound("suggestion_not_found", "This suggestion does not exist."));
		if (suggestion.status() != SuggestionStatus.PENDING) {
			throw ApiException.conflict("already_decided", "Someone already decided about this suggestion.");
		}
		return suggestion;
	}

}
