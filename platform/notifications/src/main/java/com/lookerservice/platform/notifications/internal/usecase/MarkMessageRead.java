package com.lookerservice.platform.notifications.internal.usecase;

import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.platform.errors.ApiException;
import com.lookerservice.platform.notifications.internal.persistence.InAppMessageRepository;
import com.lookerservice.platform.security.SecurityApi;

@Component
public class MarkMessageRead {

	private final InAppMessageRepository messages;
	private final SecurityApi security;

	public MarkMessageRead(InAppMessageRepository messages, SecurityApi security) {
		this.messages = messages;
		this.security = security;
	}

	@Transactional
	public void execute(UUID id) {
		var userId = security.requireAccount().id();
		if (!messages.exists(userId, id)) {
			throw ApiException.notFound("notification_not_found", "This notification does not exist.");
		}
		messages.markRead(userId, id);
	}

}
