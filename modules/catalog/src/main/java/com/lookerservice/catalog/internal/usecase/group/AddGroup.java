package com.lookerservice.catalog.internal.usecase.group;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.catalog.internal.domain.ServiceGroup;
import com.lookerservice.catalog.internal.domain.Slug;
import com.lookerservice.catalog.internal.persistence.GroupRepository;
import com.lookerservice.platform.audit.AuditApi;
import com.lookerservice.platform.errors.ApiException;

@Component
public class AddGroup {

	private final GroupRepository groups;
	private final AuditApi audit;

	public AddGroup(GroupRepository groups, AuditApi audit) {
		this.groups = groups;
		this.audit = audit;
	}

	@Transactional
	public ServiceGroup execute(String name, String icon, int sortOrder) {
		if (groups.findIdByName(name.strip()).isPresent()) {
			throw ApiException.conflict("group_exists", "There is already a group with this name.");
		}
		var group = groups.add(name.strip(), Slug.of(name, groups::existsSlug), icon, sortOrder);
		audit.record("service_group.added", "service_group", group.id(), null, group);
		return group;
	}

}
