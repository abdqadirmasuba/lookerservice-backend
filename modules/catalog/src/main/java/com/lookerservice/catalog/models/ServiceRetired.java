package com.lookerservice.catalog.models;

import java.util.UUID;

/** Published when a service is no longer offered and nothing replaces it. */
public record ServiceRetired(UUID serviceId) {
}
