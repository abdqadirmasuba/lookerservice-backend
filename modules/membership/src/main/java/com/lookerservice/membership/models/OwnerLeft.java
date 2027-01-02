package com.lookerservice.membership.models;

/** Published when an owner deleted their account, so nobody owns this any more. */
public record OwnerLeft(ProfileRef profile) {
}
