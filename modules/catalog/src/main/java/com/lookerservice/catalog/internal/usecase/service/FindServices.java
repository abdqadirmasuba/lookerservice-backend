package com.lookerservice.catalog.internal.usecase.service;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.lookerservice.catalog.internal.domain.ServiceGroup;
import com.lookerservice.catalog.internal.persistence.GroupRepository;
import com.lookerservice.catalog.internal.persistence.ServiceRepository;
import com.lookerservice.catalog.models.ServiceDetails;

@Component
public class FindServices {

	private final ServiceRepository services;
	private final GroupRepository groups;

	public FindServices(ServiceRepository services, GroupRepository groups) {
		this.services = services;
		this.groups = groups;
	}

	public List<ServiceDetails> execute(Collection<UUID> serviceIds) {
		var groupNames = groups.findAll().stream().collect(Collectors.toMap(ServiceGroup::id, ServiceGroup::name));
		return services.find(serviceIds).stream()
				.map(service -> new ServiceDetails(service.id(), service.name(), service.slug(), service.groupId(),
						groupNames.get(service.groupId()), service.permitRequired(), service.active(),
						service.mergedIntoId()))
				.toList();
	}

}
