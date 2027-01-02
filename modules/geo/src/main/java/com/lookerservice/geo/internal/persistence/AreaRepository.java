package com.lookerservice.geo.internal.persistence;

import static com.lookerservice.geo.internal.persistence.db.Tables.AREA;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.jooq.DSLContext;
import org.springframework.stereotype.Repository;

import com.lookerservice.geo.internal.domain.Area;
import com.lookerservice.geo.internal.persistence.db.tables.records.AreaRecord;
import com.lookerservice.geo.models.AreaLevel;
import com.lookerservice.geo.models.GeoPoint;

@Repository
public class AreaRepository {

	private final DSLContext db;

	public AreaRepository(DSLContext db) {
		this.db = db;
	}

	public Optional<Area> find(UUID id) {
		return db.selectFrom(AREA).where(AREA.ID.eq(id)).fetchOptional(AreaRepository::toArea);
	}

	public List<Area> findAll() {
		return db.selectFrom(AREA).orderBy(AREA.NAME, AREA.ID).fetch(AreaRepository::toArea);
	}

	/** @param parentId null to look among the districts */
	public Optional<UUID> findIdByName(UUID parentId, String name) {
		return db.select(AREA.ID).from(AREA)
				.where(AREA.PARENT_ID.isNotDistinctFrom(parentId), AREA.NAME.equalIgnoreCase(name))
				.fetchOptional(AREA.ID);
	}

	public Area add(UUID parentId, AreaLevel level, String name, GeoPoint centre) {
		return toArea(db.insertInto(AREA)
				.set(AREA.PARENT_ID, parentId)
				.set(AREA.LEVEL, level.name())
				.set(AREA.NAME, name)
				.set(AREA.CENTRE_LAT, centre.latitude())
				.set(AREA.CENTRE_LNG, centre.longitude())
				.set(AREA.ACTIVE, true)
				.returning().fetchSingle());
	}

	public void change(UUID id, String name, GeoPoint centre, boolean active) {
		db.update(AREA)
				.set(AREA.NAME, name)
				.set(AREA.CENTRE_LAT, centre.latitude())
				.set(AREA.CENTRE_LNG, centre.longitude())
				.set(AREA.ACTIVE, active)
				.set(AREA.UPDATED_AT, OffsetDateTime.now())
				.where(AREA.ID.eq(id)).execute();
	}

	private static Area toArea(AreaRecord row) {
		return new Area(row.getId(), row.getParentId(), AreaLevel.valueOf(row.getLevel()), row.getName(),
				new GeoPoint(row.getCentreLat(), row.getCentreLng()), row.getActive());
	}

}
