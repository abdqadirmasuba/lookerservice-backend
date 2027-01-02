package com.lookerservice.offering.internal.usecase.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.catalog.CatalogApi;
import com.lookerservice.catalog.models.ServiceDetails;
import com.lookerservice.offering.internal.domain.OfferingLimits;
import com.lookerservice.offering.internal.persistence.ProviderServiceRepository;
import com.lookerservice.offering.internal.usecase.access.CheckEditable;
import com.lookerservice.offering.internal.usecase.view.FindServices;
import com.lookerservice.offering.models.OfferedService;
import com.lookerservice.offering.models.ServicesChanged;
import com.lookerservice.platform.audit.AuditApi;
import com.lookerservice.platform.errors.ApiException;

/** Adds services from the catalog. Those the provider already has stay as they are. */
@Component
public class AddServices {

	private final CheckEditable checkEditable;
	private final CatalogApi catalog;
	private final ProviderServiceRepository services;
	private final AskForPermit askForPermit;
	private final FindServices findServices;
	private final AuditApi audit;
	private final ApplicationEventPublisher events;

	public AddServices(CheckEditable checkEditable, CatalogApi catalog, ProviderServiceRepository services,
			AskForPermit askForPermit, FindServices findServices, AuditApi audit, ApplicationEventPublisher events) {
		this.checkEditable = checkEditable;
		this.catalog = catalog;
		this.services = services;
		this.askForPermit = askForPermit;
		this.findServices = findServices;
		this.audit = audit;
		this.events = events;
	}

	@Transactional
	public List<OfferedService> execute(UUID providerId, Set<UUID> serviceIds) {
		checkEditable.execute(providerId);
		var chosen = catalog.findServices(serviceIds).stream().filter(ServiceDetails::active).toList();
		if (chosen.size() != serviceIds.size()) {
			throw ApiException.invalid("service_not_found", "Choose services from the list.");
		}
		var added = new ArrayList<UUID>();
		for (var service : chosen) {
			services.add(providerId, service.id()).ifPresent(id -> {
				added.add(service.id());
				if (service.permitRequired()) {
					askForPermit.execute(providerId, id);
				}
			});
		}
		var all = findServices.execute(providerId);
		if (all.size() > OfferingLimits.SERVICES_PER_PROVIDER) {
			throw ApiException.conflict("too_many_services",
					"A provider can have at most " + OfferingLimits.SERVICES_PER_PROVIDER + " services.");
		}
		if (!added.isEmpty()) {
			audit.record("offering.services_added", "provider", providerId, null, added);
			events.publishEvent(new ServicesChanged(providerId));
		}
		return all;
	}

}
