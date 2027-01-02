package com.lookerservice.media.internal;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.lookerservice.media.MediaApi;
import com.lookerservice.media.internal.usecase.file.AttachMedia;
import com.lookerservice.media.internal.usecase.file.FindMedia;
import com.lookerservice.media.internal.usecase.file.OpenDocument;
import com.lookerservice.media.internal.usecase.file.RemoveMedia;
import com.lookerservice.media.internal.usecase.upload.ReceiveUploads;
import com.lookerservice.media.models.MediaDetails;
import com.lookerservice.media.models.MediaOwner;
import com.lookerservice.media.models.MediaPurpose;
import com.lookerservice.media.models.PrivateLink;

@Component
class MediaApiImpl implements MediaApi {

	private final ReceiveUploads receiveUploads;
	private final AttachMedia attachMedia;
	private final FindMedia findMedia;
	private final RemoveMedia removeMedia;
	private final OpenDocument openDocument;

	MediaApiImpl(ReceiveUploads receiveUploads, AttachMedia attachMedia, FindMedia findMedia, RemoveMedia removeMedia,
			OpenDocument openDocument) {
		this.receiveUploads = receiveUploads;
		this.attachMedia = attachMedia;
		this.findMedia = findMedia;
		this.removeMedia = removeMedia;
		this.openDocument = openDocument;
	}

	@Override
	public void receive(Collection<UUID> mediaIds, UUID uploadedBy, MediaPurpose purpose) {
		receiveUploads.execute(mediaIds, uploadedBy, purpose);
	}

	@Override
	public void attach(Collection<UUID> mediaIds, UUID uploadedBy, MediaPurpose purpose, MediaOwner owner) {
		attachMedia.execute(mediaIds, uploadedBy, purpose, owner);
	}

	@Override
	public Optional<MediaDetails> find(UUID mediaId) {
		return findMedia.execute(List.of(mediaId)).stream().findFirst();
	}

	@Override
	public List<MediaDetails> findAll(Collection<UUID> mediaIds) {
		return findMedia.execute(mediaIds);
	}

	@Override
	public void remove(UUID mediaId) {
		removeMedia.execute(mediaId);
	}

	@Override
	public PrivateLink openDocument(UUID mediaId) {
		return openDocument.execute(mediaId);
	}

}
