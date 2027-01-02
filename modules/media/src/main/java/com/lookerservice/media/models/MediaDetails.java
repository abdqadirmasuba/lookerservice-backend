package com.lookerservice.media.models;

import java.util.UUID;

/**
 * A file that is ready to use.
 *
 * @param url where everyone can see it, as a path on this API that never changes; null for a document
 * @param width only for photos
 * @param height only for photos
 * @param durationSeconds only for videos
 */
public record MediaDetails(UUID id, MediaPurpose purpose, MediaKind kind, String url, String contentType,
		long sizeBytes, Integer width, Integer height, Integer durationSeconds) {
}
