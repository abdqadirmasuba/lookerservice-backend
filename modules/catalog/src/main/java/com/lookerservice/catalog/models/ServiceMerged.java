package com.lookerservice.catalog.models;

import java.util.UUID;

/** Published when one service replaces another. Move everything from the first to the second. */
public record ServiceMerged(UUID fromServiceId, UUID intoServiceId) {
}
