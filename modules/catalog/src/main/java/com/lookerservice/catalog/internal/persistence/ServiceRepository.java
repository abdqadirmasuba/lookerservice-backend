package com.lookerservice.catalog.internal.persistence;

import static com.lookerservice.catalog.internal.persistence.db.Tables.SERVICE;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.jooq.DSLContext;
import org.springframework.stereotype.Repository;

import com.lookerservice.catalog.internal.domain.CatalogService;
import com.lookerservice.catalog.internal.persistence.db.tables.records.ServiceRecord;

@Repository
public class ServiceRepository {

	private final DSLContext db;

	public ServiceRepository(DSLContext db) {
		this.db = db;
	}

	public List<CatalogService> findAll() {
		return db.selectFrom(SERVICE).orderBy(SERVICE.NAME, SERVICE.ID).fetch(ServiceRepository::toService);
	}

	public List<CatalogService> find(Collection<UUID> ids) {
		return db.selectFrom(SERVICE).where(SERVICE.ID.in(ids)).orderBy(SERVICE.NAME, SERVICE.ID)
				.fetch(ServiceRepository::toService);
	}

	/** Makes other changes to these services wait. Always in the same order, so that two changes never block each other. */
	public List<CatalogService> lock(Collection<UUID> ids) {
		return db.selectFrom(SERVICE).where(SERVICE.ID.in(ids)).orderBy(SERVICE.ID).forUpdate()
				.fetch(ServiceRepository::toService);
	}

	public Optional<UUID> findIdByName(UUID groupId, String name) {
		return db.select(SERVICE.ID).from(SERVICE).where(SERVICE.GROUP_ID.eq(groupId), SERVICE.NAME.equalIgnoreCase(name))
				.fetchOptional(SERVICE.ID);
	}

	public boolean existsSlug(String slug) {
		return db.fetchExists(SERVICE, SERVICE.SLUG.eq(slug));
	}

	public CatalogService add(UUID groupId, String name, String slug, boolean permitRequired) {
		return toService(db.insertInto(SERVICE)
				.set(SERVICE.GROUP_ID, groupId)
				.set(SERVICE.NAME, name)
				.set(SERVICE.SLUG, slug)
				.set(SERVICE.PERMIT_REQUIRED, permitRequired)
				.set(SERVICE.ACTIVE, true)
				.returning().fetchSingle());
	}

	public void change(UUID id, UUID groupId, String name, boolean permitRequired) {
		db.update(SERVICE)
				.set(SERVICE.GROUP_ID, groupId)
				.set(SERVICE.NAME, name)
				.set(SERVICE.PERMIT_REQUIRED, permitRequired)
				.set(SERVICE.UPDATED_AT, OffsetDateTime.now())
				.where(SERVICE.ID.eq(id)).execute();
	}

	public void changeActive(UUID id, boolean active) {
		db.update(SERVICE).set(SERVICE.ACTIVE, active).set(SERVICE.UPDATED_AT, OffsetDateTime.now())
				.where(SERVICE.ID.eq(id)).execute();
	}

	/** Services that were merged into the first one earlier now point to the second one too. */
	public void merge(UUID fromId, UUID intoId) {
		db.update(SERVICE)
				.set(SERVICE.ACTIVE, false)
				.set(SERVICE.MERGED_INTO_ID, intoId)
				.set(SERVICE.UPDATED_AT, OffsetDateTime.now())
				.where(SERVICE.ID.eq(fromId).or(SERVICE.MERGED_INTO_ID.eq(fromId))).execute();
	}

	private static CatalogService toService(ServiceRecord row) {
		return new CatalogService(row.getId(), row.getGroupId(), row.getName(), row.getSlug(), row.getPermitRequired(),
				row.getActive(), row.getMergedIntoId());
	}

}
