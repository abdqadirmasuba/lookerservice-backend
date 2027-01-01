package com.lookerservice.identity.internal.persistence;

import static com.lookerservice.identity.internal.persistence.db.Tables.SIGN_UP;

import java.util.UUID;

import org.jooq.DSLContext;
import org.springframework.stereotype.Repository;

import com.lookerservice.identity.internal.domain.PendingSignUp;
import com.lookerservice.identity.internal.domain.PersonName;

@Repository
public class SignUpRepository {

	private final DSLContext db;

	public SignUpRepository(DSLContext db) {
		this.db = db;
	}

	public void add(UUID challengeId, PendingSignUp signUp) {
		db.insertInto(SIGN_UP)
				.set(SIGN_UP.CHALLENGE_ID, challengeId)
				.set(SIGN_UP.PASSWORD_HASH, signUp.passwordHash())
				.set(SIGN_UP.FIRST_NAME, signUp.name().first())
				.set(SIGN_UP.LAST_NAME, signUp.name().last())
				.execute();
	}

	public PendingSignUp take(UUID challengeId) {
		return db.deleteFrom(SIGN_UP).where(SIGN_UP.CHALLENGE_ID.eq(challengeId)).returning()
				.fetchSingle(row -> new PendingSignUp(row.getPasswordHash(),
						new PersonName(row.getFirstName(), row.getLastName())));
	}

}
