package com.lookerservice.platform.ratelimits.internal.persistence;

import static com.lookerservice.platform.ratelimits.internal.persistence.db.Tables.COUNTER;

import java.time.OffsetDateTime;

import org.jooq.DSLContext;
import org.jooq.impl.DSL;
import org.springframework.stereotype.Repository;

import com.lookerservice.platform.ratelimits.internal.domain.Attempts;
import com.lookerservice.platform.ratelimits.internal.domain.HashedSubject;
import com.lookerservice.platform.ratelimits.models.RateLimit;

@Repository
public class CounterRepository {

	private final DSLContext db;

	public CounterRepository(DSLContext db) {
		this.db = db;
	}

	/** Adds one attempt. It is a single statement, so attempts made at the same moment are all counted. */
	public Attempts addAttempt(RateLimit limit, HashedSubject subject, OffsetDateTime now) {
		var newEnd = now.plus(limit.per());
		var finished = COUNTER.ENDS_AT.le(now);
		var counter = db.insertInto(COUNTER)
				.set(COUNTER.LIMIT_NAME, limit.name())
				.set(COUNTER.SUBJECT, subject.value())
				.set(COUNTER.HITS, 1)
				.set(COUNTER.ENDS_AT, newEnd)
				.onConflict(COUNTER.LIMIT_NAME, COUNTER.SUBJECT)
				.doUpdate()
				.set(COUNTER.HITS, DSL.when(finished, 1).otherwise(COUNTER.HITS.plus(1)))
				.set(COUNTER.ENDS_AT, DSL.when(finished, newEnd).otherwise(COUNTER.ENDS_AT))
				.returning(COUNTER.HITS, COUNTER.ENDS_AT)
				.fetchSingle();
		return new Attempts(counter.getHits(), counter.getEndsAt());
	}

	public void deleteFinished(OffsetDateTime now) {
		db.deleteFrom(COUNTER).where(COUNTER.ENDS_AT.le(now)).execute();
	}

}
