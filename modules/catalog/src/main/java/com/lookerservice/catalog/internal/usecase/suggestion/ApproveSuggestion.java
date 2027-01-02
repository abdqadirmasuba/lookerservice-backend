package com.lookerservice.catalog.internal.usecase.suggestion;

import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.catalog.internal.domain.CatalogService;
import com.lookerservice.catalog.internal.domain.SuggestionStatus;
import com.lookerservice.catalog.internal.persistence.SuggestionRepository;
import com.lookerservice.catalog.internal.usecase.service.AddService;
import com.lookerservice.platform.audit.AuditApi;

@Component
public class ApproveSuggestion {

	private final LockPendingSuggestion lockPendingSuggestion;
	private final AddService addService;
	private final SuggestionRepository suggestions;
	private final AuditApi audit;

	public ApproveSuggestion(LockPendingSuggestion lockPendingSuggestion, AddService addService,
			SuggestionRepository suggestions, AuditApi audit) {
		this.lockPendingSuggestion = lockPendingSuggestion;
		this.addService = addService;
		this.suggestions = suggestions;
		this.audit = audit;
	}

	/** Adds the service. Staff choose its group, and can improve the name. */
	@Transactional
	public CatalogService execute(UUID suggestionId, UUID groupId, String name, boolean permitRequired) {
		lockPendingSuggestion.execute(suggestionId);
		var service = addService.execute(groupId, name, permitRequired);
		suggestions.decide(suggestionId, SuggestionStatus.APPROVED, service.id());
		audit.record("suggestion.approved", "service_suggestion", suggestionId, null, Map.of("service", service.id()));
		return service;
	}

}
