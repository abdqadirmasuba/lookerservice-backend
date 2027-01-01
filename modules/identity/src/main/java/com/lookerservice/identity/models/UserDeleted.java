package com.lookerservice.identity.models;

import java.util.UUID;

/** Published when a user deletes their account. */
public record UserDeleted(UUID userId) {
}
