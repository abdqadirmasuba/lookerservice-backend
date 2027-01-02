package com.lookerservice.provider.internal.web;

import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.lookerservice.provider.internal.domain.Provider;
import com.lookerservice.provider.internal.usecase.listing.LiftHold;
import com.lookerservice.provider.internal.usecase.listing.PlaceHold;
import com.lookerservice.provider.internal.usecase.staff.ClearFlag;
import com.lookerservice.provider.internal.usecase.staff.SearchProviders;
import com.lookerservice.provider.internal.usecase.view.ShowCompany;
import com.lookerservice.provider.internal.usecase.view.ShowProvider;
import com.lookerservice.provider.models.HoldType;
import com.lookerservice.provider.models.ReviewStatus;

@RestController
@RequestMapping("/api/admin/providers")
class ProviderAdminController {

	private final SearchProviders searchProviders;
	private final ShowProvider showProvider;
	private final ShowCompany showCompany;
	private final PlaceHold placeHold;
	private final LiftHold liftHold;
	private final ClearFlag clearFlag;

	ProviderAdminController(SearchProviders searchProviders, ShowProvider showProvider, ShowCompany showCompany,
			PlaceHold placeHold, LiftHold liftHold, ClearFlag clearFlag) {
		this.searchProviders = searchProviders;
		this.showProvider = showProvider;
		this.showCompany = showCompany;
		this.placeHold = placeHold;
		this.liftHold = liftHold;
		this.clearFlag = clearFlag;
	}

	/** Newest first. {@code flagged=true} gives those whose text may hold a phone number. */
	@GetMapping
	@PreAuthorize("hasAuthority('providers.read')")
	List<Provider> search(@RequestParam(required = false) String name, @RequestParam(required = false) ReviewStatus status,
			@RequestParam(required = false) Boolean flagged, @RequestParam(defaultValue = "0") @Min(0) int page,
			@RequestParam(defaultValue = "50") @Min(1) @Max(100) int size) {
		return searchProviders.execute(name, status, flagged, page, size);
	}

	@GetMapping("/{id}")
	@PreAuthorize("hasAuthority('providers.read')")
	StaffProviderResponse provider(@PathVariable UUID id) {
		var provider = showProvider.execute(id);
		var companyId = provider.details().companyId();
		return new StaffProviderResponse(provider, companyId == null ? null : showCompany.execute(companyId));
	}

	/** The owner sees the reason. */
	@PostMapping("/{id}/suspend")
	@PreAuthorize("hasAuthority('providers.moderate')")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void suspend(@PathVariable UUID id, @Valid @RequestBody SuspendRequest request) {
		placeHold.execute(id, HoldType.SUSPENDED, request.reason().strip());
	}

	@PostMapping("/{id}/restore")
	@PreAuthorize("hasAuthority('providers.moderate')")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void restore(@PathVariable UUID id) {
		liftHold.execute(id, HoldType.SUSPENDED);
	}

	@PostMapping("/{id}/clear-flag")
	@PreAuthorize("hasAuthority('providers.moderate')")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void clearFlag(@PathVariable UUID id) {
		clearFlag.execute(id);
	}

}
