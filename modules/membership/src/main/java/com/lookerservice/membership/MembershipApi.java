package com.lookerservice.membership;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

import com.lookerservice.membership.models.ProfileRef;

/** Knows who manages which provider or company. */
public interface MembershipApi {

	/** Answers with an error when this person already owns something. Call it in the transaction that creates it. */
	void addOwner(UUID userId, ProfileRef profile);

	/** An account owns at most one individual, business or company. */
	Optional<ProfileRef> findOwned(UUID userId);

	/**
	 * Whether this person manages at least one of these. For a business inside a company, pass both the business and
	 * the company, because a company's managers manage all of its businesses.
	 */
	boolean canManage(UUID userId, Collection<ProfileRef> profiles);

	/** For when the provider or company itself is gone. Its owner can then register again. */
	void endAll(ProfileRef profile);

}
