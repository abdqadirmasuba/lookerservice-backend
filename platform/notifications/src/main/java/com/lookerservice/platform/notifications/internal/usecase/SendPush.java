package com.lookerservice.platform.notifications.internal.usecase;

import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.platform.notifications.internal.domain.Channel;
import com.lookerservice.platform.notifications.internal.domain.OutgoingMessage;
import com.lookerservice.platform.notifications.internal.persistence.DeviceRepository;
import com.lookerservice.platform.notifications.internal.persistence.OutgoingMessageRepository;
import com.lookerservice.platform.notifications.models.Template;

@Component
public class SendPush {

	private final OutgoingMessageRepository messages;
	private final DeviceRepository devices;

	public SendPush(OutgoingMessageRepository messages, DeviceRepository devices) {
		this.messages = messages;
		this.devices = devices;
	}

	@Transactional
	public void execute(UUID userId, Template template, Map<String, ?> values) {
		devices.findPushTokens(userId)
				.forEach(token -> messages.queue(OutgoingMessage.of(Channel.PUSH, token, template, values), userId));
	}

}
