package com.lookerservice.identity.internal.usecase.signin;

import java.time.OffsetDateTime;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.identity.internal.config.IdentityProperties;
import com.lookerservice.identity.internal.domain.RefreshToken;
import com.lookerservice.identity.internal.domain.SignedIn;
import com.lookerservice.identity.internal.persistence.SessionRepository;
import com.lookerservice.platform.errors.ApiException;
import com.lookerservice.platform.security.SecurityApi;

/** Swaps a refresh token for new tokens. Each refresh token is used once. */
@Component
public class RefreshSession {

	private final SessionRepository sessions;
	private final SecurityApi security;
	private final IdentityProperties properties;

	public RefreshSession(SessionRepository sessions, SecurityApi security, IdentityProperties properties) {
		this.sessions = sessions;
		this.security = security;
		this.properties = properties;
	}

	@Transactional(noRollbackFor = ApiException.class)
	public SignedIn execute(RefreshToken used) {
		var now = OffsetDateTime.now();
		var session = sessions.lock(used).filter(found -> found.isOpen(now)).orElseThrow(RefreshSession::ended);
		if (session.isReplayed(used, now)) {
			sessions.revoke(session.id());
			throw ended();
		}
		var next = RefreshToken.create();
		var expiresAt = now.plus(properties.sessionLifetime());
		sessions.replaceToken(session.id(), used, next, expiresAt);
		return new SignedIn(security.tokenForUser(session.userId(), session.id()), next, expiresAt);
	}

	private static ApiException ended() {
		return new ApiException(HttpStatus.UNAUTHORIZED, "session_ended", "Please sign in again.");
	}

}
