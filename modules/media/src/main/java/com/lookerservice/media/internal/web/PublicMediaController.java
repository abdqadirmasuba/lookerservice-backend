package com.lookerservice.media.internal.web;

import java.net.URI;
import java.util.UUID;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import com.lookerservice.media.internal.usecase.file.OpenPublicFile;

/** The lasting address of a photo or video. Use it as it is in a page; the browser follows it to the file. */
@RestController
class PublicMediaController {

	private final OpenPublicFile openPublicFile;

	PublicMediaController(OpenPublicFile openPublicFile) {
		this.openPublicFile = openPublicFile;
	}

	/** Browsers remember the answer for an hour less than the link works, so they never use an expired one. */
	@GetMapping("/api/public/media/{mediaId}")
	ResponseEntity<Void> open(@PathVariable UUID mediaId) {
		return ResponseEntity.status(HttpStatus.FOUND).location(URI.create(openPublicFile.execute(mediaId)))
				.cacheControl(CacheControl.maxAge(OpenPublicFile.LINK_LIFETIME.minusHours(1)).cachePublic()).build();
	}

}
