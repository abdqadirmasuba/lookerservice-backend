package com.lookerservice.platform.security;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import com.lookerservice.platform.security.models.AccessToken;
import com.lookerservice.platform.security.models.Account;

/** Creates access tokens, and tells any module who is making the current request. */
public interface SecurityApi {

	/** Only identity calls this, after a successful sign-in. The longer session behind the token belongs to it. */
	AccessToken tokenForUser(UUID userId, UUID sessionId);

	/**
	 * Only staff calls this, after a successful sign-in.
	 *
	 * @param permissions codes such as {@code catalog.write}, checked with {@code hasAuthority('catalog.write')}
	 */
	AccessToken tokenForStaff(UUID staffId, UUID sessionId, Set<String> permissions);

	/** Empty for a visitor on an open page. */
	Optional<Account> currentAccount();

	/** Use where sign-in is required. A visitor gets a 401 response. */
	Account requireAccount();

}
