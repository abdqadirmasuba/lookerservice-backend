package com.lookerservice.offering.internal.usecase.view;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.lookerservice.offering.internal.usecase.access.CheckManager;
import com.lookerservice.offering.models.OfferedService;

/** For the managers, with the reason why clients do not see a service. */
@Component
public class ShowMyServices {

	private final CheckManager checkManager;
	private final FindServices findServices;

	public ShowMyServices(CheckManager checkManager, FindServices findServices) {
		this.checkManager = checkManager;
		this.findServices = findServices;
	}

	public List<OfferedService> execute(UUID providerId) {
		checkManager.execute(providerId);
		return findServices.execute(providerId);
	}

}
