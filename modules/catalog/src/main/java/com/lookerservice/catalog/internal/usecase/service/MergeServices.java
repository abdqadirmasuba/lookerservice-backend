package com.lookerservice.catalog.internal.usecase.service;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.catalog.internal.domain.CatalogService;
import com.lookerservice.catalog.internal.domain.Synonym;
import com.lookerservice.catalog.internal.persistence.ServiceRepository;
import com.lookerservice.catalog.internal.persistence.SuggestionRepository;
import com.lookerservice.catalog.internal.persistence.SynonymRepository;
import com.lookerservice.catalog.models.ServiceMerged;
import com.lookerservice.platform.audit.AuditApi;
import com.lookerservice.platform.errors.ApiException;

/** For two services that mean the same. The name and synonyms of the first become synonyms of the second. */
@Component
public class MergeServices {

	private final ServiceRepository services;
	private final SynonymRepository synonyms;
	private final SuggestionRepository suggestions;
	private final AuditApi audit;
	private final ApplicationEventPublisher events;

	public MergeServices(ServiceRepository services, SynonymRepository synonyms, SuggestionRepository suggestions,
			AuditApi audit, ApplicationEventPublisher events) {
		this.services = services;
		this.synonyms = synonyms;
		this.suggestions = suggestions;
		this.audit = audit;
		this.events = events;
	}

	@Transactional
	public void execute(UUID fromId, UUID intoId) {
		if (fromId.equals(intoId)) {
			throw ApiException.invalid("same_service", "Choose two different services.");
		}
		var found = services.lock(List.of(fromId, intoId)).stream()
				.collect(Collectors.toMap(CatalogService::id, service -> service));
		if (found.size() != 2) {
			throw ApiException.notFound("service_not_found", "This service does not exist.");
		}
		if (found.get(fromId).mergedIntoId() != null || !found.get(intoId).active()) {
			throw ApiException.conflict("service_not_active", "One of these services was already merged or retired.");
		}
		synonyms.add(intoId, synonyms.find(fromId));
		synonyms.add(intoId, List.of(new Synonym(found.get(fromId).name(), "en")));
		synonyms.deleteAll(fromId);
		services.merge(fromId, intoId);
		suggestions.moveToService(fromId, intoId);
		audit.record("service.merged", "service", fromId, null, Map.of("into", intoId));
		events.publishEvent(new ServiceMerged(fromId, intoId));
	}

}
