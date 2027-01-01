package com.lookerservice.identity.internal.domain;

/** What someone filled in, waiting for their code. */
public record PendingSignUp(String passwordHash, PersonName name) {
}
