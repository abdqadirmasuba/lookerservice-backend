package com.lookerservice.offering.internal.domain;

import java.util.UUID;

/** A photo or video as the owner sends it. */
public record PortfolioEntry(UUID mediaId, PortfolioKind kind, String caption) {

	public PortfolioEntry {
		caption = caption == null || caption.isBlank() ? null : caption.strip();
	}

}
