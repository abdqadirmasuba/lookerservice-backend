package com.lookerservice.provider.internal.web;

import java.util.UUID;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import com.lookerservice.geo.models.GeoPoint;

record LocationRequest(@NotNull UUID areaId, @Size(max = 200) String address, GeoPoint pin,
		@NotNull @Min(0) @Max(500) Integer travelRadiusKm) {
}
