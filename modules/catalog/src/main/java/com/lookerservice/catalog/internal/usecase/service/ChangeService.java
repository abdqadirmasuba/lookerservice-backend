package com.lookerservice.catalog.internal.usecase.service;

import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.catalog.internal.domain.CatalogService;
import com.lookerservice.catalog.internal.persistence.GroupRepository;
import com.lookerservice.catalog.internal.persistence.ServiceRepository;
import com.lookerservice.platform.audit.AuditApi;
import com.lookerservice.platform.errors.ApiException;

@Component
public class ChangeService {

	private final LockService lockService;
	private final GroupRepository groups;
	private final ServiceRepository services;
	private final AuditApi audit;

	public ChangeService(LockService lockService, GroupRepository groups, ServiceRepository services, AuditApi audit) {
		this.lockService = lockService;
		this.groups = groups;
		this.services = services;
		this.audit = audit;
	}

	/** The slug stays the same, so that links keep working. */
	@Transactional
	public CatalogService execute(UUID serviceId, UUID groupId, String name, boolean permitRequired) {
		var before = lockService.execute(serviceId);
		if (groups.find(groupId).isEmpty()) {
			throw ApiException.invalid("group_not_found", "This service group does not exist.");
		}
		if (services.findIdByName(groupId, name.strip()).filter(id -> !id.equals(serviceId)).isPresent()) {
			throw ApiException.conflict("service_exists", "This group already has a service with this name.");
		}
		services.change(serviceId, groupId, name.strip(), permitRequired);
		var after = new CatalogService(serviceId, groupId, name.strip(), before.slug(), permitRequired, before.active(),
				before.mergedIntoId());
		audit.record("service.changed", "service", serviceId, before, after);
		return after;
	}

}
