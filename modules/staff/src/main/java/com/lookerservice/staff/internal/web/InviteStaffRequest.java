package com.lookerservice.staff.internal.web;

import java.util.Set;
import java.util.UUID;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

record InviteStaffRequest(@NotBlank @Email @Size(max = 254) String email, @NotBlank @Size(max = 100) String name,
		@NotEmpty Set<@NotNull UUID> roleIds) {
}
