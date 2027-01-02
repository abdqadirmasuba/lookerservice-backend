package com.lookerservice.geo;

import java.util.Optional;
import java.util.UUID;

import com.lookerservice.geo.models.AreaDetails;
import com.lookerservice.geo.models.GeoPoint;

/** Finds districts and areas for other modules. */
public interface GeoApi {

	/** Also finds areas that are no longer offered, because old records still name them. */
	Optional<AreaDetails> findArea(UUID areaId);

	/** The area someone means with a map pin. Empty when the pin is far from every area we cover. */
	Optional<AreaDetails> findNearestArea(GeoPoint pin);

}
