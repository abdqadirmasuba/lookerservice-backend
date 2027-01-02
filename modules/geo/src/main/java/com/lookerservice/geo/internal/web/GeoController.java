package com.lookerservice.geo.internal.web;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.lookerservice.geo.internal.usecase.FindNearestArea;
import com.lookerservice.geo.internal.usecase.ListDistricts;
import com.lookerservice.geo.models.AreaDetails;
import com.lookerservice.geo.models.GeoPoint;
import com.lookerservice.platform.errors.ApiException;

@RestController
@RequestMapping("/api/public/geo")
class GeoController {

	private final ListDistricts listDistricts;
	private final FindNearestArea findNearestArea;

	GeoController(ListDistricts listDistricts, FindNearestArea findNearestArea) {
		this.listDistricts = listDistricts;
		this.findNearestArea = findNearestArea;
	}

	@GetMapping("/districts")
	List<DistrictResponse> districts() {
		return listDistricts.execute(false).stream().map(DistrictResponse::of).toList();
	}

	/** A POST, so that nobody's location ends up in a web address or a server log. */
	@PostMapping("/nearest-area")
	AreaDetails nearestArea(@Valid @RequestBody PinRequest request) {
		return findNearestArea.execute(new GeoPoint(request.latitude(), request.longitude()))
				.orElseThrow(() -> ApiException.notFound("area_not_covered", "We do not cover this place yet."));
	}

}
