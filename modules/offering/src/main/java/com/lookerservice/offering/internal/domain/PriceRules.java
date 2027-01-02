package com.lookerservice.offering.internal.domain;

import com.lookerservice.offering.models.Price;
import com.lookerservice.platform.errors.ApiException;

public final class PriceRules {

	/** More than this is a typing mistake. */
	private static final long HIGHEST = 10_000_000_000L;

	private PriceRules() {
	}

	public static void check(Price price) {
		var valid = switch (price.type()) {
			case FIXED, STARTING_FROM -> isAmount(price.from()) && price.to() == null;
			case RANGE -> isAmount(price.from()) && isAmount(price.to()) && price.to() > price.from();
			case ON_REQUEST -> price.equals(Price.ON_REQUEST);
		};
		if (!valid) {
			throw ApiException.invalid("price_invalid",
					"Give one amount, or a lowest and a highest amount for a range, or none for a price on request.");
		}
	}

	private static boolean isAmount(Long amount) {
		return amount != null && amount > 0 && amount <= HIGHEST;
	}

}
