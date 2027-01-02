package com.lookerservice.offering.models;

import java.util.UUID;

/** Published when something about the services of a provider changed, also when clients cannot see it yet. */
public record ServicesChanged(UUID providerId) {
}
