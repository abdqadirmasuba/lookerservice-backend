package com.lookerservice.offering.internal.domain;

import java.util.UUID;

import com.lookerservice.catalog.models.ServiceDetails;
import com.lookerservice.offering.models.OfferedServiceStatus;
import com.lookerservice.offering.models.Price;

public record SavedService(UUID id, UUID providerId, UUID serviceId, String description, Price price, boolean active,
		PermitStatus permitStatus, boolean flagged) {

	public OfferedServiceStatus statusAs(ServiceDetails service) {
		if (!service.active()) {
			return OfferedServiceStatus.RETIRED;
		}
		if (service.permitRequired() && permitStatus != PermitStatus.APPROVED) {
			return permitStatus == PermitStatus.REFUSED ? OfferedServiceStatus.PERMIT_REFUSED
					: OfferedServiceStatus.WAITING_FOR_PERMIT;
		}
		return active ? OfferedServiceStatus.VISIBLE : OfferedServiceStatus.SWITCHED_OFF;
	}

}
