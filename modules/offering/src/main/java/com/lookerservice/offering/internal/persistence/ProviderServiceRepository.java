package com.lookerservice.offering.internal.persistence;

import static com.lookerservice.offering.internal.persistence.db.Tables.PROVIDER_SERVICE;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.jooq.DSLContext;
import org.springframework.stereotype.Repository;

import com.lookerservice.offering.internal.domain.PermitStatus;
import com.lookerservice.offering.internal.domain.SavedService;
import com.lookerservice.offering.internal.persistence.db.tables.records.ProviderServiceRecord;
import com.lookerservice.offering.models.Price;
import com.lookerservice.offering.models.PriceType;
import com.lookerservice.offering.models.PriceUnit;

@Repository
public class ProviderServiceRepository {

	private final DSLContext db;

	public ProviderServiceRepository(DSLContext db) {
		this.db = db;
	}

	/** Empty when the provider already has this service. */
	public Optional<UUID> add(UUID providerId, UUID serviceId) {
		return db.insertInto(PROVIDER_SERVICE)
				.set(PROVIDER_SERVICE.PROVIDER_ID, providerId)
				.set(PROVIDER_SERVICE.SERVICE_ID, serviceId)
				.onConflictDoNothing()
				.returning(PROVIDER_SERVICE.ID).fetchOptional(PROVIDER_SERVICE.ID);
	}

	/** In the order they were added. */
	public List<SavedService> findOfProvider(UUID providerId) {
		return db.selectFrom(PROVIDER_SERVICE).where(PROVIDER_SERVICE.PROVIDER_ID.eq(providerId))
				.orderBy(PROVIDER_SERVICE.CREATED_AT, PROVIDER_SERVICE.ID).fetch(ProviderServiceRepository::toService);
	}

	public List<UUID> findProvidersOf(UUID serviceId) {
		return db.select(PROVIDER_SERVICE.PROVIDER_ID).from(PROVIDER_SERVICE)
				.where(PROVIDER_SERVICE.SERVICE_ID.eq(serviceId)).fetch(PROVIDER_SERVICE.PROVIDER_ID);
	}

	public Optional<SavedService> find(UUID id) {
		return db.selectFrom(PROVIDER_SERVICE).where(PROVIDER_SERVICE.ID.eq(id))
				.fetchOptional(ProviderServiceRepository::toService);
	}

	public Optional<SavedService> findOfProvider(UUID providerId, UUID serviceId) {
		return db.selectFrom(PROVIDER_SERVICE)
				.where(PROVIDER_SERVICE.PROVIDER_ID.eq(providerId), PROVIDER_SERVICE.SERVICE_ID.eq(serviceId))
				.fetchOptional(ProviderServiceRepository::toService);
	}

	/** Oldest first. */
	public List<SavedService> findFlagged(int page, int size) {
		return db.selectFrom(PROVIDER_SERVICE).where(PROVIDER_SERVICE.FLAGGED.isTrue())
				.orderBy(PROVIDER_SERVICE.UPDATED_AT, PROVIDER_SERVICE.ID).limit(size).offset((long) page * size)
				.fetch(ProviderServiceRepository::toService);
	}

	/** Makes other changes to this service wait. */
	public Optional<SavedService> lock(UUID id) {
		return db.selectFrom(PROVIDER_SERVICE).where(PROVIDER_SERVICE.ID.eq(id)).forUpdate()
				.fetchOptional(ProviderServiceRepository::toService);
	}

	public void change(UUID id, String description, Price price, boolean active, boolean flagged) {
		db.update(PROVIDER_SERVICE)
				.set(PROVIDER_SERVICE.DESCRIPTION, description)
				.set(PROVIDER_SERVICE.PRICE_TYPE, price.type().name())
				.set(PROVIDER_SERVICE.PRICE_FROM, price.from())
				.set(PROVIDER_SERVICE.PRICE_TO, price.to())
				.set(PROVIDER_SERVICE.PRICE_UNIT, price.unit() == null ? null : price.unit().name())
				.set(PROVIDER_SERVICE.ACTIVE, active)
				.set(PROVIDER_SERVICE.FLAGGED, flagged)
				.set(PROVIDER_SERVICE.UPDATED_AT, OffsetDateTime.now())
				.where(PROVIDER_SERVICE.ID.eq(id)).execute();
	}

	public void changePermit(UUID id, PermitStatus status) {
		db.update(PROVIDER_SERVICE).set(PROVIDER_SERVICE.PERMIT_STATUS, status.name())
				.set(PROVIDER_SERVICE.UPDATED_AT, OffsetDateTime.now()).where(PROVIDER_SERVICE.ID.eq(id)).execute();
	}

	public void changeFlag(UUID id, boolean flagged) {
		db.update(PROVIDER_SERVICE).set(PROVIDER_SERVICE.FLAGGED, flagged).where(PROVIDER_SERVICE.ID.eq(id)).execute();
	}

	public void changeService(UUID id, UUID serviceId) {
		db.update(PROVIDER_SERVICE).set(PROVIDER_SERVICE.SERVICE_ID, serviceId)
				.set(PROVIDER_SERVICE.UPDATED_AT, OffsetDateTime.now()).where(PROVIDER_SERVICE.ID.eq(id)).execute();
	}

	public void delete(UUID id) {
		db.deleteFrom(PROVIDER_SERVICE).where(PROVIDER_SERVICE.ID.eq(id)).execute();
	}

	private static SavedService toService(ProviderServiceRecord row) {
		var unit = row.getPriceUnit() == null ? null : PriceUnit.valueOf(row.getPriceUnit());
		var price = new Price(PriceType.valueOf(row.getPriceType()), row.getPriceFrom(), row.getPriceTo(), unit);
		return new SavedService(row.getId(), row.getProviderId(), row.getServiceId(), row.getDescription(), price,
				row.getActive(), PermitStatus.valueOf(row.getPermitStatus()), row.getFlagged());
	}

}
