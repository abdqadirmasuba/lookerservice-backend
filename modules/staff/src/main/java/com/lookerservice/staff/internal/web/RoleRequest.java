package com.lookerservice.staff.internal.web;

import java.util.Set;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** @param permissions codes from {@code GET /api/admin/permissions}; can be empty */
record RoleRequest(@NotBlank @Size(max = 100) String name, @NotNull Set<@NotBlank String> permissions) {
}
