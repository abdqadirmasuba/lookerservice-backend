package com.lookerservice.provider.internal.domain;

import java.util.List;

import com.lookerservice.provider.models.CompanyDetails;
import com.lookerservice.provider.models.ProviderDetails;

/** @param businesses only those that clients can see */
public record CompanyPage(CompanyDetails company, List<ProviderDetails> businesses) {
}
