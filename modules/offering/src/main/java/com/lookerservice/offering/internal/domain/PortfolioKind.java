package com.lookerservice.offering.internal.domain;

import com.lookerservice.media.models.MediaPurpose;

public enum PortfolioKind {

	PHOTO(MediaPurpose.SERVICE_PHOTO), VIDEO(MediaPurpose.SERVICE_VIDEO);

	private final MediaPurpose purpose;

	PortfolioKind(MediaPurpose purpose) {
		this.purpose = purpose;
	}

	public MediaPurpose purpose() {
		return purpose;
	}

}
