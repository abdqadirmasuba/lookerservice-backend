package com.lookerservice.platform.settings.internal.persistence;

import static com.lookerservice.platform.settings.internal.persistence.db.Tables.SETTING;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.jooq.DSLContext;
import org.springframework.stereotype.Repository;

/** Holds only the settings that staff have changed. */
@Repository
public class SettingRepository {

	private final DSLContext db;

	public SettingRepository(DSLContext db) {
		this.db = db;
	}

	public Optional<String> findValue(String key) {
		return db.select(SETTING.VALUE).from(SETTING).where(SETTING.KEY.eq(key)).fetchOptional(SETTING.VALUE);
	}

	public Map<String, String> findAllValues() {
		return db.selectFrom(SETTING).fetchMap(SETTING.KEY, SETTING.VALUE);
	}

	public void save(String key, String value, UUID staffId) {
		db.insertInto(SETTING)
				.set(SETTING.KEY, key)
				.set(SETTING.VALUE, value)
				.set(SETTING.UPDATED_BY, staffId)
				.onConflict(SETTING.KEY)
				.doUpdate()
				.set(SETTING.VALUE, value)
				.set(SETTING.UPDATED_BY, staffId)
				.set(SETTING.UPDATED_AT, OffsetDateTime.now())
				.execute();
	}

}
