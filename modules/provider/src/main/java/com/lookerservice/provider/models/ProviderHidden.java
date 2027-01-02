package com.lookerservice.provider.models;

import java.util.UUID;

/** Published when clients can no longer see a provider. */
public record ProviderHidden(UUID providerId) {
}
