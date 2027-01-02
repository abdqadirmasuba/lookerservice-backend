package com.lookerservice.geo.internal.web;

import java.util.UUID;

import com.lookerservice.geo.internal.domain.Area;

record AreaResponse(UUID id, String name, double latitude, double longitude, boolean active) {

	static AreaResponse of(Area area) {
		return new AreaResponse(area.id(), area.name(), area.centre().latitude(), area.centre().longitude(),
				area.active());
	}

}
