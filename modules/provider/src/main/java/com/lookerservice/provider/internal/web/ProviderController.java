package com.lookerservice.provider.internal.web;

import java.util.UUID;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.lookerservice.membership.models.ProfileRef;
import com.lookerservice.provider.internal.domain.Introduction;
import com.lookerservice.provider.internal.domain.OwnedProfile;
import com.lookerservice.provider.internal.domain.Place;
import com.lookerservice.provider.internal.domain.ProviderOverview;
import com.lookerservice.provider.internal.usecase.listing.PauseListing;
import com.lookerservice.provider.internal.usecase.listing.ResumeListing;
import com.lookerservice.provider.internal.usecase.profile.SaveContacts;
import com.lookerservice.provider.internal.usecase.profile.SaveHours;
import com.lookerservice.provider.internal.usecase.profile.SaveIntroduction;
import com.lookerservice.provider.internal.usecase.profile.SaveLocation;
import com.lookerservice.provider.internal.usecase.registration.DiscardDraft;
import com.lookerservice.provider.internal.usecase.registration.RegisterProvider;
import com.lookerservice.provider.internal.usecase.review.CancelChange;
import com.lookerservice.provider.internal.usecase.view.OpenProviderPage;
import com.lookerservice.provider.internal.usecase.view.ShowOwned;
import com.lookerservice.provider.models.ProviderContact;

/** For the owner, step by step. Each step is saved on its own. */
@RestController
@RequestMapping("/api/providers")
class ProviderController {

	private final RegisterProvider registerProvider;
	private final DiscardDraft discardDraft;
	private final ShowOwned showOwned;
	private final OpenProviderPage openProviderPage;
	private final SaveIntroduction saveIntroduction;
	private final SaveLocation saveLocation;
	private final SaveHours saveHours;
	private final SaveContacts saveContacts;
	private final CancelChange cancelChange;
	private final PauseListing pauseListing;
	private final ResumeListing resumeListing;

	ProviderController(RegisterProvider registerProvider, DiscardDraft discardDraft, ShowOwned showOwned,
			OpenProviderPage openProviderPage, SaveIntroduction saveIntroduction, SaveLocation saveLocation,
			SaveHours saveHours, SaveContacts saveContacts, CancelChange cancelChange, PauseListing pauseListing,
			ResumeListing resumeListing) {
		this.registerProvider = registerProvider;
		this.discardDraft = discardDraft;
		this.showOwned = showOwned;
		this.openProviderPage = openProviderPage;
		this.saveIntroduction = saveIntroduction;
		this.saveLocation = saveLocation;
		this.saveHours = saveHours;
		this.saveContacts = saveContacts;
		this.cancelChange = cancelChange;
		this.pauseListing = pauseListing;
		this.resumeListing = resumeListing;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	OwnedProfile register(@Valid @RequestBody RegisterRequest request) {
		return registerProvider.execute(request.kind(), new Introduction(request.name(), request.about(), request.photoId()),
				request.legalName());
	}

	@GetMapping("/mine")
	OwnedProfile mine() {
		return showOwned.execute();
	}

	/** Throws away a draft that was never submitted. */
	@DeleteMapping("/mine")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void discard() {
		discardDraft.execute();
	}

	/** The page as clients will see it. */
	@GetMapping("/{id}/preview")
	PublicProviderResponse preview(@PathVariable UUID id) {
		return PublicProviderResponse.of(openProviderPage.preview(id));
	}

	@PutMapping("/{id}/introduction")
	ProviderOverview introduction(@PathVariable UUID id, @Valid @RequestBody IntroductionRequest request) {
		return saveIntroduction.execute(id, new Introduction(request.name(), request.about(), request.photoId()));
	}

	@PutMapping("/{id}/location")
	ProviderOverview location(@PathVariable UUID id, @Valid @RequestBody LocationRequest request) {
		return saveLocation.execute(id, new Place(request.areaId(), request.address(), request.pin()), request.travelRadiusKm());
	}

	@PutMapping("/{id}/hours")
	ProviderOverview hours(@PathVariable UUID id, @Valid @RequestBody HoursRequest request) {
		return saveHours.execute(id, request.days().stream().map(DayRequest::toDay).toList());
	}

	@PutMapping("/{id}/contacts")
	ProviderOverview contacts(@PathVariable UUID id, @Valid @RequestBody ContactsRequest request) {
		return saveContacts.execute(id,
				request.contacts().stream().map(contact -> new ProviderContact(contact.channel(), contact.value())).toList());
	}

	/** Takes back a new name or place that is still waiting for a review. */
	@DeleteMapping("/{id}/requested-change")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void cancelChange(@PathVariable UUID id) {
		cancelChange.execute(ProfileRef.provider(id));
	}

	@PostMapping("/{id}/pause")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void pause(@PathVariable UUID id) {
		pauseListing.execute(id);
	}

	@PostMapping("/{id}/resume")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void resume(@PathVariable UUID id) {
		resumeListing.execute(id);
	}

}
