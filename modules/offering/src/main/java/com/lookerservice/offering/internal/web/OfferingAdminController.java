package com.lookerservice.offering.internal.web;

import java.util.List;
import java.util.UUID;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.lookerservice.offering.internal.usecase.staff.ClearFlag;
import com.lookerservice.offering.internal.usecase.staff.ListFlagged;
import com.lookerservice.offering.internal.usecase.view.FindServices;
import com.lookerservice.offering.models.OfferedService;

@RestController
@RequestMapping("/api/admin/offering")
class OfferingAdminController {

	private final ListFlagged listFlagged;
	private final FindServices findServices;
	private final ClearFlag clearFlag;

	OfferingAdminController(ListFlagged listFlagged, FindServices findServices, ClearFlag clearFlag) {
		this.listFlagged = listFlagged;
		this.findServices = findServices;
		this.clearFlag = clearFlag;
	}

	/** All services of a provider, also those that clients cannot see. */
	@GetMapping("/providers/{providerId}/services")
	@PreAuthorize("hasAuthority('providers.read')")
	List<OfferedService> ofProvider(@PathVariable UUID providerId) {
		return findServices.execute(providerId);
	}

	@GetMapping("/flagged")
	@PreAuthorize("hasAuthority('providers.read')")
	List<OfferedService> flagged(@RequestParam(defaultValue = "0") @Min(0) int page,
			@RequestParam(defaultValue = "50") @Min(1) @Max(100) int size) {
		return listFlagged.execute(page, size);
	}

	@PostMapping("/services/{id}/clear-flag")
	@PreAuthorize("hasAuthority('providers.moderate')")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void clearFlag(@PathVariable UUID id) {
		clearFlag.execute(id);
	}

}
