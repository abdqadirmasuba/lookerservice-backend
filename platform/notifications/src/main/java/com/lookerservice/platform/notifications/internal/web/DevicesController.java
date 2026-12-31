package com.lookerservice.platform.notifications.internal.web;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.lookerservice.platform.notifications.internal.usecase.RegisterDevice;
import com.lookerservice.platform.notifications.internal.usecase.RemoveDevice;

/** The phones that get the signed-in user's push notifications. */
@RestController
class DevicesController {

	private final RegisterDevice registerDevice;
	private final RemoveDevice removeDevice;

	DevicesController(RegisterDevice registerDevice, RemoveDevice removeDevice) {
		this.registerDevice = registerDevice;
		this.removeDevice = removeDevice;
	}

	/** The app calls this after sign-in. */
	@PutMapping("/api/devices")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void register(@Valid @RequestBody DeviceRequest request) {
		registerDevice.execute(request.pushToken());
	}

	/** The app calls this before sign-out. */
	@PostMapping("/api/devices/remove")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void remove(@Valid @RequestBody DeviceRequest request) {
		removeDevice.execute(request.pushToken());
	}

}
