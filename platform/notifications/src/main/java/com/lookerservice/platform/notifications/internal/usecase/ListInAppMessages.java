package com.lookerservice.platform.notifications.internal.usecase;

import java.util.List;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.platform.notifications.internal.domain.InAppMessage;
import com.lookerservice.platform.notifications.internal.persistence.InAppMessageRepository;
import com.lookerservice.platform.security.SecurityApi;

@Component
public class ListInAppMessages {

	private final InAppMessageRepository messages;
	private final SecurityApi security;

	public ListInAppMessages(InAppMessageRepository messages, SecurityApi security) {
		this.messages = messages;
		this.security = security;
	}

	@Transactional(readOnly = true)
	public List<InAppMessage> execute(int page, int size) {
		return messages.find(security.requireAccount().id(), page, size);
	}

}
