package com.lookerservice.offering.internal.usecase.service;

import java.util.UUID;

import org.springframework.stereotype.Component;

import com.lookerservice.catalog.CatalogApi;
import com.lookerservice.offering.internal.domain.OfferingLimits;
import com.lookerservice.offering.internal.usecase.access.CheckEditable;
import com.lookerservice.platform.ratelimits.RateLimitsApi;

/** For a service that is missing from the list. Staff decide about it. */
@Component
public class SuggestService {

	private final CheckEditable checkEditable;
	private final RateLimitsApi rateLimits;
	private final CatalogApi catalog;

	public SuggestService(CheckEditable checkEditable, RateLimitsApi rateLimits, CatalogApi catalog) {
		this.checkEditable = checkEditable;
		this.rateLimits = rateLimits;
		this.catalog = catalog;
	}

	public void execute(UUID providerId, String name) {
		checkEditable.execute(providerId);
		rateLimits.check(OfferingLimits.SUGGESTIONS, providerId.toString());
		catalog.suggestService(providerId, name);
	}

}
