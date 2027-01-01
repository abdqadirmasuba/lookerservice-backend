package com.lookerservice.identity.models;

import java.util.UUID;

/** Published when a user adds or changes their phone number. */
public record UserPhoneChanged(UUID userId) {
}
