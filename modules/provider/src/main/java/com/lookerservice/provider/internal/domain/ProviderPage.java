package com.lookerservice.provider.internal.domain;

import com.lookerservice.provider.models.CompanyDetails;
import com.lookerservice.provider.models.ProviderDetails;

/** @param company null when there is none */
public record ProviderPage(ProviderDetails provider, CompanyDetails company) {
}
