package com.lookerservice.provider.internal.domain;

import java.util.List;

import com.lookerservice.provider.models.CompanyDetails;
import com.lookerservice.provider.models.RequestedChange;

/** Everything about a company, for its managers and for staff. Never for clients, because it holds the legal name. */
public record CompanyOverview(CompanyDetails details, List<ProfilePart> missing, RequestedChange requestedChange,
		boolean flagged) {
}
