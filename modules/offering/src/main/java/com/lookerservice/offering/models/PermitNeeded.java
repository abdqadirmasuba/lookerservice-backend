package com.lookerservice.offering.models;

import java.util.UUID;

/** Published when a provider that is already approved adds a service that needs a trade permit. */
public record PermitNeeded(UUID providerId, UUID offeredServiceId) {
}
