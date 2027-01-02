package com.lookerservice.staff.internal.usecase.signin;

import java.time.OffsetDateTime;
import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.platform.security.models.SecretToken;
import com.lookerservice.staff.internal.config.StaffProperties;
import com.lookerservice.staff.internal.domain.SignedIn;
import com.lookerservice.staff.internal.persistence.SessionRepository;

@Component
public class OpenSession {

	private final SessionRepository sessions;
	private final IssueStaffToken issueStaffToken;
	private final StaffProperties properties;

	public OpenSession(SessionRepository sessions, IssueStaffToken issueStaffToken, StaffProperties properties) {
		this.sessions = sessions;
		this.issueStaffToken = issueStaffToken;
		this.properties = properties;
	}

	@Transactional
	public SignedIn execute(UUID staffId) {
		var refreshToken = SecretToken.create();
		var expiresAt = OffsetDateTime.now().plus(properties.sessionLifetime());
		var sessionId = sessions.add(staffId, refreshToken, expiresAt);
		return new SignedIn(issueStaffToken.execute(staffId, sessionId), refreshToken, expiresAt);
	}

}
