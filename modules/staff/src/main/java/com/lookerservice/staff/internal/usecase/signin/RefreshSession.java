package com.lookerservice.staff.internal.usecase.signin;

import java.time.OffsetDateTime;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.platform.errors.ApiException;
import com.lookerservice.platform.security.models.SecretToken;
import com.lookerservice.staff.internal.domain.SignedIn;
import com.lookerservice.staff.internal.persistence.SessionRepository;

/** Swaps a refresh token for new tokens. Each is used once, and the session still ends at its fixed time. */
@Component
public class RefreshSession {

	private final SessionRepository sessions;
	private final IssueStaffToken issueStaffToken;

	public RefreshSession(SessionRepository sessions, IssueStaffToken issueStaffToken) {
		this.sessions = sessions;
		this.issueStaffToken = issueStaffToken;
	}

	@Transactional(noRollbackFor = ApiException.class)
	public SignedIn execute(SecretToken used) {
		var now = OffsetDateTime.now();
		var session = sessions.lock(used).filter(found -> found.isOpen(now)).orElseThrow(RefreshSession::ended);
		if (session.isReplayed(used, now)) {
			sessions.revoke(session.id());
			throw ended();
		}
		var next = SecretToken.create();
		sessions.replaceToken(session.id(), used, next);
		return new SignedIn(issueStaffToken.execute(session.staffId(), session.id()), next, session.expiresAt());
	}

	private static ApiException ended() {
		return new ApiException(HttpStatus.UNAUTHORIZED, "session_ended", "Please sign in again.");
	}

}
