package com.lookerservice.media.internal.storage;

import java.time.Duration;
import java.util.Optional;

import com.lookerservice.media.internal.domain.FileFacts;
import com.lookerservice.media.internal.domain.FileType;
import com.lookerservice.media.internal.domain.UploadLink;
import com.lookerservice.media.internal.domain.UploadedFile;
import com.lookerservice.media.internal.domain.Visibility;
import com.lookerservice.media.models.PrivateLink;

/**
 * Where the files are. An upload first waits in its own folder. Only after it is checked does it get its final
 * place, so an unchecked file is never shown to anyone.
 */
public interface FileStorage {

	/** False while there is no storage, so the clean-up leaves everything alone. */
	boolean isAvailable();

	UploadLink createUploadLink(String key, FileFacts expected);

	Optional<UploadedFile> findUpload(String key);

	/** Reads part of an upload. Fails when it was replaced since {@link #findUpload}. */
	byte[] readUpload(UploadedFile upload, long from, int length);

	/** Copies an upload to its final place. Fails when it was replaced since {@link #findUpload}. */
	void keepUpload(UploadedFile upload, FileType type, Visibility visibility);

	/** Puts a file we made ourselves in its final place. */
	void save(String key, byte[] content, FileType type, Visibility visibility);

	/** Does nothing when there is no upload. */
	void deleteUpload(String key);

	/** Does nothing when there is no such file. */
	void delete(String key);

	/** Opens the file for anyone who has the link, until it expires. */
	PrivateLink createLink(String key, Duration lifetime);

}
