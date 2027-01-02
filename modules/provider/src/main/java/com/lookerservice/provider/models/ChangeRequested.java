package com.lookerservice.provider.models;

import java.util.UUID;

import com.lookerservice.membership.models.ProfileRef;

/** Published when an approved provider or company asks for a new name or place, which needs a review first. */
public record ChangeRequested(ProfileRef profile, UUID changeId) {
}
