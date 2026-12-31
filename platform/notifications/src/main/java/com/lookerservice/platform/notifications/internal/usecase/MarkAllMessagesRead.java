package com.lookerservice.platform.notifications.internal.usecase;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.platform.notifications.internal.persistence.InAppMessageRepository;
import com.lookerservice.platform.security.SecurityApi;

@Component
public class MarkAllMessagesRead {

	private final InAppMessageRepository messages;
	private final SecurityApi security;

	public MarkAllMessagesRead(InAppMessageRepository messages, SecurityApi security) {
		this.messages = messages;
		this.security = security;
	}

	@Transactional
	public void execute() {
		messages.markAllRead(security.requireAccount().id());
	}

}
