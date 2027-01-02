package com.lookerservice.provider.internal.listener;

import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

import com.lookerservice.membership.models.OwnerLeft;
import com.lookerservice.provider.internal.usecase.listing.CloseProfile;

/** Nobody can run a provider whose owner deleted their account. */
@Component
class OwnerLeftListener {

	private final CloseProfile closeProfile;

	OwnerLeftListener(CloseProfile closeProfile) {
		this.closeProfile = closeProfile;
	}

	@ApplicationModuleListener
	void on(OwnerLeft event) {
		closeProfile.execute(event.profile());
	}

}
