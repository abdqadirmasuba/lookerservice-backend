package com.lookerservice.provider.internal.web;

import com.lookerservice.provider.internal.domain.CompanyOverview;
import com.lookerservice.provider.internal.domain.ProviderOverview;

/** @param company null when there is none */
record StaffProviderResponse(ProviderOverview provider, CompanyOverview company) {
}
