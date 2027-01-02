package com.lookerservice.provider.internal.persistence;

import static com.lookerservice.provider.internal.persistence.db.Tables.REQUESTED_CHANGE;

import java.util.Optional;
import java.util.UUID;

import org.jooq.Condition;
import org.jooq.DSLContext;
import org.springframework.stereotype.Repository;

import com.lookerservice.membership.models.ProfileRef;
import com.lookerservice.provider.models.RequestedChange;

@Repository
public class RequestedChangeRepository {

	private final DSLContext db;

	public RequestedChangeRepository(DSLContext db) {
		this.db = db;
	}

	public Optional<RequestedChange> find(ProfileRef profile) {
		return db.selectFrom(REQUESTED_CHANGE).where(of(profile))
				.fetchOptional(row -> new RequestedChange(row.getId(), row.getName(), row.getLegalName(), row.getAreaId(),
						row.getAddress(), LocationRepository.toPoint(row.getLatitude(), row.getLongitude())));
	}

	/** Replaces the earlier request, if there is one. */
	public void save(ProfileRef profile, RequestedChange change) {
		delete(profile);
		db.insertInto(REQUESTED_CHANGE)
				.set(REQUESTED_CHANGE.ID, change.id())
				.set(REQUESTED_CHANGE.PROFILE_TYPE, profile.type().name())
				.set(REQUESTED_CHANGE.PROFILE_ID, profile.id())
				.set(REQUESTED_CHANGE.NAME, change.name())
				.set(REQUESTED_CHANGE.LEGAL_NAME, change.legalName())
				.set(REQUESTED_CHANGE.AREA_ID, change.areaId())
				.set(REQUESTED_CHANGE.ADDRESS, change.address())
				.set(REQUESTED_CHANGE.LATITUDE, change.pin() == null ? null : change.pin().latitude())
				.set(REQUESTED_CHANGE.LONGITUDE, change.pin() == null ? null : change.pin().longitude())
				.execute();
	}

	/** @return false when there was none */
	public boolean delete(ProfileRef profile) {
		return db.deleteFrom(REQUESTED_CHANGE).where(of(profile)).execute() == 1;
	}

	private static Condition of(ProfileRef profile) {
		return REQUESTED_CHANGE.PROFILE_TYPE.eq(profile.type().name()).and(REQUESTED_CHANGE.PROFILE_ID.eq(profile.id()));
	}

}
