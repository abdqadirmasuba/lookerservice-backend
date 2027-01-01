package com.lookerservice.identity.internal.persistence;

import static com.lookerservice.identity.internal.persistence.db.Tables.SESSION;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

import org.jooq.Condition;
import org.jooq.DSLContext;
import org.springframework.stereotype.Repository;

import com.lookerservice.identity.internal.domain.RefreshToken;
import com.lookerservice.identity.internal.domain.Session;

@Repository
public class SessionRepository {

	private final DSLContext db;

	public SessionRepository(DSLContext db) {
		this.db = db;
	}

	public UUID add(UUID userId, String device, RefreshToken token, OffsetDateTime expiresAt) {
		return db.insertInto(SESSION)
				.set(SESSION.USER_ID, userId)
				.set(SESSION.DEVICE, device)
				.set(SESSION.REFRESH_TOKEN_HASH, token.hash())
				.set(SESSION.EXPIRES_AT, expiresAt)
				.returning().fetchSingle(SESSION.ID);
	}

	/** Finds the session by its current token or the one before it, and locks it. */
	public Optional<Session> lock(RefreshToken token) {
		return db.selectFrom(SESSION)
				.where(SESSION.REFRESH_TOKEN_HASH.eq(token.hash()).or(SESSION.PREVIOUS_TOKEN_HASH.eq(token.hash())))
				.forUpdate()
				.fetchOptional(row -> new Session(row.getId(), row.getUserId(), row.getRefreshTokenHash(),
						row.getRefreshedAt(), row.getExpiresAt(), row.getRevokedAt()));
	}

	public void replaceToken(UUID id, RefreshToken used, RefreshToken next, OffsetDateTime expiresAt) {
		var now = OffsetDateTime.now();
		db.update(SESSION)
				.set(SESSION.PREVIOUS_TOKEN_HASH, used.hash())
				.set(SESSION.REFRESH_TOKEN_HASH, next.hash())
				.set(SESSION.REFRESHED_AT, now)
				.set(SESSION.EXPIRES_AT, expiresAt)
				.set(SESSION.UPDATED_AT, now)
				.where(SESSION.ID.eq(id)).execute();
	}

	public void revoke(UUID id) {
		revoke(SESSION.ID.eq(id));
	}

	public void revokeAll(UUID userId) {
		revoke(SESSION.USER_ID.eq(userId));
	}

	public void revokeOthers(UUID userId, UUID keptId) {
		revoke(SESSION.USER_ID.eq(userId).and(SESSION.ID.ne(keptId)));
	}

	public void deleteAll(UUID userId) {
		db.deleteFrom(SESSION).where(SESSION.USER_ID.eq(userId)).execute();
	}

	public void deleteExpiredBefore(OffsetDateTime time) {
		db.deleteFrom(SESSION).where(SESSION.EXPIRES_AT.lt(time)).execute();
	}

	private void revoke(Condition which) {
		var now = OffsetDateTime.now();
		db.update(SESSION).set(SESSION.REVOKED_AT, now).set(SESSION.UPDATED_AT, now)
				.where(which, SESSION.REVOKED_AT.isNull()).execute();
	}

}
