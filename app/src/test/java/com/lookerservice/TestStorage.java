package com.lookerservice;

import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import com.lookerservice.media.internal.domain.FileFacts;
import com.lookerservice.media.internal.domain.FileType;
import com.lookerservice.media.internal.domain.UploadLink;
import com.lookerservice.media.internal.domain.UploadedFile;
import com.lookerservice.media.internal.domain.Visibility;
import com.lookerservice.media.internal.storage.FileStorage;
import com.lookerservice.media.models.PrivateLink;

/** Stands in for Cloudflare R2: keeps files in memory. */
@TestConfiguration(proxyBeanMethods = false)
public class TestStorage {

	@Bean
	@Primary
	InMemory testFileStorage() {
		return new InMemory();
	}

	public static class InMemory implements FileStorage {

		/** By name, such as {@code uploads/images/services/2027/01/1}, or without {@code uploads/} once it is checked. */
		public final Map<String, byte[]> files = new ConcurrentHashMap<>();

		@Override
		public boolean isAvailable() {
			return true;
		}

		@Override
		public UploadLink createUploadLink(String key, FileFacts expected) {
			return new UploadLink("uploads/" + key, Map.of("Content-Type", expected.type().contentType()),
					Instant.now().plusSeconds(900));
		}

		@Override
		public Optional<UploadedFile> findUpload(String key) {
			return Optional.ofNullable(files.get("uploads/" + key)).map(file -> new UploadedFile(key, file.length, "1"));
		}

		@Override
		public byte[] readUpload(UploadedFile upload, long from, int length) {
			var file = files.get("uploads/" + upload.storageKey());
			return Arrays.copyOfRange(file, (int) from, (int) Math.min(file.length, from + length));
		}

		@Override
		public void keepUpload(UploadedFile upload, FileType type, Visibility visibility) {
			save(upload.storageKey(), files.get("uploads/" + upload.storageKey()), type, visibility);
		}

		@Override
		public void save(String key, byte[] content, FileType type, Visibility visibility) {
			files.put(key, content);
		}

		@Override
		public void deleteUpload(String key) {
			files.remove("uploads/" + key);
		}

		@Override
		public void delete(String key) {
			files.remove(key);
		}

		@Override
		public PrivateLink createLink(String key, Duration lifetime) {
			return new PrivateLink("https://storage.example/" + key + "?for=" + lifetime, Instant.now().plus(lifetime));
		}

	}

}
