package com.lookerservice.provider.internal.usecase.view;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.lookerservice.provider.internal.domain.Completeness;
import com.lookerservice.provider.internal.domain.ProviderErrors;
import com.lookerservice.provider.internal.domain.ProviderOverview;
import com.lookerservice.provider.internal.persistence.ContactRepository;
import com.lookerservice.provider.internal.persistence.HoldRepository;
import com.lookerservice.provider.internal.persistence.ProviderRepository;
import com.lookerservice.provider.internal.persistence.RequestedChangeRepository;

/** Everything about one provider. Check first that this person may see it. */
@Component
public class ShowProvider {

	private final ProviderRepository providers;
	private final ContactRepository contacts;
	private final HoldRepository holds;
	private final RequestedChangeRepository changes;
	private final DescribeProviders describeProviders;

	public ShowProvider(ProviderRepository providers, ContactRepository contacts, HoldRepository holds,
			RequestedChangeRepository changes, DescribeProviders describeProviders) {
		this.providers = providers;
		this.contacts = contacts;
		this.holds = holds;
		this.changes = changes;
		this.describeProviders = describeProviders;
	}

	public ProviderOverview execute(UUID providerId) {
		var provider = providers.find(providerId).orElseThrow(ProviderErrors::providerNotFound);
		var details = describeProviders.execute(List.of(providerId)).getFirst();
		return new ProviderOverview(details, contacts.find(providerId),
				holds.findOpen(List.of(providerId)).getOrDefault(providerId, List.of()), Completeness.missing(details),
				changes.find(provider.ref()).orElse(null), provider.flagged());
	}

}
