package com.lookerservice.identity.internal.usecase.signin;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.identity.internal.persistence.SessionRepository;
import com.lookerservice.platform.security.SecurityApi;

@Component
public class SignOut {

	private final SessionRepository sessions;
	private final SecurityApi security;

	public SignOut(SessionRepository sessions, SecurityApi security) {
		this.sessions = sessions;
		this.security = security;
	}

	@Transactional
	public void execute() {
		sessions.revoke(security.requireAccount().sessionId());
	}

}
