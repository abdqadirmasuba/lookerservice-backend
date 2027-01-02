package com.lookerservice.staff.internal.persistence;

import static com.lookerservice.staff.internal.persistence.db.Tables.SIGN_IN;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

import org.jooq.DSLContext;
import org.springframework.stereotype.Repository;

import com.lookerservice.staff.internal.domain.PendingSignIn;

@Repository
public class PendingSignInRepository {

	private final DSLContext db;

	public PendingSignInRepository(DSLContext db) {
		this.db = db;
	}

	public PendingSignIn add(UUID staffId) {
		return db.insertInto(SIGN_IN)
				.set(SIGN_IN.STAFF_ID, staffId)
				.set(SIGN_IN.EXPIRES_AT, OffsetDateTime.now().plus(PendingSignIn.LIFETIME))
				.returning().fetchSingle(row -> new PendingSignIn(row.getId(), row.getExpiresAt()));
	}

	/** Finds who is signing in, and locks it so that it cannot be used twice at once. */
	public Optional<UUID> lock(UUID signInId) {
		return db.select(SIGN_IN.STAFF_ID).from(SIGN_IN)
				.where(SIGN_IN.ID.eq(signInId), SIGN_IN.EXPIRES_AT.gt(OffsetDateTime.now()))
				.forUpdate().fetchOptional(SIGN_IN.STAFF_ID);
	}

	public void deleteAll(UUID staffId) {
		db.deleteFrom(SIGN_IN).where(SIGN_IN.STAFF_ID.eq(staffId)).execute();
	}

	public void deleteExpired() {
		db.deleteFrom(SIGN_IN).where(SIGN_IN.EXPIRES_AT.lt(OffsetDateTime.now())).execute();
	}

}
