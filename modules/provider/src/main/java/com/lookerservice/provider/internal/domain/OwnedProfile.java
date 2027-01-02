package com.lookerservice.provider.internal.domain;

import java.util.List;

/**
 * What an account owns.
 *
 * @param company null for an individual, and for a business that stands alone
 * @param providers the individual or business, or all businesses of the company; empty when they own nothing
 */
public record OwnedProfile(CompanyOverview company, List<ProviderOverview> providers) {
}
