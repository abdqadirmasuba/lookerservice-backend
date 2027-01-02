package com.lookerservice.provider.internal.persistence;

import static com.lookerservice.provider.internal.persistence.db.Tables.COMPANY;
import static com.lookerservice.provider.internal.persistence.db.Tables.PROVIDER_;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.jooq.DSLContext;
import org.jooq.Field;
import org.jooq.impl.DSL;
import org.springframework.stereotype.Repository;

import com.lookerservice.provider.internal.domain.Introduction;
import com.lookerservice.provider.internal.domain.Provider;
import com.lookerservice.provider.internal.persistence.db.tables.records.ProviderRecord;
import com.lookerservice.provider.models.ProviderKind;
import com.lookerservice.provider.models.ReviewStatus;

/** jOOQ writes this table with an underscore, because its schema has the same name. */
@Repository
public class ProviderRepository {

	private final DSLContext db;

	public ProviderRepository(DSLContext db) {
		this.db = db;
	}

	/** @param companyId null for an individual, and for a business that stands alone */
	public UUID add(ProviderKind kind, UUID companyId, String name) {
		return db.insertInto(PROVIDER_)
				.set(PROVIDER_.KIND, kind.name())
				.set(PROVIDER_.COMPANY_ID, companyId)
				.set(PROVIDER_.NAME, name)
				.returning(PROVIDER_.ID).fetchSingle(PROVIDER_.ID);
	}

	public List<Provider> find(Collection<UUID> ids) {
		return db.selectFrom(PROVIDER_).where(PROVIDER_.ID.in(ids)).fetch(ProviderRepository::toProvider);
	}

	public Optional<Provider> find(UUID id) {
		return find(List.of(id)).stream().findFirst();
	}

	public Optional<UUID> findIdBySlug(String slug) {
		return db.select(PROVIDER_.ID).from(PROVIDER_).where(PROVIDER_.SLUG.eq(slug)).fetchOptional(PROVIDER_.ID);
	}

	/** The first business comes first. */
	public List<UUID> findIdsOfCompany(UUID companyId) {
		return db.select(PROVIDER_.ID).from(PROVIDER_).where(PROVIDER_.COMPANY_ID.eq(companyId))
				.orderBy(PROVIDER_.CREATED_AT, PROVIDER_.ID).fetch(PROVIDER_.ID);
	}

	/** Makes other changes to this provider wait. */
	public Optional<Provider> lock(UUID id) {
		return db.selectFrom(PROVIDER_).where(PROVIDER_.ID.eq(id)).forUpdate().fetchOptional(ProviderRepository::toProvider);
	}

	/**
	 * Newest first. Leaves out closed providers.
	 *
	 * @param name part of the name, or null
	 * @param status null for all
	 * @param flagged whether its text, or that of its company, needs a look; null for all
	 */
	public List<Provider> search(String name, ReviewStatus status, Boolean flagged, int page, int size) {
		return db.selectFrom(PROVIDER_)
				.where(PROVIDER_.CLOSED_AT.isNull(),
						name == null ? DSL.noCondition() : PROVIDER_.NAME.containsIgnoreCase(name),
						status == null ? DSL.noCondition() : PROVIDER_.STATUS.eq(status.name()),
						flagged == null ? DSL.noCondition() : isFlagged().eq(flagged))
				.orderBy(PROVIDER_.CREATED_AT.desc(), PROVIDER_.ID)
				.limit(size).offset((long) page * size).fetch(ProviderRepository::toProvider);
	}

	/** Two providers with the same name are approved one after the other, so that each gets its own address. */
	public void lockSlugs() {
		db.execute("select pg_advisory_xact_lock(hashtext('provider.slug'))");
	}

	public boolean existsSlug(String slug) {
		return db.fetchExists(PROVIDER_, PROVIDER_.SLUG.eq(slug));
	}

	public void changeSlug(UUID id, String slug) {
		db.update(PROVIDER_).set(PROVIDER_.SLUG, slug).where(PROVIDER_.ID.eq(id)).execute();
	}

	public void changeIntroduction(UUID id, Introduction introduction, boolean flagged) {
		db.update(PROVIDER_)
				.set(PROVIDER_.NAME, introduction.name())
				.set(PROVIDER_.ABOUT, introduction.about())
				.set(PROVIDER_.PHOTO_ID, introduction.photoId())
				.set(PROVIDER_.FLAGGED, flagged)
				.set(PROVIDER_.UPDATED_AT, OffsetDateTime.now())
				.where(PROVIDER_.ID.eq(id)).execute();
	}

	public void changeStatus(UUID id, ReviewStatus status) {
		db.update(PROVIDER_).set(PROVIDER_.STATUS, status.name()).set(PROVIDER_.UPDATED_AT, OffsetDateTime.now())
				.where(PROVIDER_.ID.eq(id)).execute();
	}

	public void clearFlag(UUID id) {
		db.update(PROVIDER_).set(PROVIDER_.FLAGGED, false).where(PROVIDER_.ID.eq(id)).execute();
	}

	/** Keeps the row, because other records name it, but nothing that says who it was. */
	public void close(UUID id) {
		var now = OffsetDateTime.now();
		db.update(PROVIDER_)
				.set(PROVIDER_.NAME, "Closed")
				.setNull(PROVIDER_.SLUG)
				.setNull(PROVIDER_.ABOUT)
				.setNull(PROVIDER_.PHOTO_ID)
				.set(PROVIDER_.FLAGGED, false)
				.set(PROVIDER_.CLOSED_AT, now)
				.set(PROVIDER_.UPDATED_AT, now)
				.where(PROVIDER_.ID.eq(id)).execute();
	}

	public void delete(UUID id) {
		db.deleteFrom(PROVIDER_).where(PROVIDER_.ID.eq(id)).execute();
	}

	/** Also when the text of its company is. */
	private static Field<Boolean> isFlagged() {
		return DSL.field(PROVIDER_.FLAGGED.isTrue().or(DSL.exists(
				DSL.selectOne().from(COMPANY).where(COMPANY.ID.eq(PROVIDER_.COMPANY_ID), COMPANY.FLAGGED.isTrue()))));
	}

	private static Provider toProvider(ProviderRecord row) {
		return new Provider(row.getId(), row.getCompanyId(), ProviderKind.valueOf(row.getKind()), row.getName(),
				row.getSlug(), row.getAbout(), row.getPhotoId(), ReviewStatus.valueOf(row.getStatus()),
				row.getFlagged(), row.getClosedAt() != null);
	}

}
