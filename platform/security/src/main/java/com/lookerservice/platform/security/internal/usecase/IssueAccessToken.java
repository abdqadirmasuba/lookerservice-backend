package com.lookerservice.platform.security.internal.usecase;

import java.time.Instant;
import java.util.Set;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

import com.lookerservice.platform.security.internal.config.SecurityProperties;
import com.lookerservice.platform.security.internal.domain.TokenClaims;
import com.lookerservice.platform.security.models.AccessToken;
import com.lookerservice.platform.security.models.Account;

@Component
public class IssueAccessToken {

	private final JwtEncoder encoder;
	private final SecurityProperties properties;

	public IssueAccessToken(JwtEncoder encoder, SecurityProperties properties) {
		this.encoder = encoder;
		this.properties = properties;
	}

	public AccessToken execute(Account account, Set<String> permissions) {
		var now = Instant.now();
		var claims = TokenClaims.write(account, permissions, now, now.plus(properties.accessTokenLifetime()));
		var token = encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims));
		return new AccessToken(token.getTokenValue(), token.getExpiresAt());
	}

}
