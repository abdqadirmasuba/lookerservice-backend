package com.lookerservice.provider.internal.domain;

import java.time.OffsetDateTime;

import com.lookerservice.provider.models.HoldType;

/** @param reason can be null */
public record Hold(HoldType type, String reason, OffsetDateTime placedAt) {
}
