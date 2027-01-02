package com.lookerservice.catalog.internal.domain;

import java.util.UUID;

/** @param icon the name of an icon that the website and app know */
public record ServiceGroup(UUID id, String name, String slug, String icon, int sortOrder) {
}
