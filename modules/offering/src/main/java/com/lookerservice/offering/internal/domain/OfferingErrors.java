package com.lookerservice.offering.internal.domain;

import com.lookerservice.platform.errors.ApiException;

public final class OfferingErrors {

	private OfferingErrors() {
	}

	public static ApiException providerNotFound() {
		return ApiException.notFound("provider_not_found", "This provider does not exist.");
	}

	public static ApiException serviceNotFound() {
		return ApiException.notFound("offered_service_not_found", "This provider does not have this service.");
	}

}
