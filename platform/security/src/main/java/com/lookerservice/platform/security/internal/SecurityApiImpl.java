package com.lookerservice.platform.security.internal;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.stereotype.Component;

import com.lookerservice.platform.security.SecurityApi;
import com.lookerservice.platform.security.internal.usecase.FindCurrentAccount;
import com.lookerservice.platform.security.internal.usecase.IssueAccessToken;
import com.lookerservice.platform.security.models.AccessToken;
import com.lookerservice.platform.security.models.Account;
import com.lookerservice.platform.security.models.AccountKind;

@Component
class SecurityApiImpl implements SecurityApi {

	private final IssueAccessToken issueAccessToken;
	private final FindCurrentAccount findCurrentAccount;

	SecurityApiImpl(IssueAccessToken issueAccessToken, FindCurrentAccount findCurrentAccount) {
		this.issueAccessToken = issueAccessToken;
		this.findCurrentAccount = findCurrentAccount;
	}

	@Override
	public AccessToken tokenForUser(UUID userId, UUID sessionId) {
		return issueAccessToken.execute(new Account(AccountKind.USER, userId, sessionId), Set.of());
	}

	@Override
	public AccessToken tokenForStaff(UUID staffId, UUID sessionId, Set<String> permissions) {
		return issueAccessToken.execute(new Account(AccountKind.STAFF, staffId, sessionId), permissions);
	}

	@Override
	public Optional<Account> currentAccount() {
		return findCurrentAccount.execute();
	}

	@Override
	public Account requireAccount() {
		return findCurrentAccount.execute()
				.orElseThrow(() -> new AuthenticationCredentialsNotFoundException("Nobody is signed in"));
	}

}
