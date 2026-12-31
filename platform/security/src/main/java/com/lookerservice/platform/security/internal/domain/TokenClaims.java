package com.lookerservice.platform.security.internal.domain;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;

import com.lookerservice.platform.security.models.Account;
import com.lookerservice.platform.security.models.AccountKind;

/** The one place that knows what is written inside a token. */
public final class TokenClaims {

	public static final String ISSUER = "lookerservice";

	private static final String KIND = "kind";
	private static final String SESSION = "sid";
	private static final String PERMISSIONS = "permissions";

	private TokenClaims() {
	}

	public static JwtClaimsSet write(Account account, Set<String> permissions, Instant from, Instant until) {
		return JwtClaimsSet.builder()
				.issuer(ISSUER)
				.subject(account.id().toString())
				.issuedAt(from)
				.expiresAt(until)
				.claim(KIND, account.kind().name())
				.claim(SESSION, account.sessionId().toString())
				.claim(PERMISSIONS, List.copyOf(permissions))
				.build();
	}

	public static Account account(Jwt token) {
		return new Account(AccountKind.valueOf(token.getClaimAsString(KIND)), UUID.fromString(token.getSubject()),
				UUID.fromString(token.getClaimAsString(SESSION)));
	}

	public static List<String> permissions(Jwt token) {
		return token.getClaimAsStringList(PERMISSIONS);
	}

}
