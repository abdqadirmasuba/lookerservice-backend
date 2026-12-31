package com.lookerservice.platform.notifications.internal.usecase;

import java.util.Map;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.platform.notifications.internal.domain.Channel;
import com.lookerservice.platform.notifications.internal.domain.OutgoingMessage;
import com.lookerservice.platform.notifications.internal.persistence.OutgoingMessageRepository;
import com.lookerservice.platform.notifications.models.Template;

@Component
public class SendEmail {

	private final OutgoingMessageRepository messages;

	public SendEmail(OutgoingMessageRepository messages) {
		this.messages = messages;
	}

	@Transactional
	public void execute(String address, Template template, Map<String, ?> values) {
		messages.queue(OutgoingMessage.of(Channel.EMAIL, address, template, values), null);
	}

}
