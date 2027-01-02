package com.lookerservice.catalog.internal.usecase.group;

import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.catalog.internal.domain.ServiceGroup;
import com.lookerservice.catalog.internal.persistence.GroupRepository;
import com.lookerservice.platform.audit.AuditApi;
import com.lookerservice.platform.errors.ApiException;

@Component
public class ChangeGroup {

	private final GroupRepository groups;
	private final AuditApi audit;

	public ChangeGroup(GroupRepository groups, AuditApi audit) {
		this.groups = groups;
		this.audit = audit;
	}

	/** The slug stays the same, so that links keep working. */
	@Transactional
	public ServiceGroup execute(UUID groupId, String name, String icon, int sortOrder) {
		var before = groups.find(groupId)
				.orElseThrow(() -> ApiException.notFound("group_not_found", "This service group does not exist."));
		if (groups.findIdByName(name.strip()).filter(id -> !id.equals(groupId)).isPresent()) {
			throw ApiException.conflict("group_exists", "There is already a group with this name.");
		}
		groups.change(groupId, name.strip(), icon, sortOrder);
		var after = new ServiceGroup(groupId, name.strip(), before.slug(), icon, sortOrder);
		audit.record("service_group.changed", "service_group", groupId, before, after);
		return after;
	}

}
