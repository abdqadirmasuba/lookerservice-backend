package com.lookerservice.platform.audit.internal.domain;

import java.util.UUID;

/** Who did it, and from where. The ID and IP address can be null. */
public record Actor(ActorKind kind, UUID id, String ip) {
}
