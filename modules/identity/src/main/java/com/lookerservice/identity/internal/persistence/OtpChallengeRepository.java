package com.lookerservice.identity.internal.persistence;

import static com.lookerservice.identity.internal.persistence.db.Tables.OTP_CHALLENGE;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

import org.jooq.DSLContext;
import org.springframework.stereotype.Repository;

import com.lookerservice.identity.internal.domain.Contact;
import com.lookerservice.identity.internal.domain.ContactKind;
import com.lookerservice.identity.internal.domain.OtpChallenge;
import com.lookerservice.identity.internal.domain.OtpPurpose;
import com.lookerservice.identity.internal.domain.SentCode;

@Repository
public class OtpChallengeRepository {

	private final DSLContext db;

	public OtpChallengeRepository(DSLContext db) {
		this.db = db;
	}

	public SentCode add(OtpPurpose purpose, Contact contact, UUID userId, String codeHash) {
		return db.insertInto(OTP_CHALLENGE)
				.set(OTP_CHALLENGE.PURPOSE, purpose.name())
				.set(OTP_CHALLENGE.CHANNEL, contact.kind().name())
				.set(OTP_CHALLENGE.DESTINATION, contact.value())
				.set(OTP_CHALLENGE.USER_ID, userId)
				.set(OTP_CHALLENGE.CODE_HASH, codeHash)
				.set(OTP_CHALLENGE.EXPIRES_AT, OffsetDateTime.now().plus(OtpChallenge.LIFETIME))
				.returning().fetchSingle(row -> new SentCode(row.getId(), row.getExpiresAt()));
	}

	/** Locks it, so that guesses sent at the same moment are counted one by one. */
	public Optional<OtpChallenge> lock(UUID id, OtpPurpose purpose) {
		return db.selectFrom(OTP_CHALLENGE)
				.where(OTP_CHALLENGE.ID.eq(id), OTP_CHALLENGE.PURPOSE.eq(purpose.name()))
				.forUpdate()
				.fetchOptional(row -> new OtpChallenge(row.getId(), purpose,
						new Contact(ContactKind.valueOf(row.getChannel()), row.getDestination()), row.getUserId(),
						row.getCodeHash(), row.getAttempts(), row.getExpiresAt(), row.getUsedAt()));
	}

	public void countAttempt(UUID id) {
		db.update(OTP_CHALLENGE).set(OTP_CHALLENGE.ATTEMPTS, OTP_CHALLENGE.ATTEMPTS.plus(1))
				.set(OTP_CHALLENGE.UPDATED_AT, OffsetDateTime.now()).where(OTP_CHALLENGE.ID.eq(id)).execute();
	}

	public void markUsed(UUID id) {
		var now = OffsetDateTime.now();
		db.update(OTP_CHALLENGE).set(OTP_CHALLENGE.USED_AT, now).set(OTP_CHALLENGE.UPDATED_AT, now)
				.where(OTP_CHALLENGE.ID.eq(id)).execute();
	}

	/** Also removes the sign-ups that were waiting for these codes. */
	public void deleteExpiredBefore(OffsetDateTime time) {
		db.deleteFrom(OTP_CHALLENGE).where(OTP_CHALLENGE.EXPIRES_AT.lt(time)).execute();
	}

	/** Codes sent to someone hold their email or phone number. */
	public void deleteAll(Collection<String> destinations) {
		db.deleteFrom(OTP_CHALLENGE).where(OTP_CHALLENGE.DESTINATION.in(destinations)).execute();
	}

}
