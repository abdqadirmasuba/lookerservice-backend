package com.lookerservice.provider.internal.web;

import java.util.List;

import com.lookerservice.provider.internal.domain.CompanyPage;

/** The legal name is private, so it is not in here. */
record PublicCompanyResponse(String name, String slug, String about, String photoUrl, List<PublicBusinessResponse> businesses) {

	static PublicCompanyResponse of(CompanyPage page) {
		var company = page.company();
		return new PublicCompanyResponse(company.brandName(), company.slug(), company.about(), company.photoUrl(),
				page.businesses().stream().map(PublicBusinessResponse::of).toList());
	}

}
