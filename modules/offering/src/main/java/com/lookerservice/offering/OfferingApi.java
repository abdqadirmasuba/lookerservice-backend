package com.lookerservice.offering;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.lookerservice.offering.models.OfferedService;

/** The services that providers sell, with their prices, photos and videos. */
public interface OfferingApi {

	/** Everything a provider added, also what clients cannot see; check {@link OfferedService#isVisible()}. */
	List<OfferedService> findServices(UUID providerId);

	Optional<OfferedService> findService(UUID offeredServiceId);

	/** The provider showed a trade permit for this service, so clients can see it. */
	void approvePermit(UUID offeredServiceId);

	/** Clients do not see this service. The rest of the provider stays as it is. */
	void refusePermit(UUID offeredServiceId);

}
