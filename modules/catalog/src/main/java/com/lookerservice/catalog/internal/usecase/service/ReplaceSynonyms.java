package com.lookerservice.catalog.internal.usecase.service;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.catalog.internal.domain.Synonym;
import com.lookerservice.catalog.internal.persistence.SynonymRepository;
import com.lookerservice.platform.audit.AuditApi;

@Component
public class ReplaceSynonyms {

	private final LockService lockService;
	private final SynonymRepository synonyms;
	private final AuditApi audit;

	public ReplaceSynonyms(LockService lockService, SynonymRepository synonyms, AuditApi audit) {
		this.lockService = lockService;
		this.synonyms = synonyms;
		this.audit = audit;
	}

	@Transactional
	public List<Synonym> execute(UUID serviceId, List<Synonym> words) {
		lockService.execute(serviceId);
		var before = synonyms.find(serviceId);
		synonyms.deleteAll(serviceId);
		synonyms.add(serviceId, words);
		var after = synonyms.find(serviceId);
		audit.record("service.synonyms_changed", "service", serviceId, before, after);
		return after;
	}

}
