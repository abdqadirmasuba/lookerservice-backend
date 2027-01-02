package com.lookerservice.membership.internal.listener;

import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

import com.lookerservice.identity.models.UserDeleted;
import com.lookerservice.membership.internal.usecase.owner.LeaveAll;

@Component
class UserDeletedListener {

	private final LeaveAll leaveAll;

	UserDeletedListener(LeaveAll leaveAll) {
		this.leaveAll = leaveAll;
	}

	@ApplicationModuleListener
	void on(UserDeleted event) {
		leaveAll.execute(event.userId());
	}

}
