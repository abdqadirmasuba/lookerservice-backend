package com.lookerservice.platform.notifications.internal.usecase;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.platform.notifications.internal.persistence.DeviceRepository;
import com.lookerservice.platform.security.SecurityApi;

@Component
public class RemoveDevice {

	private final DeviceRepository devices;
	private final SecurityApi security;

	public RemoveDevice(DeviceRepository devices, SecurityApi security) {
		this.devices = devices;
		this.security = security;
	}

	@Transactional
	public void execute(String pushToken) {
		devices.delete(security.requireAccount().id(), pushToken);
	}

}
