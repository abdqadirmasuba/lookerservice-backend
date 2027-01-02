package com.lookerservice.offering.internal;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.lookerservice.offering.OfferingApi;
import com.lookerservice.offering.internal.domain.PermitStatus;
import com.lookerservice.offering.internal.usecase.staff.DecidePermit;
import com.lookerservice.offering.internal.usecase.view.FindService;
import com.lookerservice.offering.internal.usecase.view.FindServices;
import com.lookerservice.offering.models.OfferedService;

@Component
class OfferingApiImpl implements OfferingApi {

	private final FindServices findServices;
	private final FindService findService;
	private final DecidePermit decidePermit;

	OfferingApiImpl(FindServices findServices, FindService findService, DecidePermit decidePermit) {
		this.findServices = findServices;
		this.findService = findService;
		this.decidePermit = decidePermit;
	}

	@Override
	public List<OfferedService> findServices(UUID providerId) {
		return findServices.execute(providerId);
	}

	@Override
	public Optional<OfferedService> findService(UUID offeredServiceId) {
		return findService.execute(offeredServiceId);
	}

	@Override
	public void approvePermit(UUID offeredServiceId) {
		decidePermit.execute(offeredServiceId, PermitStatus.APPROVED);
	}

	@Override
	public void refusePermit(UUID offeredServiceId) {
		decidePermit.execute(offeredServiceId, PermitStatus.REFUSED);
	}

}
