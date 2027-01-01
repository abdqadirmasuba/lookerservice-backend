package com.lookerservice.identity.internal.usecase.signin;

import java.time.OffsetDateTime;
import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.identity.internal.config.IdentityProperties;
import com.lookerservice.identity.internal.domain.RefreshToken;
import com.lookerservice.identity.internal.domain.SignedIn;
import com.lookerservice.identity.internal.persistence.SessionRepository;
import com.lookerservice.platform.security.SecurityApi;

@Component
public class OpenSession {

	private final SessionRepository sessions;
	private final SecurityApi security;
	private final IdentityProperties properties;

	public OpenSession(SessionRepository sessions, SecurityApi security, IdentityProperties properties) {
		this.sessions = sessions;
		this.security = security;
		this.properties = properties;
	}

	/** @param device a name the user recognises, such as "Samsung A14"; can be null */
	@Transactional
	public SignedIn execute(UUID userId, String device) {
		var refreshToken = RefreshToken.create();
		var expiresAt = OffsetDateTime.now().plus(properties.sessionLifetime());
		var sessionId = sessions.add(userId, device, refreshToken, expiresAt);
		return new SignedIn(security.tokenForUser(userId, sessionId), refreshToken, expiresAt);
	}

}
