package com.lookerservice.geo.internal;

import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.lookerservice.geo.GeoApi;
import com.lookerservice.geo.internal.usecase.FindArea;
import com.lookerservice.geo.internal.usecase.FindNearestArea;
import com.lookerservice.geo.models.AreaDetails;
import com.lookerservice.geo.models.GeoPoint;

@Component
class GeoApiImpl implements GeoApi {

	private final FindArea findArea;
	private final FindNearestArea findNearestArea;

	GeoApiImpl(FindArea findArea, FindNearestArea findNearestArea) {
		this.findArea = findArea;
		this.findNearestArea = findNearestArea;
	}

	@Override
	public Optional<AreaDetails> findArea(UUID areaId) {
		return findArea.execute(areaId);
	}

	@Override
	public Optional<AreaDetails> findNearestArea(GeoPoint pin) {
		return findNearestArea.execute(pin);
	}

}
