package com.lookerservice.offering.internal.listener;

import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

import com.lookerservice.offering.internal.usecase.service.DeleteAllServices;
import com.lookerservice.provider.models.ProviderClosed;

@Component
class ProviderClosedListener {

	private final DeleteAllServices deleteAllServices;

	ProviderClosedListener(DeleteAllServices deleteAllServices) {
		this.deleteAllServices = deleteAllServices;
	}

	@ApplicationModuleListener
	void on(ProviderClosed event) {
		deleteAllServices.execute(event.providerId());
	}

}
