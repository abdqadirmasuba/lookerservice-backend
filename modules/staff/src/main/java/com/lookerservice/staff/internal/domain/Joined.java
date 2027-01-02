package com.lookerservice.staff.internal.domain;

/** The result of accepting an invitation. */
public record Joined(SignedIn signedIn, RecoveryCodes recoveryCodes) {
}
