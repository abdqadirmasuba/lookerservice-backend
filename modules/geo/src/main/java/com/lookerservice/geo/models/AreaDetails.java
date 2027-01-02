package com.lookerservice.geo.models;

import java.util.UUID;

/**
 * @param districtId for a district, its own ID
 * @param active whether people can still choose it; false when its district is switched off
 */
public record AreaDetails(UUID id, AreaLevel level, String name, UUID districtId, String districtName, GeoPoint centre,
		boolean active) {
}
