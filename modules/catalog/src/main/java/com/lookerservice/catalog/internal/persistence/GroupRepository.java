package com.lookerservice.catalog.internal.persistence;

import static com.lookerservice.catalog.internal.persistence.db.Tables.SERVICE_GROUP;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.jooq.DSLContext;
import org.springframework.stereotype.Repository;

import com.lookerservice.catalog.internal.domain.ServiceGroup;
import com.lookerservice.catalog.internal.persistence.db.tables.records.ServiceGroupRecord;

@Repository
public class GroupRepository {

	private final DSLContext db;

	public GroupRepository(DSLContext db) {
		this.db = db;
	}

	public List<ServiceGroup> findAll() {
		return db.selectFrom(SERVICE_GROUP).orderBy(SERVICE_GROUP.SORT_ORDER, SERVICE_GROUP.NAME)
				.fetch(GroupRepository::toGroup);
	}

	public Optional<ServiceGroup> find(UUID id) {
		return db.selectFrom(SERVICE_GROUP).where(SERVICE_GROUP.ID.eq(id)).fetchOptional(GroupRepository::toGroup);
	}

	public Optional<UUID> findIdByName(String name) {
		return db.select(SERVICE_GROUP.ID).from(SERVICE_GROUP).where(SERVICE_GROUP.NAME.equalIgnoreCase(name))
				.fetchOptional(SERVICE_GROUP.ID);
	}

	public boolean existsSlug(String slug) {
		return db.fetchExists(SERVICE_GROUP, SERVICE_GROUP.SLUG.eq(slug));
	}

	public ServiceGroup add(String name, String slug, String icon, int sortOrder) {
		return toGroup(db.insertInto(SERVICE_GROUP)
				.set(SERVICE_GROUP.NAME, name)
				.set(SERVICE_GROUP.SLUG, slug)
				.set(SERVICE_GROUP.ICON, icon)
				.set(SERVICE_GROUP.SORT_ORDER, sortOrder)
				.returning().fetchSingle());
	}

	public void change(UUID id, String name, String icon, int sortOrder) {
		db.update(SERVICE_GROUP)
				.set(SERVICE_GROUP.NAME, name)
				.set(SERVICE_GROUP.ICON, icon)
				.set(SERVICE_GROUP.SORT_ORDER, sortOrder)
				.set(SERVICE_GROUP.UPDATED_AT, OffsetDateTime.now())
				.where(SERVICE_GROUP.ID.eq(id)).execute();
	}

	private static ServiceGroup toGroup(ServiceGroupRecord row) {
		return new ServiceGroup(row.getId(), row.getName(), row.getSlug(), row.getIcon(), row.getSortOrder());
	}

}
