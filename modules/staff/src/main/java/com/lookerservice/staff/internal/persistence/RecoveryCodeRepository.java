package com.lookerservice.staff.internal.persistence;

import static com.lookerservice.staff.internal.persistence.db.Tables.RECOVERY_CODE;

import java.util.UUID;

import org.jooq.DSLContext;
import org.springframework.stereotype.Repository;

import com.lookerservice.staff.internal.domain.RecoveryCodes;

@Repository
public class RecoveryCodeRepository {

	private final DSLContext db;

	public RecoveryCodeRepository(DSLContext db) {
		this.db = db;
	}

	public void replace(UUID staffId, RecoveryCodes codes) {
		deleteAll(staffId);
		for (var hash : codes.hashes()) {
			db.insertInto(RECOVERY_CODE).set(RECOVERY_CODE.STAFF_ID, staffId).set(RECOVERY_CODE.CODE_HASH, hash).execute();
		}
	}

	/** Returns false when there is no such code. */
	public boolean use(UUID staffId, String code) {
		return db.deleteFrom(RECOVERY_CODE)
				.where(RECOVERY_CODE.STAFF_ID.eq(staffId), RECOVERY_CODE.CODE_HASH.eq(RecoveryCodes.hash(code)))
				.execute() == 1;
	}

	public int count(UUID staffId) {
		return db.fetchCount(RECOVERY_CODE, RECOVERY_CODE.STAFF_ID.eq(staffId));
	}

	public void deleteAll(UUID staffId) {
		db.deleteFrom(RECOVERY_CODE).where(RECOVERY_CODE.STAFF_ID.eq(staffId)).execute();
	}

}
