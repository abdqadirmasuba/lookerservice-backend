package com.lookerservice.provider.internal.persistence;

import static com.lookerservice.provider.internal.persistence.db.Tables.PROVIDER_HOLD;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.jooq.DSLContext;
import org.springframework.stereotype.Repository;

import com.lookerservice.provider.internal.domain.Hold;
import com.lookerservice.provider.models.HoldType;

@Repository
public class HoldRepository {

	private final DSLContext db;

	public HoldRepository(DSLContext db) {
		this.db = db;
	}

	/** Holds that are not lifted. Leaves out providers without any. */
	public Map<UUID, List<Hold>> findOpen(Collection<UUID> providerIds) {
		return db.selectFrom(PROVIDER_HOLD)
				.where(PROVIDER_HOLD.PROVIDER_ID.in(providerIds), PROVIDER_HOLD.LIFTED_AT.isNull())
				.orderBy(PROVIDER_HOLD.PLACED_AT)
				.fetchGroups(PROVIDER_HOLD.PROVIDER_ID,
						row -> new Hold(HoldType.valueOf(row.getType()), row.getReason(), row.getPlacedAt()));
	}

	/** @return false when there already is one of this type */
	public boolean place(UUID providerId, HoldType type, String reason) {
		return db.insertInto(PROVIDER_HOLD)
				.set(PROVIDER_HOLD.PROVIDER_ID, providerId)
				.set(PROVIDER_HOLD.TYPE, type.name())
				.set(PROVIDER_HOLD.REASON, reason)
				.onConflictDoNothing().execute() == 1;
	}

	/** @return false when there is none of this type */
	public boolean lift(UUID providerId, HoldType type) {
		return db.update(PROVIDER_HOLD).set(PROVIDER_HOLD.LIFTED_AT, OffsetDateTime.now())
				.where(PROVIDER_HOLD.PROVIDER_ID.eq(providerId), PROVIDER_HOLD.TYPE.eq(type.name()),
						PROVIDER_HOLD.LIFTED_AT.isNull())
				.execute() == 1;
	}

}
