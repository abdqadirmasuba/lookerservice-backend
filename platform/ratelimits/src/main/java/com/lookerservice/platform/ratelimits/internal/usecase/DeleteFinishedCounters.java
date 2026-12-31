package com.lookerservice.platform.ratelimits.internal.usecase;

import java.time.OffsetDateTime;
import java.util.concurrent.TimeUnit;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.platform.ratelimits.internal.persistence.CounterRepository;

@Component
public class DeleteFinishedCounters {

	private final CounterRepository counters;

	public DeleteFinishedCounters(CounterRepository counters) {
		this.counters = counters;
	}

	@Scheduled(fixedDelay = 1, timeUnit = TimeUnit.HOURS)
	@Transactional
	public void execute() {
		counters.deleteFinished(OffsetDateTime.now());
	}

}
