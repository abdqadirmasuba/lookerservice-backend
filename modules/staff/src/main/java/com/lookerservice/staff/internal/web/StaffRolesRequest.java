package com.lookerservice.staff.internal.web;

import java.util.Set;
import java.util.UUID;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

record StaffRolesRequest(@NotEmpty Set<@NotNull UUID> roleIds) {
}
