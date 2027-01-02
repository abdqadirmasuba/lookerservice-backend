package com.lookerservice.offering.internal.usecase.access;

import java.util.UUID;

import org.springframework.stereotype.Component;

import com.lookerservice.platform.errors.ApiException;
import com.lookerservice.provider.ProviderApi;
import com.lookerservice.provider.models.ListingStatus;

/** Lets managers continue, unless the registration was rejected. */
@Component
public class CheckEditable {

	private final CheckManager checkManager;
	private final ProviderApi providers;

	public CheckEditable(CheckManager checkManager, ProviderApi providers) {
		this.checkManager = checkManager;
		this.providers = providers;
	}

	/** @return who is signed in */
	public UUID execute(UUID providerId) {
		var userId = checkManager.execute(providerId);
		if (providers.findProvider(providerId).orElseThrow().status() == ListingStatus.REJECTED) {
			throw ApiException.conflict("rejected", "This registration was not accepted, so it cannot change.");
		}
		return userId;
	}

}
