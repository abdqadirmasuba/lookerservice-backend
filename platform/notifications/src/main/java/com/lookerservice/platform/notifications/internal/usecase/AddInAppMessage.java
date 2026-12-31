package com.lookerservice.platform.notifications.internal.usecase;

import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.platform.notifications.internal.persistence.InAppMessageRepository;
import com.lookerservice.platform.notifications.models.Template;

@Component
public class AddInAppMessage {

	private final InAppMessageRepository messages;

	public AddInAppMessage(InAppMessageRepository messages) {
		this.messages = messages;
	}

	@Transactional
	public void execute(UUID userId, Template template, Map<String, ?> values) {
		messages.add(userId, template.name(), template.title(values), template.body(values));
	}

}
