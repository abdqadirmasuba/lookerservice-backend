package com.lookerservice.identity.internal.persistence;

import static com.lookerservice.identity.internal.persistence.db.Tables.CONSENT;

import java.util.UUID;

import org.jooq.DSLContext;
import org.springframework.stereotype.Repository;

import com.lookerservice.identity.internal.domain.ConsentType;

@Repository
public class ConsentRepository {

	private final DSLContext db;

	public ConsentRepository(DSLContext db) {
		this.db = db;
	}

	public void add(UUID userId, ConsentType type, String version) {
		db.insertInto(CONSENT)
				.set(CONSENT.USER_ID, userId)
				.set(CONSENT.TYPE, type.name())
				.set(CONSENT.VERSION, version)
				.execute();
	}

}
