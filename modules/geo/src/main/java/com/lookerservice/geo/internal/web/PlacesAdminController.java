package com.lookerservice.geo.internal.web;

import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.lookerservice.geo.internal.usecase.AddArea;
import com.lookerservice.geo.internal.usecase.ChangeArea;
import com.lookerservice.geo.internal.usecase.ListDistricts;
import com.lookerservice.geo.models.GeoPoint;

@RestController
@RequestMapping("/api/admin/places")
class PlacesAdminController {

	private final ListDistricts listDistricts;
	private final AddArea addArea;
	private final ChangeArea changeArea;

	PlacesAdminController(ListDistricts listDistricts, AddArea addArea, ChangeArea changeArea) {
		this.listDistricts = listDistricts;
		this.addArea = addArea;
		this.changeArea = changeArea;
	}

	@GetMapping
	@PreAuthorize("hasAuthority('places.write')")
	List<DistrictResponse> all() {
		return listDistricts.execute(true).stream().map(DistrictResponse::of).toList();
	}

	@PostMapping
	@PreAuthorize("hasAuthority('places.write')")
	@ResponseStatus(HttpStatus.CREATED)
	AreaResponse add(@Valid @RequestBody AddAreaRequest request) {
		return AreaResponse.of(addArea.execute(request.districtId(), request.name(),
				new GeoPoint(request.latitude(), request.longitude())));
	}

	@PutMapping("/{id}")
	@PreAuthorize("hasAuthority('places.write')")
	AreaResponse change(@PathVariable UUID id, @Valid @RequestBody ChangeAreaRequest request) {
		return AreaResponse.of(changeArea.execute(id, request.name(),
				new GeoPoint(request.latitude(), request.longitude()), request.active()));
	}

}
