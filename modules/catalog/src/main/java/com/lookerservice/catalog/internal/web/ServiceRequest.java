package com.lookerservice.catalog.internal.web;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

record ServiceRequest(@NotNull UUID groupId, @NotBlank @Size(max = 100) String name, @NotNull Boolean permitRequired) {
}
