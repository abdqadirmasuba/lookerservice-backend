package com.lookerservice.media.internal.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import com.lookerservice.media.internal.domain.AnnouncedFile;
import com.lookerservice.media.models.MediaPurpose;

/** @param sizeBytes the exact size of the file */
record FileRequest(@NotNull MediaPurpose purpose, @NotBlank String contentType, @NotNull @Positive Long sizeBytes) {

	AnnouncedFile toFile() {
		return new AnnouncedFile(purpose, contentType, sizeBytes);
	}

}
