package com.lookerservice.offering.internal.web;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import com.lookerservice.offering.internal.domain.ServiceEdit;
import com.lookerservice.offering.models.Price;

/**
 * @param price left out means on request
 * @param active left out means yes
 * @param portfolio all photos and videos in the right order, also those that were saved before
 */
record SaveServiceRequest(@Size(max = 1000) String description, @Valid PriceRequest price, Boolean active,
		@NotNull @Size(max = 10) List<@NotNull @Valid PortfolioItemRequest> portfolio) {

	ServiceEdit toEdit() {
		return new ServiceEdit(description, price == null ? Price.ON_REQUEST : price.toPrice(), !Boolean.FALSE.equals(active),
				portfolio.stream().map(PortfolioItemRequest::toEntry).toList());
	}

}
