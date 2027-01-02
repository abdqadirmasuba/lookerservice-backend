package com.lookerservice.offering.internal.web;

import jakarta.validation.constraints.NotNull;

import com.lookerservice.offering.models.Price;
import com.lookerservice.offering.models.PriceType;
import com.lookerservice.offering.models.PriceUnit;

record PriceRequest(@NotNull PriceType type, Long from, Long to, PriceUnit unit) {

	Price toPrice() {
		return new Price(type, from, to, unit);
	}

}
