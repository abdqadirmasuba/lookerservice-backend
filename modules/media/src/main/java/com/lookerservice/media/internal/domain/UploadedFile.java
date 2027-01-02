package com.lookerservice.media.internal.domain;

/**
 * A file that arrived in the storage but is not checked yet.
 *
 * @param version changes when the file is replaced, so what we keep is exactly what we checked
 */
public record UploadedFile(String storageKey, long sizeBytes, String version) {
}
