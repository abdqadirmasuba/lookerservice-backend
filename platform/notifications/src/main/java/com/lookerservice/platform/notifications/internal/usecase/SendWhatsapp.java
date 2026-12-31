package com.lookerservice.platform.notifications.internal.usecase;

import java.util.Map;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.platform.notifications.internal.domain.Channel;
import com.lookerservice.platform.notifications.internal.domain.OutgoingMessage;
import com.lookerservice.platform.notifications.internal.persistence.OutgoingMessageRepository;
import com.lookerservice.platform.notifications.models.Template;

@Component
public class SendWhatsapp {

	private final OutgoingMessageRepository messages;

	public SendWhatsapp(OutgoingMessageRepository messages) {
		this.messages = messages;
	}

	@Transactional
	public void execute(String phone, Template template, Map<String, ?> values) {
		if (!phone.matches("\\+[1-9]\\d{7,14}")) {
			throw new IllegalArgumentException("The phone number must be in international form");
		}
		messages.queue(OutgoingMessage.of(Channel.WHATSAPP, phone, template, values), null);
	}

}
