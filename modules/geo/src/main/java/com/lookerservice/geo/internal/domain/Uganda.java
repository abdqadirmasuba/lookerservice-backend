package com.lookerservice.geo.internal.domain;

import com.lookerservice.geo.models.GeoPoint;
import com.lookerservice.platform.errors.ApiException;

public final class Uganda {

	private Uganda() {
	}

	/** Catches swapped or mistyped coordinates. A rough box, so a few places just over the border pass too. */
	public static void checkContains(GeoPoint point) {
		if (point.latitude() < -1.5 || point.latitude() > 4.3 || point.longitude() < 29.5 || point.longitude() > 35.1) {
			throw ApiException.invalid("outside_uganda", "This point is not in Uganda.");
		}
	}

}
