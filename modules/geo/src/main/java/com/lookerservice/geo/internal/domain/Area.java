package com.lookerservice.geo.internal.domain;

import java.util.UUID;

import com.lookerservice.geo.models.AreaLevel;
import com.lookerservice.geo.models.GeoPoint;

/** @param parentId the district of an area; null for a district itself */
public record Area(UUID id, UUID parentId, AreaLevel level, String name, GeoPoint centre, boolean active) {
}
