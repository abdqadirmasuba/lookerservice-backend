package com.lookerservice.catalog.internal.web;

import java.util.List;
import java.util.UUID;

import com.lookerservice.catalog.internal.domain.GroupWithServices;

record CatalogGroupResponse(UUID id, String name, String slug, String icon, List<CatalogServiceResponse> services) {

	static CatalogGroupResponse of(GroupWithServices found) {
		return new CatalogGroupResponse(found.group().id(), found.group().name(), found.group().slug(),
				found.group().icon(), found.services().stream().map(CatalogServiceResponse::of).toList());
	}

}
