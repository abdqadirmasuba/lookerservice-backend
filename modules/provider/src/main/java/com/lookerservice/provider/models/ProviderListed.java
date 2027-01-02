package com.lookerservice.provider.models;

import java.util.UUID;

/** Published when clients can see a provider, for the first time or again. */
public record ProviderListed(UUID providerId) {
}
