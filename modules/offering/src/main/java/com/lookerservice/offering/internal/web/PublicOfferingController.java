package com.lookerservice.offering.internal.web;

import java.util.List;
import java.util.UUID;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.lookerservice.offering.internal.usecase.view.ShowPublicServices;
import com.lookerservice.offering.models.OfferedService;

@RestController
@RequestMapping("/api/public/providers/{providerId}/services")
class PublicOfferingController {

	private final ShowPublicServices showPublicServices;

	PublicOfferingController(ShowPublicServices showPublicServices) {
		this.showPublicServices = showPublicServices;
	}

	@GetMapping
	List<OfferedService> all(@PathVariable UUID providerId) {
		return showPublicServices.execute(providerId);
	}

}
