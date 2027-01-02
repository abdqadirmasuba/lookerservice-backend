package com.lookerservice.provider.models;

import java.util.UUID;

/** Published when a provider is gone for good, or its draft was thrown away. Delete what belongs to it. */
public record ProviderClosed(UUID providerId) {
}
