package com.lookerservice.geo.internal.web;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** @param districtId leave out to add a district */
record AddAreaRequest(UUID districtId, @NotBlank @Size(max = 100) String name, @NotNull Double latitude,
		@NotNull Double longitude) {
}
