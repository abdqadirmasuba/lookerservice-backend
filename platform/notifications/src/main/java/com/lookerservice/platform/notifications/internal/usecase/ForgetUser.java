package com.lookerservice.platform.notifications.internal.usecase;

import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.platform.notifications.internal.persistence.DeviceRepository;
import com.lookerservice.platform.notifications.internal.persistence.InAppMessageRepository;

@Component
public class ForgetUser {

	private final InAppMessageRepository messages;
	private final DeviceRepository devices;

	public ForgetUser(InAppMessageRepository messages, DeviceRepository devices) {
		this.messages = messages;
		this.devices = devices;
	}

	@Transactional
	public void execute(UUID userId) {
		messages.deleteAll(userId);
		devices.deleteAll(userId);
	}

}
