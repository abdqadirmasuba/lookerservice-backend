package com.lookerservice.provider.models;

import java.util.UUID;

import com.lookerservice.geo.models.GeoPoint;

/**
 * What the owner wants to change about something that is already approved. Null means no change. When there is an
 * area, the address and pin belong to it, and a null address or pin means that there is none.
 *
 * @param id changes each time the owner asks for something else
 * @param name the name of a provider, or the brand name of a company
 */
public record RequestedChange(UUID id, String name, String legalName, UUID areaId, String address, GeoPoint pin) {
}
