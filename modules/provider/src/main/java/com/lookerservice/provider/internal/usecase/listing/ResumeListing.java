package com.lookerservice.provider.internal.usecase.listing;

import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.membership.models.ProfileRef;
import com.lookerservice.provider.internal.usecase.access.CheckManager;
import com.lookerservice.provider.models.HoldType;

/** Ends only the owner's own pause, never a suspension or an unpaid fee. */
@Component
public class ResumeListing {

	private final CheckManager checkManager;
	private final LiftHold liftHold;

	public ResumeListing(CheckManager checkManager, LiftHold liftHold) {
		this.checkManager = checkManager;
		this.liftHold = liftHold;
	}

	@Transactional
	public void execute(UUID providerId) {
		checkManager.execute(ProfileRef.provider(providerId));
		liftHold.execute(providerId, HoldType.OWNER_PAUSE);
	}

}
