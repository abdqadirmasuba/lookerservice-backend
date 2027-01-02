package com.lookerservice.geo.internal.usecase;

import java.util.Comparator;
import java.util.Optional;

import org.springframework.stereotype.Component;

import com.lookerservice.geo.models.AreaDetails;
import com.lookerservice.geo.models.GeoPoint;

@Component
public class FindNearestArea {

	/** Farther than this from every centre, we do not guess. */
	private static final double FARTHEST_KM = 15;

	private final ListDistricts listDistricts;
	private final FindArea findArea;

	public FindNearestArea(ListDistricts listDistricts, FindArea findArea) {
		this.listDistricts = listDistricts;
		this.findArea = findArea;
	}

	/** There are few enough areas to compare them all. */
	public Optional<AreaDetails> execute(GeoPoint pin) {
		return listDistricts.execute(false).stream()
				.flatMap(district -> district.areas().stream())
				.filter(area -> area.centre().distanceKm(pin) <= FARTHEST_KM)
				.min(Comparator.comparingDouble(area -> area.centre().distanceKm(pin)))
				.flatMap(area -> findArea.execute(area.id()));
	}

}
