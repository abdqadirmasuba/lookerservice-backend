package com.lookerservice.platform.notifications.internal.persistence;

import static com.lookerservice.platform.notifications.internal.persistence.db.Tables.DEVICE;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import org.jooq.DSLContext;
import org.springframework.stereotype.Repository;

@Repository
public class DeviceRepository {

	private final DSLContext db;

	public DeviceRepository(DSLContext db) {
		this.db = db;
	}

	public List<String> findPushTokens(UUID userId) {
		return db.select(DEVICE.PUSH_TOKEN).from(DEVICE).where(DEVICE.USER_ID.eq(userId)).fetch(DEVICE.PUSH_TOKEN);
	}

	/** A phone belongs to whoever signed in on it last. */
	public void save(UUID userId, String pushToken) {
		db.insertInto(DEVICE)
				.set(DEVICE.USER_ID, userId)
				.set(DEVICE.PUSH_TOKEN, pushToken)
				.onConflict(DEVICE.PUSH_TOKEN)
				.doUpdate()
				.set(DEVICE.USER_ID, userId)
				.set(DEVICE.UPDATED_AT, OffsetDateTime.now())
				.execute();
	}

	public void delete(UUID userId, String pushToken) {
		db.deleteFrom(DEVICE).where(DEVICE.PUSH_TOKEN.eq(pushToken), DEVICE.USER_ID.eq(userId)).execute();
	}

	public void deleteAll(UUID userId) {
		db.deleteFrom(DEVICE).where(DEVICE.USER_ID.eq(userId)).execute();
	}

}
