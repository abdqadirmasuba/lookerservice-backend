package com.lookerservice.membership.internal;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.lookerservice.membership.MembershipApi;
import com.lookerservice.membership.internal.usecase.access.CheckManager;
import com.lookerservice.membership.internal.usecase.owner.AddOwner;
import com.lookerservice.membership.internal.usecase.owner.EndManagers;
import com.lookerservice.membership.internal.usecase.owner.FindOwned;
import com.lookerservice.membership.models.ProfileRef;

@Component
class MembershipApiImpl implements MembershipApi {

	private final AddOwner addOwner;
	private final FindOwned findOwned;
	private final CheckManager checkManager;
	private final EndManagers endManagers;

	MembershipApiImpl(AddOwner addOwner, FindOwned findOwned, CheckManager checkManager, EndManagers endManagers) {
		this.addOwner = addOwner;
		this.findOwned = findOwned;
		this.checkManager = checkManager;
		this.endManagers = endManagers;
	}

	@Override
	public void addOwner(UUID userId, ProfileRef profile) {
		addOwner.execute(userId, profile);
	}

	@Override
	public Optional<ProfileRef> findOwned(UUID userId) {
		return findOwned.execute(userId);
	}

	@Override
	public boolean canManage(UUID userId, Collection<ProfileRef> profiles) {
		return checkManager.execute(userId, profiles);
	}

	@Override
	public void endAll(ProfileRef profile) {
		endManagers.execute(profile);
	}

}
