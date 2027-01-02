package com.lookerservice.geo.models;

/** A point on the map, in degrees. */
public record GeoPoint(double latitude, double longitude) {

	private static final double EARTH_RADIUS_KM = 6371;

	/** Distance in a straight line. */
	public double distanceKm(GeoPoint other) {
		var latitudes = Math.toRadians(other.latitude - latitude) / 2;
		var longitudes = Math.toRadians(other.longitude - longitude) / 2;
		var a = Math.pow(Math.sin(latitudes), 2) + Math.cos(Math.toRadians(latitude))
				* Math.cos(Math.toRadians(other.latitude)) * Math.pow(Math.sin(longitudes), 2);
		return 2 * EARTH_RADIUS_KM * Math.asin(Math.min(1, Math.sqrt(a)));
	}

}
