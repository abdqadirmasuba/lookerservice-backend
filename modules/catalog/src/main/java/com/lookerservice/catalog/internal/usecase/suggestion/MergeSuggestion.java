package com.lookerservice.catalog.internal.usecase.suggestion;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.catalog.internal.domain.SuggestionStatus;
import com.lookerservice.catalog.internal.domain.Synonym;
import com.lookerservice.catalog.internal.persistence.SuggestionRepository;
import com.lookerservice.catalog.internal.persistence.SynonymRepository;
import com.lookerservice.catalog.internal.usecase.service.LockService;
import com.lookerservice.platform.audit.AuditApi;
import com.lookerservice.platform.errors.ApiException;

@Component
public class MergeSuggestion {

	private final LockPendingSuggestion lockPendingSuggestion;
	private final LockService lockService;
	private final SynonymRepository synonyms;
	private final SuggestionRepository suggestions;
	private final AuditApi audit;

	public MergeSuggestion(LockPendingSuggestion lockPendingSuggestion, LockService lockService,
			SynonymRepository synonyms, SuggestionRepository suggestions, AuditApi audit) {
		this.lockPendingSuggestion = lockPendingSuggestion;
		this.lockService = lockService;
		this.synonyms = synonyms;
		this.suggestions = suggestions;
		this.audit = audit;
	}

	/** For something the list already has under another name. The suggested name becomes a synonym. */
	@Transactional
	public void execute(UUID suggestionId, UUID serviceId) {
		var suggestion = lockPendingSuggestion.execute(suggestionId);
		var service = lockService.execute(serviceId);
		if (!service.active()) {
			throw ApiException.conflict("service_not_active", "This service was merged or retired.");
		}
		if (!suggestion.name().equalsIgnoreCase(service.name())) {
			synonyms.add(serviceId, List.of(new Synonym(suggestion.name(), "en")));
		}
		suggestions.decide(suggestionId, SuggestionStatus.MERGED, serviceId);
		audit.record("suggestion.merged", "service_suggestion", suggestionId, null, Map.of("service", serviceId));
	}

}
