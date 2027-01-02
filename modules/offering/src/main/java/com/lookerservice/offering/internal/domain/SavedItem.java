package com.lookerservice.offering.internal.domain;

import java.util.UUID;

/** @param caption can be null */
public record SavedItem(UUID mediaId, String caption) {
}
