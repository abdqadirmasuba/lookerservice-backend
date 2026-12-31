package com.lookerservice.platform.security.models;

import java.util.UUID;

/** Who is signed in. */
public record Account(AccountKind kind, UUID id, UUID sessionId) {
}
