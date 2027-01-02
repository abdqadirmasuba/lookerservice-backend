package com.lookerservice.provider.internal.domain;

import java.util.UUID;

import com.lookerservice.geo.models.GeoPoint;

/** Where a provider is. The address and pin can be null. */
public record Place(UUID areaId, String address, GeoPoint pin) {

	public Place {
		address = address == null || address.isBlank() ? null : address.strip();
	}

}
