package com.lookerservice.offering.internal.usecase.service;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import com.lookerservice.media.MediaApi;
import com.lookerservice.media.models.MediaOwner;
import com.lookerservice.offering.internal.domain.OfferingErrors;
import com.lookerservice.offering.internal.domain.PortfolioEntry;
import com.lookerservice.offering.internal.domain.PortfolioKind;
import com.lookerservice.offering.internal.domain.SavedItem;
import com.lookerservice.offering.internal.domain.ServiceEdit;
import com.lookerservice.offering.internal.persistence.PortfolioRepository;
import com.lookerservice.offering.internal.persistence.ProviderServiceRepository;
import com.lookerservice.offering.internal.usecase.access.CheckEditable;
import com.lookerservice.offering.internal.usecase.view.FindService;
import com.lookerservice.offering.models.OfferedService;
import com.lookerservice.offering.models.ServicesChanged;
import com.lookerservice.platform.audit.AuditApi;

/** Saves the description, price, photos and videos of a service together. New files were uploaded just before. */
@Component
public class SaveService {

	private final CheckEditable checkEditable;
	private final MediaApi media;
	private final TransactionTemplate transaction;
	private final ProviderServiceRepository services;
	private final PortfolioRepository portfolio;
	private final FindService findService;
	private final AuditApi audit;
	private final ApplicationEventPublisher events;

	public SaveService(CheckEditable checkEditable, MediaApi media, TransactionTemplate transaction,
			ProviderServiceRepository services, PortfolioRepository portfolio, FindService findService, AuditApi audit,
			ApplicationEventPublisher events) {
		this.checkEditable = checkEditable;
		this.media = media;
		this.transaction = transaction;
		this.services = services;
		this.portfolio = portfolio;
		this.findService = findService;
		this.audit = audit;
		this.events = events;
	}

	public OfferedService execute(UUID providerId, UUID id, ServiceEdit edit) {
		var userId = checkEditable.execute(providerId);
		services.find(id).filter(service -> service.providerId().equals(providerId))
				.orElseThrow(OfferingErrors::serviceNotFound);
		var before = mediaIds(portfolio.find(id));
		for (var kind : PortfolioKind.values()) {
			media.receive(newFiles(edit, kind, before), userId, kind.purpose());
		}
		return transaction.execute(status -> {
			var service = services.lock(id).orElseThrow(OfferingErrors::serviceNotFound);
			var oldItems = portfolio.find(id);
			var oldIds = mediaIds(oldItems);
			for (var kind : PortfolioKind.values()) {
				media.attach(newFiles(edit, kind, oldIds), userId, kind.purpose(), new MediaOwner("provider_service", id));
			}
			portfolio.save(id, edit.items());
			var newIds = mediaIds(edit.items());
			oldIds.stream().filter(old -> !newIds.contains(old)).forEach(media::remove);

			var sameTexts = edit.texts().equals(ServiceEdit.texts(service.description(), oldItems));
			services.change(id, edit.description(), edit.price(), edit.active(),
					sameTexts ? service.flagged() : edit.hasPhoneNumber());
			if (!edit.price().equals(service.price())) {
				audit.record("offering.price_changed", "provider_service", id, service.price(), edit.price());
			}
			events.publishEvent(new ServicesChanged(providerId));
			return findService.execute(id).orElseThrow();
		});
	}

	private static List<UUID> newFiles(ServiceEdit edit, PortfolioKind kind, Set<UUID> known) {
		return edit.portfolio().stream().filter(entry -> entry.kind() == kind).map(PortfolioEntry::mediaId)
				.filter(id -> !known.contains(id)).toList();
	}

	private static Set<UUID> mediaIds(List<SavedItem> items) {
		return items.stream().map(SavedItem::mediaId).collect(Collectors.toSet());
	}

}
