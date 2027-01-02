package com.lookerservice.geo.internal.web;

import java.util.List;
import java.util.UUID;

import com.lookerservice.geo.internal.domain.District;

record DistrictResponse(UUID id, String name, double latitude, double longitude, boolean active,
		List<AreaResponse> areas) {

	static DistrictResponse of(District district) {
		var self = AreaResponse.of(district.district());
		return new DistrictResponse(self.id(), self.name(), self.latitude(), self.longitude(), self.active(),
				district.areas().stream().map(AreaResponse::of).toList());
	}

}
