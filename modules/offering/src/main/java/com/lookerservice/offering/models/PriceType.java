package com.lookerservice.offering.models;

public enum PriceType {
	/** Always {@code from}. */
	FIXED,
	/** At least {@code from}. */
	STARTING_FROM,
	/** Between {@code from} and {@code to}. */
	RANGE,
	/** No price is shown. */
	ON_REQUEST
}
