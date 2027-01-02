package com.lookerservice.media.internal.storage;

import java.time.Duration;
import java.util.Optional;

import org.springframework.http.HttpStatus;

import com.lookerservice.media.internal.domain.FileFacts;
import com.lookerservice.media.internal.domain.FileType;
import com.lookerservice.media.internal.domain.UploadLink;
import com.lookerservice.media.internal.domain.UploadedFile;
import com.lookerservice.media.internal.domain.Visibility;
import com.lookerservice.media.models.PrivateLink;
import com.lookerservice.platform.errors.ApiException;

/** Used in development until the R2 slots in .env are filled in. */
public class NoFileStorage implements FileStorage {

	@Override
	public boolean isAvailable() {
		return false;
	}

	@Override
	public UploadLink createUploadLink(String key, FileFacts expected) {
		throw notSetUp();
	}

	@Override
	public Optional<UploadedFile> findUpload(String key) {
		throw notSetUp();
	}

	@Override
	public byte[] readUpload(UploadedFile upload, long from, int length) {
		throw notSetUp();
	}

	@Override
	public void keepUpload(UploadedFile upload, FileType type, Visibility visibility) {
		throw notSetUp();
	}

	@Override
	public void save(String key, byte[] content, FileType type, Visibility visibility) {
		throw notSetUp();
	}

	@Override
	public void deleteUpload(String key) {
		throw notSetUp();
	}

	@Override
	public void delete(String key) {
		throw notSetUp();
	}

	@Override
	public PrivateLink createLink(String key, Duration lifetime) {
		throw notSetUp();
	}

	private static ApiException notSetUp() {
		return new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "media_not_set_up", "File uploads are not set up yet.");
	}

}
