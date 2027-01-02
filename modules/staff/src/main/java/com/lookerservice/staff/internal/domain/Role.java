package com.lookerservice.staff.internal.domain;

import java.util.Set;
import java.util.UUID;

/** @param allPermissions true only for the super admin role, which cannot be changed */
public record Role(UUID id, String name, boolean allPermissions, Set<String> permissions) {
}
