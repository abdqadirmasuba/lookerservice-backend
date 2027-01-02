package com.lookerservice.media;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.lookerservice.media.models.MediaDetails;
import com.lookerservice.media.models.MediaOwner;
import com.lookerservice.media.models.MediaPurpose;
import com.lookerservice.media.models.PrivateLink;

/**
 * Photos, videos and documents. The website or app asks for upload links, sends the files to the storage, and then
 * sends the other data together with the ids of the files. The module that gets that data first calls
 * {@link #receive}, and then {@link #attach} while it saves. A file that nobody attaches is deleted after a day.
 */
public interface MediaApi {

	/**
	 * Checks that the files arrived and are what they should be. This can take seconds, so call it before your
	 * transaction starts. When a file is refused, the error holds its {@code mediaId}. Files that were received
	 * before are skipped, so the person can simply try again.
	 *
	 * @param uploadedBy who must have uploaded them, usually the person making the request
	 */
	void receive(Collection<UUID> mediaIds, UUID uploadedBy, MediaPurpose purpose);

	/**
	 * Says what received files belong to. Call it in the transaction that saves the other data, so that both are
	 * saved or neither is.
	 */
	void attach(Collection<UUID> mediaIds, UUID uploadedBy, MediaPurpose purpose, MediaOwner owner);

	/** Empty when the file does not exist, is not received yet, or was removed. */
	Optional<MediaDetails> find(UUID mediaId);

	/** The same for many files, in no particular order. Leaves out files that cannot be found. */
	List<MediaDetails> findAll(Collection<UUID> mediaIds);

	/** Hides the file at once; it is deleted from the storage within about an hour. */
	void remove(UUID mediaId);

	/**
	 * A link to a document that works for a few minutes. Check first that this person may see it. Each call is
	 * written to the audit log, so call it in a transaction that can write, and only when somebody opens the file.
	 */
	PrivateLink openDocument(UUID mediaId);

}
