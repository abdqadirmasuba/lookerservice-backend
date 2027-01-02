package com.lookerservice.offering.internal.listener;

import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

import com.lookerservice.catalog.models.ServiceRetired;
import com.lookerservice.offering.internal.usecase.catalog.HideRetiredService;

@Component
class ServiceRetiredListener {

	private final HideRetiredService hideRetiredService;

	ServiceRetiredListener(HideRetiredService hideRetiredService) {
		this.hideRetiredService = hideRetiredService;
	}

	@ApplicationModuleListener
	void on(ServiceRetired event) {
		hideRetiredService.execute(event.serviceId());
	}

}
