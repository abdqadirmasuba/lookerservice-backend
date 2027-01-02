package com.lookerservice.provider.internal.usecase.view;

import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.lookerservice.geo.GeoApi;
import com.lookerservice.geo.models.AreaDetails;
import com.lookerservice.media.MediaApi;
import com.lookerservice.media.models.MediaDetails;
import com.lookerservice.provider.internal.domain.Provider;
import com.lookerservice.provider.internal.domain.SavedLocation;
import com.lookerservice.provider.internal.persistence.ContactRepository;
import com.lookerservice.provider.internal.persistence.LocationRepository;
import com.lookerservice.provider.internal.persistence.ProviderRepository;
import com.lookerservice.provider.internal.persistence.WorkingHoursRepository;
import com.lookerservice.provider.internal.usecase.listing.FindListingStatus;
import com.lookerservice.provider.models.ContactChannel;
import com.lookerservice.provider.models.ProviderDetails;
import com.lookerservice.provider.models.ProviderLocation;

/** In the same order as the ids. Leaves out ids that do not exist. */
@Component
public class DescribeProviders {

	private final ProviderRepository providers;
	private final LocationRepository locations;
	private final WorkingHoursRepository hours;
	private final ContactRepository contacts;
	private final FindListingStatus findListingStatus;
	private final GeoApi geo;
	private final MediaApi media;

	public DescribeProviders(ProviderRepository providers, LocationRepository locations,
			WorkingHoursRepository hours, ContactRepository contacts, FindListingStatus findListingStatus, GeoApi geo,
			MediaApi media) {
		this.providers = providers;
		this.locations = locations;
		this.hours = hours;
		this.contacts = contacts;
		this.findListingStatus = findListingStatus;
		this.geo = geo;
		this.media = media;
	}

	public List<ProviderDetails> execute(Collection<UUID> providerIds) {
		var found = providers.find(providerIds).stream().collect(Collectors.toMap(Provider::id, provider -> provider));
		var statuses = findListingStatus.execute(found.values());
		var locationsById = locations.find(providerIds);
		var areas = locationsById.values().stream().map(location -> location.place().areaId()).distinct()
				.map(id -> geo.findArea(id).orElseThrow()).collect(Collectors.toMap(AreaDetails::id, area -> area));
		var hoursById = hours.find(providerIds);
		var contactsById = contacts.find(providerIds);
		var photos = media.findAll(found.values().stream().map(Provider::photoId).filter(Objects::nonNull).toList()).stream()
				.collect(Collectors.toMap(MediaDetails::id, MediaDetails::url));
		return providerIds.stream().distinct().map(found::get).filter(Objects::nonNull).map(provider -> {
			var id = provider.id();
			var location = locationsById.get(id);
			var channels = EnumSet.noneOf(ContactChannel.class);
			contactsById.getOrDefault(id, List.of()).forEach(contact -> channels.add(contact.channel()));
			return new ProviderDetails(id, provider.kind(), provider.companyId(), provider.name(), provider.slug(),
					provider.about(), provider.photoId(), photos.get(provider.photoId()),
					location == null ? null : describe(location, areas), hoursById.getOrDefault(id, List.of()), channels,
					statuses.get(id));
		}).toList();
	}

	private static ProviderLocation describe(SavedLocation location, Map<UUID, AreaDetails> areas) {
		var place = location.place();
		return new ProviderLocation(areas.get(place.areaId()), place.address(), place.pin(), location.travelRadiusKm());
	}

}
