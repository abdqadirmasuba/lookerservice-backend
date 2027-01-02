package com.lookerservice.membership.internal.persistence;

import static com.lookerservice.membership.internal.persistence.db.Tables.MANAGER;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

import org.jooq.Condition;
import org.jooq.DSLContext;
import org.jooq.impl.DSL;
import org.springframework.stereotype.Repository;

import com.lookerservice.membership.internal.domain.ManagerRole;
import com.lookerservice.membership.models.ProfileRef;
import com.lookerservice.membership.models.ProfileType;

@Repository
public class ManagerRepository {

	private final DSLContext db;

	public ManagerRepository(DSLContext db) {
		this.db = db;
	}

	/** @return false when this person already owns something, or this already has an owner */
	public boolean addOwner(UUID userId, ProfileRef profile) {
		return db.insertInto(MANAGER)
				.set(MANAGER.USER_ID, userId)
				.set(MANAGER.PROFILE_TYPE, profile.type().name())
				.set(MANAGER.PROFILE_ID, profile.id())
				.set(MANAGER.ROLE, ManagerRole.OWNER.name())
				.onConflictDoNothing()
				.execute() == 1;
	}

	public Optional<ProfileRef> findOwned(UUID userId) {
		return db.select(MANAGER.PROFILE_TYPE, MANAGER.PROFILE_ID).from(MANAGER)
				.where(MANAGER.USER_ID.eq(userId), MANAGER.ROLE.eq(ManagerRole.OWNER.name()), MANAGER.ENDED_AT.isNull())
				.fetchOptional(row -> new ProfileRef(ProfileType.valueOf(row.value1()), row.value2()));
	}

	public boolean managesAny(UUID userId, Collection<ProfileRef> profiles) {
		var any = DSL.or(profiles.stream().map(ManagerRepository::is).toList());
		return db.fetchExists(MANAGER, MANAGER.USER_ID.eq(userId), MANAGER.ENDED_AT.isNull(), any);
	}

	/** @return false when nobody managed it */
	public boolean endAll(ProfileRef profile) {
		return end(is(profile));
	}

	/** @return false when this person managed nothing */
	public boolean endAll(UUID userId) {
		return end(MANAGER.USER_ID.eq(userId));
	}

	private boolean end(Condition which) {
		var now = OffsetDateTime.now();
		return db.update(MANAGER).set(MANAGER.ENDED_AT, now).set(MANAGER.UPDATED_AT, now)
				.where(which, MANAGER.ENDED_AT.isNull()).execute() > 0;
	}

	private static Condition is(ProfileRef profile) {
		return MANAGER.PROFILE_TYPE.eq(profile.type().name()).and(MANAGER.PROFILE_ID.eq(profile.id()));
	}

}
