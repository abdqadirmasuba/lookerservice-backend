package com.lookerservice.catalog.internal.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

record ServiceGroupRequest(@NotBlank @Size(max = 100) String name, @NotBlank @Size(max = 50) String icon,
		@NotNull Integer sortOrder) {
}
