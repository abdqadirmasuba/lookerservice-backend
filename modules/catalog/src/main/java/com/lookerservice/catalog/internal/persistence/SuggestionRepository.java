package com.lookerservice.catalog.internal.persistence;

import static com.lookerservice.catalog.internal.persistence.db.Tables.SERVICE_SUGGESTION;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.jooq.DSLContext;
import org.springframework.stereotype.Repository;

import com.lookerservice.catalog.internal.domain.Suggestion;
import com.lookerservice.catalog.internal.domain.SuggestionStatus;
import com.lookerservice.catalog.internal.persistence.db.tables.records.ServiceSuggestionRecord;

@Repository
public class SuggestionRepository {

	private final DSLContext db;

	public SuggestionRepository(DSLContext db) {
		this.db = db;
	}

	public UUID add(UUID providerId, String name) {
		return db.insertInto(SERVICE_SUGGESTION)
				.set(SERVICE_SUGGESTION.PROVIDER_ID, providerId)
				.set(SERVICE_SUGGESTION.NAME, name)
				.set(SERVICE_SUGGESTION.STATUS, SuggestionStatus.PENDING.name())
				.returning().fetchSingle(SERVICE_SUGGESTION.ID);
	}

	public Optional<UUID> findPending(UUID providerId, String name) {
		return db.select(SERVICE_SUGGESTION.ID).from(SERVICE_SUGGESTION)
				.where(SERVICE_SUGGESTION.PROVIDER_ID.eq(providerId), SERVICE_SUGGESTION.NAME.equalIgnoreCase(name),
						SERVICE_SUGGESTION.STATUS.eq(SuggestionStatus.PENDING.name()))
				.limit(1).fetchOptional(SERVICE_SUGGESTION.ID);
	}

	/** Oldest first, so that nobody waits forever. */
	public List<Suggestion> find(SuggestionStatus status, int page, int size) {
		return db.selectFrom(SERVICE_SUGGESTION).where(SERVICE_SUGGESTION.STATUS.eq(status.name()))
				.orderBy(SERVICE_SUGGESTION.CREATED_AT, SERVICE_SUGGESTION.ID)
				.limit(size).offset((long) page * size).fetch(SuggestionRepository::toSuggestion);
	}

	/** Locks it, so that two staff members cannot decide at the same moment. */
	public Optional<Suggestion> lock(UUID id) {
		return db.selectFrom(SERVICE_SUGGESTION).where(SERVICE_SUGGESTION.ID.eq(id)).forUpdate()
				.fetchOptional(SuggestionRepository::toSuggestion);
	}

	/** @param serviceId null when it is rejected */
	public void decide(UUID id, SuggestionStatus status, UUID serviceId) {
		db.update(SERVICE_SUGGESTION)
				.set(SERVICE_SUGGESTION.STATUS, status.name())
				.set(SERVICE_SUGGESTION.SERVICE_ID, serviceId)
				.set(SERVICE_SUGGESTION.UPDATED_AT, OffsetDateTime.now())
				.where(SERVICE_SUGGESTION.ID.eq(id)).execute();
	}

	public void moveToService(UUID fromId, UUID intoId) {
		db.update(SERVICE_SUGGESTION).set(SERVICE_SUGGESTION.SERVICE_ID, intoId)
				.where(SERVICE_SUGGESTION.SERVICE_ID.eq(fromId)).execute();
	}

	private static Suggestion toSuggestion(ServiceSuggestionRecord row) {
		return new Suggestion(row.getId(), row.getProviderId(), row.getName(), SuggestionStatus.valueOf(row.getStatus()),
				row.getServiceId(), row.getCreatedAt());
	}

}
