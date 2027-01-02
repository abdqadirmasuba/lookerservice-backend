package com.lookerservice.offering.internal.listener;

import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

import com.lookerservice.catalog.models.ServiceMerged;
import com.lookerservice.offering.internal.usecase.catalog.MoveToMergedService;

@Component
class ServiceMergedListener {

	private final MoveToMergedService moveToMergedService;

	ServiceMergedListener(MoveToMergedService moveToMergedService) {
		this.moveToMergedService = moveToMergedService;
	}

	@ApplicationModuleListener
	void on(ServiceMerged event) {
		moveToMergedService.execute(event.fromServiceId(), event.intoServiceId());
	}

}
