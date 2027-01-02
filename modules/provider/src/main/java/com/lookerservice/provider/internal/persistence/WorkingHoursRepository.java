package com.lookerservice.provider.internal.persistence;

import static com.lookerservice.provider.internal.persistence.db.Tables.WORKING_HOURS;

import java.time.DayOfWeek;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.jooq.DSLContext;
import org.springframework.stereotype.Repository;

import com.lookerservice.provider.models.WorkingDay;

@Repository
public class WorkingHoursRepository {

	private final DSLContext db;

	public WorkingHoursRepository(DSLContext db) {
		this.db = db;
	}

	/** Monday first. Leaves out providers without any. */
	public Map<UUID, List<WorkingDay>> find(Collection<UUID> providerIds) {
		return db.selectFrom(WORKING_HOURS).where(WORKING_HOURS.PROVIDER_ID.in(providerIds))
				.orderBy(WORKING_HOURS.WEEKDAY)
				.fetchGroups(WORKING_HOURS.PROVIDER_ID, row -> new WorkingDay(DayOfWeek.of(row.getWeekday()),
						row.getOpensAt(), row.getClosesAt(), row.getByAppointment()));
	}

	/** Replaces all days. */
	public void save(UUID providerId, Collection<WorkingDay> days) {
		delete(providerId);
		db.batchInsert(days.stream().map(day -> {
			var row = db.newRecord(WORKING_HOURS);
			row.setProviderId(providerId);
			row.setWeekday(day.day().getValue());
			row.setOpensAt(day.opensAt());
			row.setClosesAt(day.closesAt());
			row.setByAppointment(day.byAppointment());
			return row;
		}).toList()).execute();
	}

	public void delete(UUID providerId) {
		db.deleteFrom(WORKING_HOURS).where(WORKING_HOURS.PROVIDER_ID.eq(providerId)).execute();
	}

}
