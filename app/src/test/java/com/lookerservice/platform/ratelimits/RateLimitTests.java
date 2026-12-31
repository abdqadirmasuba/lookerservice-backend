package com.lookerservice.platform.ratelimits;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.IntegrationTest;
import com.lookerservice.platform.errors.ApiException;
import com.lookerservice.platform.ratelimits.models.RateLimit;

/** Attempts are saved at once, so this test cleans up after itself. */
@IntegrationTest
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class RateLimitTests {

	private final String name = "test." + UUID.randomUUID();

	@Autowired
	RateLimitsApi limits;

	@Autowired
	JdbcClient jdbc;

	@AfterEach
	void cleanUp() {
		jdbc.sql("delete from ratelimits.counter where limit_name = ?").param(name).update();
	}

	@Test
	void blocksAfterTheLimitForThatSubjectOnly() {
		var limit = new RateLimit(name, 2, Duration.ofMinutes(5));
		limits.check(limit, "+256700000001");
		limits.check(limit, "+256700000001");

		assertThatExceptionOfType(ApiException.class).isThrownBy(() -> limits.check(limit, "+256700000001"))
				.satisfies(ex -> {
					assertThat(ex.getStatusCode().value()).isEqualTo(429);
					assertThat(Integer.parseInt(ex.getHeaders().getFirst("Retry-After"))).isBetween(1, 300);
				});
		assertThatCode(() -> limits.check(limit, "+256700000002")).doesNotThrowAnyException();
		assertThat(jdbc.sql("select count(*) from ratelimits.counter where subject like '%256700%'")
				.query(Integer.class).single()).isZero();
	}

	@Test
	void startsAgainWhenTheTimeIsOver() throws Exception {
		var limit = new RateLimit(name, 1, Duration.ofMillis(300));
		limits.check(limit, "a");
		Thread.sleep(400);
		assertThatCode(() -> limits.check(limit, "a")).doesNotThrowAnyException();
	}

	@Test
	void countsAttemptsMadeAtTheSameTime() throws Exception {
		var limit = new RateLimit(name, 5, Duration.ofMinutes(5));
		Callable<Boolean> attempt = () -> {
			try {
				limits.check(limit, "a");
				return true;
			}
			catch (ApiException ex) {
				return false;
			}
		};
		try (var threads = Executors.newFixedThreadPool(8)) {
			int allowed = 0;
			for (var result : threads.invokeAll(IntStream.range(0, 20).mapToObj(i -> attempt).toList())) {
				allowed += result.get() ? 1 : 0;
			}
			assertThat(allowed).isEqualTo(5);
		}
	}

}
