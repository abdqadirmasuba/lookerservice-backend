package com.lookerservice.provider.internal.web;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.lookerservice.geo.models.GeoPoint;
import com.lookerservice.provider.internal.domain.ProviderPage;
import com.lookerservice.provider.models.ContactChannel;
import com.lookerservice.provider.models.ProviderKind;
import com.lookerservice.provider.models.WorkingDay;

/**
 * What everyone may see. Contacts are never in it, only which kinds exist. An individual often works from home, so
 * their address and map pin stay private too.
 */
record PublicProviderResponse(UUID id, ProviderKind kind, String name, String slug, String about, String photoUrl,
		String area, String district, String address, GeoPoint pin, Integer travelRadiusKm, List<WorkingDay> hours,
		Set<ContactChannel> contactChannels, CompanyLink company) {

	static PublicProviderResponse of(ProviderPage page) {
		var provider = page.provider();
		var location = provider.location();
		var showPlace = location != null && provider.kind() == ProviderKind.BUSINESS;
		return new PublicProviderResponse(provider.id(), provider.kind(), provider.name(), provider.slug(), provider.about(),
				provider.photoUrl(), location == null ? null : location.area().name(),
				location == null ? null : location.area().districtName(), showPlace ? location.address() : null,
				showPlace ? location.pin() : null, location == null ? null : location.travelRadiusKm(), provider.hours(),
				provider.contactChannels(),
				page.company() == null ? null : new CompanyLink(page.company().brandName(), page.company().slug()));
	}

}
