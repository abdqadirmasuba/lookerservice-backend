package com.lookerservice.identity.internal.domain;

/** The account is new when this Google sign-in created it, so the client can ask the user to check their name. */
public record GoogleSignIn(SignedIn signedIn, boolean newAccount) {
}
