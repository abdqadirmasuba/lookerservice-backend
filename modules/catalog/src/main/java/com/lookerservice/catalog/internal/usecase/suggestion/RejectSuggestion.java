package com.lookerservice.catalog.internal.usecase.suggestion;

import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.catalog.internal.domain.SuggestionStatus;
import com.lookerservice.catalog.internal.persistence.SuggestionRepository;
import com.lookerservice.platform.audit.AuditApi;

@Component
public class RejectSuggestion {

	private final LockPendingSuggestion lockPendingSuggestion;
	private final SuggestionRepository suggestions;
	private final AuditApi audit;

	public RejectSuggestion(LockPendingSuggestion lockPendingSuggestion, SuggestionRepository suggestions,
			AuditApi audit) {
		this.lockPendingSuggestion = lockPendingSuggestion;
		this.suggestions = suggestions;
		this.audit = audit;
	}

	@Transactional
	public void execute(UUID suggestionId) {
		lockPendingSuggestion.execute(suggestionId);
		suggestions.decide(suggestionId, SuggestionStatus.REJECTED, null);
		audit.record("suggestion.rejected", "service_suggestion", suggestionId, null, null);
	}

}
