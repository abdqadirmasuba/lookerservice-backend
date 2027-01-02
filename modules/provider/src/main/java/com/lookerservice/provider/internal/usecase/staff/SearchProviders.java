package com.lookerservice.provider.internal.usecase.staff;

import java.util.List;

import org.springframework.stereotype.Component;

import com.lookerservice.provider.internal.domain.Provider;
import com.lookerservice.provider.internal.persistence.ProviderRepository;
import com.lookerservice.provider.models.ReviewStatus;

/** For the admin portal. */
@Component
public class SearchProviders {

	private final ProviderRepository providers;

	public SearchProviders(ProviderRepository providers) {
		this.providers = providers;
	}

	/** Newest first; each filter can be null. */
	public List<Provider> execute(String name, ReviewStatus status, Boolean flagged, int page, int size) {
		return providers.search(name, status, flagged, page, size);
	}

}
