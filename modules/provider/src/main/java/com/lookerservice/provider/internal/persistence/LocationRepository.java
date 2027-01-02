package com.lookerservice.provider.internal.persistence;

import static com.lookerservice.provider.internal.persistence.db.Tables.LOCATION;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.jooq.DSLContext;
import org.springframework.stereotype.Repository;

import com.lookerservice.geo.models.GeoPoint;
import com.lookerservice.provider.internal.domain.Place;
import com.lookerservice.provider.internal.domain.SavedLocation;

@Repository
public class LocationRepository {

	private final DSLContext db;

	public LocationRepository(DSLContext db) {
		this.db = db;
	}

	/** Leaves out providers without one. */
	public Map<UUID, SavedLocation> find(Collection<UUID> providerIds) {
		return db.selectFrom(LOCATION).where(LOCATION.PROVIDER_ID.in(providerIds))
				.fetchMap(LOCATION.PROVIDER_ID, row -> new SavedLocation(
						new Place(row.getAreaId(), row.getAddress(), toPoint(row.getLatitude(), row.getLongitude())),
						row.getTravelRadiusKm()));
	}

	public Optional<SavedLocation> find(UUID providerId) {
		return Optional.ofNullable(find(List.of(providerId)).get(providerId));
	}

	public void save(UUID providerId, SavedLocation location) {
		var place = location.place();
		var row = db.newRecord(LOCATION);
		row.setAreaId(place.areaId());
		row.setAddress(place.address());
		row.setLatitude(place.pin() == null ? null : place.pin().latitude());
		row.setLongitude(place.pin() == null ? null : place.pin().longitude());
		row.setTravelRadiusKm(location.travelRadiusKm());
		row.setUpdatedAt(OffsetDateTime.now());
		db.insertInto(LOCATION).set(LOCATION.PROVIDER_ID, providerId).set(row)
				.onConflict(LOCATION.PROVIDER_ID).doUpdate().set(row).execute();
	}

	public void delete(UUID providerId) {
		db.deleteFrom(LOCATION).where(LOCATION.PROVIDER_ID.eq(providerId)).execute();
	}

	static GeoPoint toPoint(Double latitude, Double longitude) {
		return latitude == null ? null : new GeoPoint(latitude, longitude);
	}

}
