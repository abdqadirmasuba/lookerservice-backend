package com.lookerservice.provider.internal.usecase.profile;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import com.lookerservice.media.MediaApi;
import com.lookerservice.media.models.MediaPurpose;
import com.lookerservice.membership.models.ProfileRef;
import com.lookerservice.provider.internal.domain.EditRules;
import com.lookerservice.provider.internal.domain.Introduction;
import com.lookerservice.provider.internal.domain.ProviderOverview;
import com.lookerservice.provider.internal.persistence.ProviderRepository;
import com.lookerservice.provider.internal.usecase.access.CheckManager;
import com.lookerservice.provider.internal.usecase.access.LockProvider;
import com.lookerservice.provider.internal.usecase.listing.AnnounceChanges;
import com.lookerservice.provider.internal.usecase.review.RequestChange;
import com.lookerservice.provider.internal.usecase.view.ShowProvider;
import com.lookerservice.provider.models.RequestedChange;

/** The name, description and photo of a provider. After approval, a new name waits for a review. */
@Component
public class SaveIntroduction {

	private final CheckManager checkManager;
	private final MediaApi media;
	private final TransactionTemplate transaction;
	private final LockProvider lockProvider;
	private final ProviderRepository providers;
	private final ChangePhoto changePhoto;
	private final RequestChange requestChange;
	private final AnnounceChanges announceChanges;
	private final ShowProvider showProvider;

	public SaveIntroduction(CheckManager checkManager, MediaApi media, TransactionTemplate transaction,
			LockProvider lockProvider, ProviderRepository providers, ChangePhoto changePhoto, RequestChange requestChange,
			AnnounceChanges announceChanges, ShowProvider showProvider) {
		this.checkManager = checkManager;
		this.media = media;
		this.transaction = transaction;
		this.lockProvider = lockProvider;
		this.providers = providers;
		this.changePhoto = changePhoto;
		this.requestChange = requestChange;
		this.announceChanges = announceChanges;
		this.showProvider = showProvider;
	}

	public ProviderOverview execute(UUID providerId, Introduction introduction) {
		var profile = ProfileRef.provider(providerId);
		var userId = checkManager.execute(profile);
		var photoId = introduction.photoId();
		if (photoId != null && !photoId.equals(providers.find(providerId).orElseThrow().photoId())) {
			media.receive(List.of(photoId), userId, MediaPurpose.PROFILE_PHOTO);
		}
		return transaction.execute(status -> {
			var provider = lockProvider.execute(providerId);
			EditRules.checkEditable(provider.status());
			var name = introduction.name();
			if (!name.equals(provider.name()) && EditRules.needsReview(provider.status())) {
				requestChange.execute(profile, change -> new RequestedChange(null, introduction.name(), null,
						change.areaId(), change.address(), change.pin()));
				name = provider.name();
			}
			var saved = new Introduction(name, introduction.about(), photoId);
			var sameText = name.equals(provider.name()) && Objects.equals(saved.about(), provider.about());
			announceChanges.execute(List.of(providerId), () -> providers.changeIntroduction(providerId, saved,
					sameText ? provider.flagged() : saved.hasPhoneNumber()));
			changePhoto.execute(profile, provider.photoId(), photoId, userId);
			return showProvider.execute(providerId);
		});
	}

}
