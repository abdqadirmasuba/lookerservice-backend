package com.lookerservice.staff.internal.persistence;

import static com.lookerservice.staff.internal.persistence.db.Tables.EMAIL_LINK;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

import org.jooq.DSLContext;
import org.springframework.stereotype.Repository;

import com.lookerservice.platform.security.models.SecretToken;
import com.lookerservice.staff.internal.domain.LinkPurpose;

@Repository
public class EmailLinkRepository {

	private final DSLContext db;

	public EmailLinkRepository(DSLContext db) {
		this.db = db;
	}

	public void add(UUID staffId, LinkPurpose purpose, SecretToken token) {
		db.insertInto(EMAIL_LINK)
				.set(EMAIL_LINK.STAFF_ID, staffId)
				.set(EMAIL_LINK.PURPOSE, purpose.name())
				.set(EMAIL_LINK.TOKEN_HASH, token.hash())
				.set(EMAIL_LINK.EXPIRES_AT, OffsetDateTime.now().plus(purpose.lifetime()))
				.execute();
	}

	/** Finds whose link this is, if it still works, and locks it so that it cannot be used twice at once. */
	public Optional<UUID> lock(SecretToken token, LinkPurpose purpose) {
		return db.select(EMAIL_LINK.STAFF_ID).from(EMAIL_LINK)
				.where(EMAIL_LINK.TOKEN_HASH.eq(token.hash()), EMAIL_LINK.PURPOSE.eq(purpose.name()),
						EMAIL_LINK.EXPIRES_AT.gt(OffsetDateTime.now()))
				.forUpdate().fetchOptional(EMAIL_LINK.STAFF_ID);
	}

	public boolean hasOpen(LinkPurpose purpose) {
		return db.fetchExists(EMAIL_LINK,
				EMAIL_LINK.PURPOSE.eq(purpose.name()).and(EMAIL_LINK.EXPIRES_AT.gt(OffsetDateTime.now())));
	}

	public void deleteAll(UUID staffId) {
		db.deleteFrom(EMAIL_LINK).where(EMAIL_LINK.STAFF_ID.eq(staffId)).execute();
	}

	public void deleteExpired() {
		db.deleteFrom(EMAIL_LINK).where(EMAIL_LINK.EXPIRES_AT.lt(OffsetDateTime.now())).execute();
	}

}
