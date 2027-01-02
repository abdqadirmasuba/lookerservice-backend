package com.lookerservice.provider.internal.web;

import java.util.UUID;

import com.lookerservice.provider.models.ProviderDetails;

record PublicBusinessResponse(UUID id, String name, String slug, String about, String photoUrl, String area, String district) {

	static PublicBusinessResponse of(ProviderDetails business) {
		var area = business.location().area();
		return new PublicBusinessResponse(business.id(), business.name(), business.slug(), business.about(),
				business.photoUrl(), area.name(), area.districtName());
	}

}
