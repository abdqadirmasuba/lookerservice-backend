package com.lookerservice.catalog;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.lookerservice.catalog.models.ServiceDetails;

/** Lists and checks services for other modules. */
public interface CatalogApi {

	/** Also finds services that are retired or merged; see {@link ServiceDetails#active()}. */
	Optional<ServiceDetails> findService(UUID serviceId);

	/** Leaves out IDs that do not exist. */
	List<ServiceDetails> findServices(Collection<UUID> serviceIds);

	/** Passes on a service that a provider misses in the list. Staff decide about it. Returns its ID. */
	UUID suggestService(UUID providerId, String name);

}
