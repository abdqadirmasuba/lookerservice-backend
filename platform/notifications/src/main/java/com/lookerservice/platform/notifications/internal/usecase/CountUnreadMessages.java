package com.lookerservice.platform.notifications.internal.usecase;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.platform.notifications.internal.persistence.InAppMessageRepository;
import com.lookerservice.platform.security.SecurityApi;

@Component
public class CountUnreadMessages {

	private final InAppMessageRepository messages;
	private final SecurityApi security;

	public CountUnreadMessages(InAppMessageRepository messages, SecurityApi security) {
		this.messages = messages;
		this.security = security;
	}

	@Transactional(readOnly = true)
	public int execute() {
		return messages.countUnread(security.requireAccount().id());
	}

}
