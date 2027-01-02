package com.lookerservice.catalog.internal.usecase.service;

import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.catalog.internal.domain.CatalogService;
import com.lookerservice.catalog.internal.domain.Slug;
import com.lookerservice.catalog.internal.persistence.GroupRepository;
import com.lookerservice.catalog.internal.persistence.ServiceRepository;
import com.lookerservice.platform.audit.AuditApi;
import com.lookerservice.platform.errors.ApiException;

@Component
public class AddService {

	private final GroupRepository groups;
	private final ServiceRepository services;
	private final AuditApi audit;

	public AddService(GroupRepository groups, ServiceRepository services, AuditApi audit) {
		this.groups = groups;
		this.services = services;
		this.audit = audit;
	}

	@Transactional
	public CatalogService execute(UUID groupId, String name, boolean permitRequired) {
		if (groups.find(groupId).isEmpty()) {
			throw ApiException.invalid("group_not_found", "This service group does not exist.");
		}
		if (services.findIdByName(groupId, name.strip()).isPresent()) {
			throw ApiException.conflict("service_exists", "This group already has a service with this name.");
		}
		var service = services.add(groupId, name.strip(), Slug.of(name, services::existsSlug), permitRequired);
		audit.record("service.added", "service", service.id(), null, service);
		return service;
	}

}
