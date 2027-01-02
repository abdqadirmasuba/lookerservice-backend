package com.lookerservice.catalog.internal.usecase.suggestion;

import java.util.List;

import org.springframework.stereotype.Component;

import com.lookerservice.catalog.internal.domain.Suggestion;
import com.lookerservice.catalog.internal.domain.SuggestionStatus;
import com.lookerservice.catalog.internal.persistence.SuggestionRepository;

@Component
public class ListSuggestions {

	private final SuggestionRepository suggestions;

	public ListSuggestions(SuggestionRepository suggestions) {
		this.suggestions = suggestions;
	}

	public List<Suggestion> execute(SuggestionStatus status, int page, int size) {
		return suggestions.find(status, page, size);
	}

}
