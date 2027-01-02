package com.lookerservice.provider.internal.usecase.listing;

import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.provider.internal.persistence.ProviderRepository;
import com.lookerservice.provider.models.ListingStatus;
import com.lookerservice.provider.models.ProviderHidden;
import com.lookerservice.provider.models.ProviderListed;
import com.lookerservice.provider.models.ProviderUpdated;

/** Makes a change, and tells other modules what it means for clients. Changes to unlisted providers stay private. */
@Component
public class AnnounceChanges {

	private final ProviderRepository providers;
	private final FindListingStatus findListingStatus;
	private final ApplicationEventPublisher events;

	public AnnounceChanges(ProviderRepository providers, FindListingStatus findListingStatus,
			ApplicationEventPublisher events) {
		this.providers = providers;
		this.findListingStatus = findListingStatus;
		this.events = events;
	}

	@Transactional(propagation = Propagation.MANDATORY)
	public void execute(Collection<UUID> providerIds, Runnable change) {
		var before = listed(providerIds);
		change.run();
		var after = listed(providerIds);
		for (var id : providerIds) {
			if (after.contains(id)) {
				events.publishEvent(before.contains(id) ? new ProviderUpdated(id) : new ProviderListed(id));
			}
			else if (before.contains(id)) {
				events.publishEvent(new ProviderHidden(id));
			}
		}
	}

	private Set<UUID> listed(Collection<UUID> providerIds) {
		return findListingStatus.execute(providers.find(providerIds)).entrySet().stream()
				.filter(entry -> entry.getValue() == ListingStatus.LISTED).map(Map.Entry::getKey).collect(Collectors.toSet());
	}

}
