package com.lookerservice.platform.ratelimits.internal.usecase;

import java.time.OffsetDateTime;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.platform.errors.ApiException;
import com.lookerservice.platform.ratelimits.internal.domain.HashedSubject;
import com.lookerservice.platform.ratelimits.internal.persistence.CounterRepository;
import com.lookerservice.platform.ratelimits.models.RateLimit;

@Component
public class CheckRateLimit {

	private final CounterRepository counters;

	public CheckRateLimit(CounterRepository counters) {
		this.counters = counters;
	}

	/** Has its own transaction, so a failed sign-in still counts. */
	@Transactional(propagation = Propagation.REQUIRES_NEW, noRollbackFor = ApiException.class)
	public void execute(RateLimit limit, String subject) {
		var now = OffsetDateTime.now();
		var attempts = counters.addAttempt(limit, HashedSubject.of(subject), now);
		if (attempts.exceed(limit)) {
			throw ApiException.tooManyRequests(attempts.timeLeft(now));
		}
	}

}
