package com.lookerservice.media.internal.processing;

import com.lookerservice.media.internal.domain.FileType;

public record ShrunkPhoto(byte[] content, FileType type, int width, int height) {
}
