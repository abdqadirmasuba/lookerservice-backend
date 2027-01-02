package com.lookerservice.media.internal.domain;

import java.time.Instant;
import java.util.Map;

/**
 * Where the website or app sends the file, with a PUT request.
 *
 * @param headers must be sent exactly like this, or the storage refuses the file
 */
public record UploadLink(String url, Map<String, String> headers, Instant expiresAt) {
}
