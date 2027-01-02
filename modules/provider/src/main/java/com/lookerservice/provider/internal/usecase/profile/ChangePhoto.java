package com.lookerservice.provider.internal.usecase.profile;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.media.MediaApi;
import com.lookerservice.media.models.MediaOwner;
import com.lookerservice.media.models.MediaPurpose;
import com.lookerservice.membership.models.ProfileRef;

/** Saves a photo that was received before with its provider or company, and removes the old one. */
@Component
public class ChangePhoto {

	private final MediaApi media;

	public ChangePhoto(MediaApi media) {
		this.media = media;
	}

	/**
	 * @param oldId null when there was none
	 * @param newId null when there is none any more
	 */
	@Transactional(propagation = Propagation.MANDATORY)
	public void execute(ProfileRef profile, UUID oldId, UUID newId, UUID userId) {
		if (Objects.equals(oldId, newId)) {
			return;
		}
		if (newId != null) {
			media.attach(List.of(newId), userId, MediaPurpose.PROFILE_PHOTO,
					new MediaOwner(profile.type().name().toLowerCase(), profile.id()));
		}
		if (oldId != null) {
			media.remove(oldId);
		}
	}

}
