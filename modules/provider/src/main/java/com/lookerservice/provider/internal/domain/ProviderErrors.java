package com.lookerservice.provider.internal.domain;

import com.lookerservice.platform.errors.ApiException;

public final class ProviderErrors {

	private ProviderErrors() {
	}

	public static ApiException providerNotFound() {
		return ApiException.notFound("provider_not_found", "This provider does not exist.");
	}

	public static ApiException companyNotFound() {
		return ApiException.notFound("company_not_found", "This company does not exist.");
	}

}
