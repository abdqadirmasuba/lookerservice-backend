package com.lookerservice.staff.internal.usecase.cleanup;

import java.util.concurrent.TimeUnit;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.staff.internal.persistence.EmailLinkRepository;
import com.lookerservice.staff.internal.persistence.PendingSignInRepository;
import com.lookerservice.staff.internal.persistence.SessionRepository;

@Component
public class DeleteExpiredRecords {

	private final EmailLinkRepository links;
	private final PendingSignInRepository signIns;
	private final SessionRepository sessions;

	public DeleteExpiredRecords(EmailLinkRepository links, PendingSignInRepository signIns,
			SessionRepository sessions) {
		this.links = links;
		this.signIns = signIns;
		this.sessions = sessions;
	}

	@Scheduled(fixedDelay = 6, timeUnit = TimeUnit.HOURS)
	@Transactional
	public void execute() {
		links.deleteExpired();
		signIns.deleteExpired();
		sessions.deleteExpired();
	}

}
