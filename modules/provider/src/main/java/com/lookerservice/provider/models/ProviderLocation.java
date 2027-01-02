package com.lookerservice.provider.models;

import com.lookerservice.geo.models.AreaDetails;
import com.lookerservice.geo.models.GeoPoint;

/**
 * @param address null when they gave none
 * @param pin null when they gave none; use the centre of the area then
 * @param travelRadiusKm how far they travel for work; 0 when clients come to them
 */
public record ProviderLocation(AreaDetails area, String address, GeoPoint pin, int travelRadiusKm) {
}
