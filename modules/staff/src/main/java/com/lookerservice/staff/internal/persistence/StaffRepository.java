package com.lookerservice.staff.internal.persistence;

import static com.lookerservice.staff.internal.persistence.db.Tables.STAFF_USER;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.jooq.DSLContext;
import org.springframework.stereotype.Repository;

import com.lookerservice.staff.internal.domain.StaffStatus;
import com.lookerservice.staff.internal.domain.StaffUser;
import com.lookerservice.staff.internal.persistence.db.tables.records.StaffUserRecord;

@Repository
public class StaffRepository {

	private final DSLContext db;

	public StaffRepository(DSLContext db) {
		this.db = db;
	}

	public Optional<StaffUser> find(UUID id) {
		return db.selectFrom(STAFF_USER).where(STAFF_USER.ID.eq(id)).fetchOptional(StaffRepository::toStaff);
	}

	public Optional<StaffUser> findByEmail(String email) {
		return db.selectFrom(STAFF_USER).where(STAFF_USER.EMAIL.eq(email)).fetchOptional(StaffRepository::toStaff);
	}

	public List<StaffUser> findAll() {
		return db.selectFrom(STAFF_USER).orderBy(STAFF_USER.NAME, STAFF_USER.ID).fetch(StaffRepository::toStaff);
	}

	public boolean existsActive() {
		return db.fetchExists(STAFF_USER, STAFF_USER.STATUS.eq(StaffStatus.ACTIVE.name()));
	}

	/** Makes other changes to these people wait. Always in the same order, so that two changes never block each other. */
	public void lock(Collection<UUID> ids) {
		db.select(STAFF_USER.ID).from(STAFF_USER).where(STAFF_USER.ID.in(ids)).orderBy(STAFF_USER.ID).forUpdate().fetch();
	}

	public StaffUser add(String email, String name) {
		return toStaff(db.insertInto(STAFF_USER)
				.set(STAFF_USER.EMAIL, email)
				.set(STAFF_USER.NAME, name)
				.set(STAFF_USER.STATUS, StaffStatus.INVITED.name())
				.returning().fetchSingle());
	}

	public void changeStatus(UUID id, StaffStatus status) {
		db.update(STAFF_USER).set(STAFF_USER.STATUS, status.name())
				.set(STAFF_USER.UPDATED_AT, OffsetDateTime.now()).where(STAFF_USER.ID.eq(id)).execute();
	}

	public void changePassword(UUID id, String passwordHash) {
		db.update(STAFF_USER).set(STAFF_USER.PASSWORD_HASH, passwordHash)
				.set(STAFF_USER.UPDATED_AT, OffsetDateTime.now()).where(STAFF_USER.ID.eq(id)).execute();
	}

	public void changeSecondFactor(UUID id, String encryptedSecret) {
		db.update(STAFF_USER).set(STAFF_USER.SECOND_FACTOR_SECRET, encryptedSecret).setNull(STAFF_USER.LAST_CODE_STEP)
				.set(STAFF_USER.UPDATED_AT, OffsetDateTime.now()).where(STAFF_USER.ID.eq(id)).execute();
	}

	public void rememberCodeStep(UUID id, long step) {
		db.update(STAFF_USER).set(STAFF_USER.LAST_CODE_STEP, step).where(STAFF_USER.ID.eq(id)).execute();
	}

	/** Back to how it was before the invitation was accepted. */
	public void clearAccess(UUID id) {
		db.update(STAFF_USER)
				.set(STAFF_USER.STATUS, StaffStatus.INVITED.name())
				.setNull(STAFF_USER.PASSWORD_HASH).setNull(STAFF_USER.SECOND_FACTOR_SECRET).setNull(STAFF_USER.LAST_CODE_STEP)
				.set(STAFF_USER.UPDATED_AT, OffsetDateTime.now()).where(STAFF_USER.ID.eq(id)).execute();
	}

	private static StaffUser toStaff(StaffUserRecord row) {
		return new StaffUser(row.getId(), row.getEmail(), row.getName(), StaffStatus.valueOf(row.getStatus()),
				row.getPasswordHash(), row.getSecondFactorSecret(), row.getLastCodeStep());
	}

}
