package com.lookerservice.geo.internal.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

record ChangeAreaRequest(@NotBlank @Size(max = 100) String name, @NotNull Double latitude, @NotNull Double longitude,
		@NotNull Boolean active) {
}
