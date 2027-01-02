package com.lookerservice.offering.internal.usecase.catalog;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.catalog.CatalogApi;
import com.lookerservice.catalog.models.ServiceDetails;
import com.lookerservice.offering.internal.domain.PermitStatus;
import com.lookerservice.offering.internal.domain.SavedService;
import com.lookerservice.offering.internal.persistence.PortfolioRepository;
import com.lookerservice.offering.internal.persistence.ProviderServiceRepository;
import com.lookerservice.offering.internal.usecase.service.AskForPermit;
import com.lookerservice.offering.internal.usecase.service.DeleteService;
import com.lookerservice.offering.models.ServicesChanged;

/** Two services in the catalog became one. Doing it twice does nothing new. */
@Component
public class MoveToMergedService {

	private final ProviderServiceRepository services;
	private final PortfolioRepository portfolio;
	private final CatalogApi catalog;
	private final DeleteService deleteService;
	private final AskForPermit askForPermit;
	private final ApplicationEventPublisher events;

	public MoveToMergedService(ProviderServiceRepository services, PortfolioRepository portfolio, CatalogApi catalog,
			DeleteService deleteService, AskForPermit askForPermit, ApplicationEventPublisher events) {
		this.services = services;
		this.portfolio = portfolio;
		this.catalog = catalog;
		this.deleteService = deleteService;
		this.askForPermit = askForPermit;
		this.events = events;
	}

	@Transactional
	public void execute(UUID fromId, UUID intoId) {
		var merged = catalog.findService(intoId).orElseThrow();
		// That one may have been merged again before we heard about the first time.
		var into = merged.mergedIntoId() == null ? merged : catalog.findService(merged.mergedIntoId()).orElseThrow();
		for (var providerId : services.findProvidersOf(fromId)) {
			services.findOfProvider(providerId, fromId).flatMap(service -> services.lock(service.id()))
					.ifPresent(service -> move(service, into));
		}
	}

	private void move(SavedService service, ServiceDetails into) {
		var existing = services.findOfProvider(service.providerId(), into.id()).orElse(null);
		if (existing == null) {
			services.changeService(service.id(), into.id());
			if (into.permitRequired() && service.permitStatus() == PermitStatus.WAITING) {
				askForPermit.execute(service.providerId(), service.id());
			}
		}
		else {
			// They already had both. Keep the text and price of the one that stays, and the photos of both.
			var items = new ArrayList<>(portfolio.find(existing.id()));
			items.addAll(portfolio.find(service.id()));
			portfolio.save(service.id(), List.of());
			portfolio.save(existing.id(), items);
			services.changeFlag(existing.id(), existing.flagged() || service.flagged());
			deleteService.execute(service.id());
		}
		events.publishEvent(new ServicesChanged(service.providerId()));
	}

}
