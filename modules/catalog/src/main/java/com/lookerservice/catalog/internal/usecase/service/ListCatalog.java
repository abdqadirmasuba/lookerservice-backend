package com.lookerservice.catalog.internal.usecase.service;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.catalog.internal.domain.GroupWithServices;
import com.lookerservice.catalog.internal.domain.ServiceWithSynonyms;
import com.lookerservice.catalog.internal.persistence.GroupRepository;
import com.lookerservice.catalog.internal.persistence.ServiceRepository;
import com.lookerservice.catalog.internal.persistence.SynonymRepository;

@Component
public class ListCatalog {

	private final GroupRepository groups;
	private final ServiceRepository services;
	private final SynonymRepository synonyms;

	public ListCatalog(GroupRepository groups, ServiceRepository services, SynonymRepository synonyms) {
		this.groups = groups;
		this.services = services;
		this.synonyms = synonyms;
	}

	/** @param includeInactive only staff see services that are retired or merged */
	@Transactional(readOnly = true)
	public List<GroupWithServices> execute(boolean includeInactive) {
		var words = synonyms.findAll();
		var byGroup = services.findAll().stream().filter(service -> includeInactive || service.active())
				.map(service -> new ServiceWithSynonyms(service, words.getOrDefault(service.id(), List.of())))
				.collect(Collectors.groupingBy(found -> found.service().groupId()));
		return groups.findAll().stream()
				.map(group -> new GroupWithServices(group, byGroup.getOrDefault(group.id(), List.of())))
				.filter(group -> includeInactive || !group.services().isEmpty())
				.toList();
	}

}
