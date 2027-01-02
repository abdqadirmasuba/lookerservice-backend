package com.lookerservice.media.internal.domain;

import com.lookerservice.media.models.MediaPurpose;

/** What somebody says they will upload. */
public record AnnouncedFile(MediaPurpose purpose, String contentType, long sizeBytes) {
}
