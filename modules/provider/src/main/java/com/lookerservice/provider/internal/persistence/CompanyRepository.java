package com.lookerservice.provider.internal.persistence;

import static com.lookerservice.provider.internal.persistence.db.Tables.COMPANY;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.jooq.DSLContext;
import org.springframework.stereotype.Repository;

import com.lookerservice.provider.internal.domain.Company;
import com.lookerservice.provider.internal.domain.Introduction;
import com.lookerservice.provider.internal.persistence.db.tables.records.CompanyRecord;
import com.lookerservice.provider.models.ReviewStatus;

@Repository
public class CompanyRepository {

	private final DSLContext db;

	public CompanyRepository(DSLContext db) {
		this.db = db;
	}

	public UUID add(String brandName) {
		return db.insertInto(COMPANY).set(COMPANY.BRAND_NAME, brandName)
				.returning(COMPANY.ID).fetchSingle(COMPANY.ID);
	}

	public List<Company> find(Collection<UUID> ids) {
		return db.selectFrom(COMPANY).where(COMPANY.ID.in(ids)).fetch(CompanyRepository::toCompany);
	}

	public Optional<Company> find(UUID id) {
		return find(List.of(id)).stream().findFirst();
	}

	public Optional<UUID> findIdBySlug(String slug) {
		return db.select(COMPANY.ID).from(COMPANY).where(COMPANY.SLUG.eq(slug)).fetchOptional(COMPANY.ID);
	}

	/** Makes other changes to this company and its businesses wait. */
	public Optional<Company> lock(UUID id) {
		return db.selectFrom(COMPANY).where(COMPANY.ID.eq(id)).forUpdate().fetchOptional(CompanyRepository::toCompany);
	}

	/** Two companies with the same name are approved one after the other, so that each gets its own address. */
	public void lockSlugs() {
		db.execute("select pg_advisory_xact_lock(hashtext('provider.company-slug'))");
	}

	public boolean existsSlug(String slug) {
		return db.fetchExists(COMPANY, COMPANY.SLUG.eq(slug));
	}

	public void changeSlug(UUID id, String slug) {
		db.update(COMPANY).set(COMPANY.SLUG, slug).where(COMPANY.ID.eq(id)).execute();
	}

	public void changeIntroduction(UUID id, Introduction introduction, String legalName, boolean flagged) {
		db.update(COMPANY)
				.set(COMPANY.BRAND_NAME, introduction.name())
				.set(COMPANY.LEGAL_NAME, legalName)
				.set(COMPANY.ABOUT, introduction.about())
				.set(COMPANY.PHOTO_ID, introduction.photoId())
				.set(COMPANY.FLAGGED, flagged)
				.set(COMPANY.UPDATED_AT, OffsetDateTime.now())
				.where(COMPANY.ID.eq(id)).execute();
	}

	public void changeStatus(UUID id, ReviewStatus status) {
		db.update(COMPANY).set(COMPANY.STATUS, status.name()).set(COMPANY.UPDATED_AT, OffsetDateTime.now())
				.where(COMPANY.ID.eq(id)).execute();
	}

	public void clearFlag(UUID id) {
		db.update(COMPANY).set(COMPANY.FLAGGED, false).where(COMPANY.ID.eq(id)).execute();
	}

	/** Keeps the row, because other records name it, but nothing that says who it was. */
	public void close(UUID id) {
		var now = OffsetDateTime.now();
		db.update(COMPANY)
				.set(COMPANY.BRAND_NAME, "Closed")
				.setNull(COMPANY.LEGAL_NAME)
				.setNull(COMPANY.SLUG)
				.setNull(COMPANY.ABOUT)
				.setNull(COMPANY.PHOTO_ID)
				.set(COMPANY.FLAGGED, false)
				.set(COMPANY.CLOSED_AT, now)
				.set(COMPANY.UPDATED_AT, now)
				.where(COMPANY.ID.eq(id)).execute();
	}

	public void delete(UUID id) {
		db.deleteFrom(COMPANY).where(COMPANY.ID.eq(id)).execute();
	}

	private static Company toCompany(CompanyRecord row) {
		return new Company(row.getId(), row.getBrandName(), row.getLegalName(), row.getSlug(), row.getAbout(),
				row.getPhotoId(), ReviewStatus.valueOf(row.getStatus()), row.getFlagged(), row.getClosedAt() != null);
	}

}
