package com.lookerservice.offering.internal.web;

import java.util.UUID;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import com.lookerservice.offering.internal.domain.PortfolioEntry;
import com.lookerservice.offering.internal.domain.PortfolioKind;

record PortfolioItemRequest(@NotNull UUID mediaId, @NotNull PortfolioKind kind, @Size(max = 200) String caption) {

	PortfolioEntry toEntry() {
		return new PortfolioEntry(mediaId, kind, caption);
	}

}
