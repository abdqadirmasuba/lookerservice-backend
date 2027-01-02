package com.lookerservice.provider.internal.usecase.listing;

import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.membership.models.ProfileRef;
import com.lookerservice.provider.internal.usecase.access.CheckManager;
import com.lookerservice.provider.models.HoldType;

/** For a holiday, or when there is too much work. */
@Component
public class PauseListing {

	private final CheckManager checkManager;
	private final PlaceHold placeHold;

	public PauseListing(CheckManager checkManager, PlaceHold placeHold) {
		this.checkManager = checkManager;
		this.placeHold = placeHold;
	}

	@Transactional
	public void execute(UUID providerId) {
		checkManager.execute(ProfileRef.provider(providerId));
		placeHold.execute(providerId, HoldType.OWNER_PAUSE, null);
	}

}
