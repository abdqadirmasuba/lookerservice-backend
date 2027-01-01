package com.lookerservice.identity.internal.usecase.cleanup;

import java.time.OffsetDateTime;
import java.util.concurrent.TimeUnit;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.identity.internal.persistence.OtpChallengeRepository;
import com.lookerservice.identity.internal.persistence.SessionRepository;

/** Clears out old codes, sign-ups that were never finished, and ended sessions. */
@Component
public class DeleteExpiredRecords {

	private final OtpChallengeRepository challenges;
	private final SessionRepository sessions;

	public DeleteExpiredRecords(OtpChallengeRepository challenges, SessionRepository sessions) {
		this.challenges = challenges;
		this.sessions = sessions;
	}

	@Scheduled(fixedDelay = 6, timeUnit = TimeUnit.HOURS)
	@Transactional
	public void execute() {
		var yesterday = OffsetDateTime.now().minusDays(1);
		challenges.deleteExpiredBefore(yesterday);
		sessions.deleteExpiredBefore(yesterday);
	}

}
