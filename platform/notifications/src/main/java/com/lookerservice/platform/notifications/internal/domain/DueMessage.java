package com.lookerservice.platform.notifications.internal.domain;

import java.util.UUID;

/** A waiting message whose time has come. Attempts are the ones already made. */
public record DueMessage(UUID id, int attempts, OutgoingMessage message) {
}
