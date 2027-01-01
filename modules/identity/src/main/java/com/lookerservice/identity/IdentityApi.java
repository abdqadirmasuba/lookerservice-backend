package com.lookerservice.identity;

import java.util.Optional;
import java.util.UUID;

import com.lookerservice.identity.models.UserDetails;

/** Looks up users for other modules. Deleted users are never found. */
public interface IdentityApi {

	Optional<UserDetails> findUser(UUID userId);

	Optional<UserDetails> findUserByEmail(String email);

	/** Accepts the forms people type, such as 0700 000000 and +256700000000. */
	Optional<UserDetails> findUserByPhone(String phone);

}
