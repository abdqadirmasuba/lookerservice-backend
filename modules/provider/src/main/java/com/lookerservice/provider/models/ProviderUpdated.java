package com.lookerservice.provider.models;

import java.util.UUID;

/** Published when something about a listed provider changed. */
public record ProviderUpdated(UUID providerId) {
}
