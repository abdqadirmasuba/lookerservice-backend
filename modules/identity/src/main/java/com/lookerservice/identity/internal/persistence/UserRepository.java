package com.lookerservice.identity.internal.persistence;

import static com.lookerservice.identity.internal.persistence.db.Tables.USER;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

import org.jooq.Condition;
import org.jooq.DSLContext;
import org.jooq.TableField;
import org.springframework.stereotype.Repository;

import com.lookerservice.identity.internal.domain.Contact;
import com.lookerservice.identity.internal.domain.ContactKind;
import com.lookerservice.identity.internal.domain.NewUser;
import com.lookerservice.identity.internal.domain.PersonName;
import com.lookerservice.identity.internal.domain.User;
import com.lookerservice.identity.internal.persistence.db.tables.records.UserRecord;

/** Finds only active users. */
@Repository
public class UserRepository {

	private final DSLContext db;

	public UserRepository(DSLContext db) {
		this.db = db;
	}

	public Optional<User> find(UUID id) {
		return findOne(USER.ID.eq(id));
	}

	public Optional<User> find(Contact contact) {
		return findOne(column(contact.kind()).eq(contact.value()));
	}

	public Optional<User> findByGoogleId(String googleId) {
		return findOne(USER.GOOGLE_ID.eq(googleId));
	}

	public User add(NewUser user) {
		return toUser(db.insertInto(USER)
				.set(USER.EMAIL, user.email())
				.set(USER.PHONE, user.phone())
				.set(USER.PASSWORD_HASH, user.passwordHash())
				.set(USER.GOOGLE_ID, user.googleId())
				.set(USER.FIRST_NAME, user.firstName())
				.set(USER.LAST_NAME, user.lastName())
				.set(USER.STATUS, "ACTIVE")
				.set(USER.VERIFIED_AT, OffsetDateTime.now())
				.returning().fetchSingle());
	}

	public void changeName(UUID id, PersonName name) {
		db.update(USER).set(USER.FIRST_NAME, name.first()).set(USER.LAST_NAME, name.last())
				.set(USER.UPDATED_AT, OffsetDateTime.now()).where(USER.ID.eq(id)).execute();
	}

	public void changePassword(UUID id, String passwordHash) {
		change(id, USER.PASSWORD_HASH, passwordHash);
	}

	public void changeContact(UUID id, Contact contact) {
		change(id, column(contact.kind()), contact.value());
	}

	public void linkGoogle(UUID id, String googleId) {
		change(id, USER.GOOGLE_ID, googleId);
	}

	/** Keeps the row, because other modules refer to its ID, but nothing that says who it was. */
	public void erase(UUID id) {
		var now = OffsetDateTime.now();
		db.update(USER)
				.setNull(USER.EMAIL).setNull(USER.PHONE).setNull(USER.PASSWORD_HASH).setNull(USER.GOOGLE_ID)
				.set(USER.FIRST_NAME, "Deleted").setNull(USER.LAST_NAME)
				.set(USER.STATUS, "DELETED").set(USER.DELETED_AT, now).set(USER.UPDATED_AT, now)
				.where(USER.ID.eq(id)).execute();
	}

	private void change(UUID id, TableField<UserRecord, String> column, String value) {
		db.update(USER).set(column, value).set(USER.UPDATED_AT, OffsetDateTime.now()).where(USER.ID.eq(id)).execute();
	}

	private Optional<User> findOne(Condition which) {
		return db.selectFrom(USER).where(which, USER.STATUS.eq("ACTIVE")).fetchOptional(UserRepository::toUser);
	}

	private static TableField<UserRecord, String> column(ContactKind kind) {
		return kind == ContactKind.EMAIL ? USER.EMAIL : USER.PHONE;
	}

	private static User toUser(UserRecord row) {
		return new User(row.getId(), row.getEmail(), row.getPhone(), row.getPasswordHash(), row.getGoogleId(),
				row.getFirstName(), row.getLastName());
	}

}
