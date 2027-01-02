package com.lookerservice.offering.models;

/**
 * In whole Ugandan shillings.
 *
 * @param from null on request
 * @param to only for a range
 * @param unit null when they did not say
 */
public record Price(PriceType type, Long from, Long to, PriceUnit unit) {

	public static final Price ON_REQUEST = new Price(PriceType.ON_REQUEST, null, null, null);

}
