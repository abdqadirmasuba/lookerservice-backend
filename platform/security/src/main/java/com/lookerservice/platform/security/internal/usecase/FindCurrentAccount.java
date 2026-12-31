package com.lookerservice.platform.security.internal.usecase;

import java.util.Optional;

import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import com.lookerservice.platform.security.internal.domain.TokenClaims;
import com.lookerservice.platform.security.models.Account;

@Component
public class FindCurrentAccount {

	public Optional<Account> execute() {
		return SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken signedIn
				? Optional.of(TokenClaims.account(signedIn.getToken()))
				: Optional.empty();
	}

}
