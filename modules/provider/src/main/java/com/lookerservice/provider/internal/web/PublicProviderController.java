package com.lookerservice.provider.internal.web;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.lookerservice.provider.internal.usecase.view.OpenCompanyPage;
import com.lookerservice.provider.internal.usecase.view.OpenProviderPage;

@RestController
@RequestMapping("/api/public")
class PublicProviderController {

	private final OpenProviderPage openProviderPage;
	private final OpenCompanyPage openCompanyPage;

	PublicProviderController(OpenProviderPage openProviderPage, OpenCompanyPage openCompanyPage) {
		this.openProviderPage = openProviderPage;
		this.openCompanyPage = openCompanyPage;
	}

	@GetMapping("/providers/{slug}")
	PublicProviderResponse provider(@PathVariable String slug) {
		return PublicProviderResponse.of(openProviderPage.execute(slug));
	}

	@GetMapping("/companies/{slug}")
	PublicCompanyResponse company(@PathVariable String slug) {
		return PublicCompanyResponse.of(openCompanyPage.execute(slug));
	}

}
