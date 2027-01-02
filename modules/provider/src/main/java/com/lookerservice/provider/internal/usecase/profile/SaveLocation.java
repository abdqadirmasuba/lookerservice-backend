package com.lookerservice.provider.internal.usecase.profile;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.geo.GeoApi;
import com.lookerservice.geo.models.AreaLevel;
import com.lookerservice.membership.models.ProfileRef;
import com.lookerservice.platform.errors.ApiException;
import com.lookerservice.provider.internal.domain.EditRules;
import com.lookerservice.provider.internal.domain.Place;
import com.lookerservice.provider.internal.domain.ProviderOverview;
import com.lookerservice.provider.internal.domain.SavedLocation;
import com.lookerservice.provider.internal.persistence.LocationRepository;
import com.lookerservice.provider.internal.usecase.access.CheckManager;
import com.lookerservice.provider.internal.usecase.access.LockProvider;
import com.lookerservice.provider.internal.usecase.listing.AnnounceChanges;
import com.lookerservice.provider.internal.usecase.review.RequestChange;
import com.lookerservice.provider.internal.usecase.view.ShowProvider;
import com.lookerservice.provider.models.RequestedChange;

/** After approval, a new place waits for a review. How far they travel changes at once. */
@Component
public class SaveLocation {

	/** A pin further than this from the centre of the chosen area is a mistake. */
	private static final int MAX_KM_FROM_AREA = 30;

	private final CheckManager checkManager;
	private final LockProvider lockProvider;
	private final LocationRepository locations;
	private final GeoApi geo;
	private final RequestChange requestChange;
	private final AnnounceChanges announceChanges;
	private final ShowProvider showProvider;

	public SaveLocation(CheckManager checkManager, LockProvider lockProvider, LocationRepository locations,
			GeoApi geo, RequestChange requestChange, AnnounceChanges announceChanges, ShowProvider showProvider) {
		this.checkManager = checkManager;
		this.lockProvider = lockProvider;
		this.locations = locations;
		this.geo = geo;
		this.requestChange = requestChange;
		this.announceChanges = announceChanges;
		this.showProvider = showProvider;
	}

	@Transactional
	public ProviderOverview execute(UUID providerId, Place place, int travelRadiusKm) {
		var profile = ProfileRef.provider(providerId);
		checkManager.execute(profile);
		var provider = lockProvider.execute(providerId);
		EditRules.checkEditable(provider.status());
		var current = locations.find(providerId).map(SavedLocation::place).orElse(null);
		var saved = place;
		if (!place.equals(current)) {
			check(place);
			if (EditRules.needsReview(provider.status())) {
				requestChange.execute(profile, change -> new RequestedChange(null, change.name(), null, place.areaId(),
						place.address(), place.pin()));
				saved = current;
			}
		}
		var location = new SavedLocation(saved, travelRadiusKm);
		announceChanges.execute(List.of(providerId), () -> locations.save(providerId, location));
		return showProvider.execute(providerId);
	}

	private void check(Place place) {
		var area = geo.findArea(place.areaId()).filter(found -> found.level() == AreaLevel.AREA && found.active())
				.orElseThrow(() -> ApiException.invalid("area_not_found", "Choose an area from the list."));
		if (place.pin() != null && !(place.pin().distanceKm(area.centre()) <= MAX_KM_FROM_AREA)) {
			throw ApiException.invalid("pin_outside_area", "The map pin is far away from " + area.name() + ".");
		}
	}

}
