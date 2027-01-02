package com.lookerservice.provider.internal.web;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import com.lookerservice.provider.internal.domain.RegistrationKind;

record RegisterRequest(@NotNull RegistrationKind kind, @NotBlank @Size(max = 100) String name,
		@Size(max = 1000) String about, UUID photoId, @Size(max = 200) String legalName) {
}
