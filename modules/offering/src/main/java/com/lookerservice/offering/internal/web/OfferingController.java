package com.lookerservice.offering.internal.web;

import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.lookerservice.offering.internal.usecase.service.AddServices;
import com.lookerservice.offering.internal.usecase.service.RemoveService;
import com.lookerservice.offering.internal.usecase.service.SaveService;
import com.lookerservice.offering.internal.usecase.service.SuggestService;
import com.lookerservice.offering.internal.usecase.view.ShowMyServices;
import com.lookerservice.offering.models.OfferedService;

/** For the managers of a provider. */
@RestController
@RequestMapping("/api/providers/{providerId}")
class OfferingController {

	private final ShowMyServices showMyServices;
	private final AddServices addServices;
	private final SaveService saveService;
	private final RemoveService removeService;
	private final SuggestService suggestService;

	OfferingController(ShowMyServices showMyServices, AddServices addServices, SaveService saveService,
			RemoveService removeService, SuggestService suggestService) {
		this.showMyServices = showMyServices;
		this.addServices = addServices;
		this.saveService = saveService;
		this.removeService = removeService;
		this.suggestService = suggestService;
	}

	@GetMapping("/services")
	List<OfferedService> all(@PathVariable UUID providerId) {
		return showMyServices.execute(providerId);
	}

	/** Answers with all services. */
	@PostMapping("/services")
	List<OfferedService> add(@PathVariable UUID providerId, @Valid @RequestBody AddServicesRequest request) {
		return addServices.execute(providerId, request.serviceIds());
	}

	@PutMapping("/services/{id}")
	OfferedService save(@PathVariable UUID providerId, @PathVariable UUID id, @Valid @RequestBody SaveServiceRequest request) {
		return saveService.execute(providerId, id, request.toEdit());
	}

	@DeleteMapping("/services/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void remove(@PathVariable UUID providerId, @PathVariable UUID id) {
		removeService.execute(providerId, id);
	}

	@PostMapping("/service-suggestions")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void suggest(@PathVariable UUID providerId, @Valid @RequestBody SuggestRequest request) {
		suggestService.execute(providerId, request.name());
	}

}
