package com.lookerservice.staff.internal.persistence;

import static com.lookerservice.staff.internal.persistence.db.Tables.SESSION;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

import org.jooq.Condition;
import org.jooq.DSLContext;
import org.springframework.stereotype.Repository;

import com.lookerservice.platform.security.models.SecretToken;
import com.lookerservice.staff.internal.domain.Session;

@Repository
public class SessionRepository {

	private final DSLContext db;

	public SessionRepository(DSLContext db) {
		this.db = db;
	}

	public UUID add(UUID staffId, SecretToken token, OffsetDateTime expiresAt) {
		return db.insertInto(SESSION)
				.set(SESSION.STAFF_ID, staffId)
				.set(SESSION.REFRESH_TOKEN_HASH, token.hash())
				.set(SESSION.EXPIRES_AT, expiresAt)
				.returning().fetchSingle(SESSION.ID);
	}

	/** Finds the session by its current token or the one before it, and locks it. */
	public Optional<Session> lock(SecretToken token) {
		return db.selectFrom(SESSION)
				.where(SESSION.REFRESH_TOKEN_HASH.eq(token.hash()).or(SESSION.PREVIOUS_TOKEN_HASH.eq(token.hash())))
				.forUpdate()
				.fetchOptional(row -> new Session(row.getId(), row.getStaffId(), row.getRefreshTokenHash(),
						row.getRefreshedAt(), row.getExpiresAt(), row.getRevokedAt()));
	}

	public void replaceToken(UUID id, SecretToken used, SecretToken next) {
		var now = OffsetDateTime.now();
		db.update(SESSION)
				.set(SESSION.PREVIOUS_TOKEN_HASH, used.hash())
				.set(SESSION.REFRESH_TOKEN_HASH, next.hash())
				.set(SESSION.REFRESHED_AT, now)
				.set(SESSION.UPDATED_AT, now)
				.where(SESSION.ID.eq(id)).execute();
	}

	public void revoke(UUID id) {
		revoke(SESSION.ID.eq(id));
	}

	public void revokeAll(UUID staffId) {
		revoke(SESSION.STAFF_ID.eq(staffId));
	}

	public void revokeOthers(UUID staffId, UUID keptId) {
		revoke(SESSION.STAFF_ID.eq(staffId).and(SESSION.ID.ne(keptId)));
	}

	public void deleteExpired() {
		db.deleteFrom(SESSION).where(SESSION.EXPIRES_AT.lt(OffsetDateTime.now())).execute();
	}

	private void revoke(Condition which) {
		var now = OffsetDateTime.now();
		db.update(SESSION).set(SESSION.REVOKED_AT, now).set(SESSION.UPDATED_AT, now)
				.where(which, SESSION.REVOKED_AT.isNull()).execute();
	}

}
