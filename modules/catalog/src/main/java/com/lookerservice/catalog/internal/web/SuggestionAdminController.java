package com.lookerservice.catalog.internal.web;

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

import com.lookerservice.catalog.internal.domain.CatalogService;
import com.lookerservice.catalog.internal.domain.Suggestion;
import com.lookerservice.catalog.internal.domain.SuggestionStatus;
import com.lookerservice.catalog.internal.usecase.suggestion.ApproveSuggestion;
import com.lookerservice.catalog.internal.usecase.suggestion.ListSuggestions;
import com.lookerservice.catalog.internal.usecase.suggestion.MergeSuggestion;
import com.lookerservice.catalog.internal.usecase.suggestion.RejectSuggestion;

@RestController
@RequestMapping("/api/admin/catalog/suggestions")
class SuggestionAdminController {

	private final ListSuggestions listSuggestions;
	private final ApproveSuggestion approveSuggestion;
	private final MergeSuggestion mergeSuggestion;
	private final RejectSuggestion rejectSuggestion;

	SuggestionAdminController(ListSuggestions listSuggestions, ApproveSuggestion approveSuggestion,
			MergeSuggestion mergeSuggestion, RejectSuggestion rejectSuggestion) {
		this.listSuggestions = listSuggestions;
		this.approveSuggestion = approveSuggestion;
		this.mergeSuggestion = mergeSuggestion;
		this.rejectSuggestion = rejectSuggestion;
	}

	/** Oldest first. */
	@GetMapping
	@PreAuthorize("hasAuthority('suggestions.decide')")
	List<Suggestion> all(@RequestParam(defaultValue = "PENDING") SuggestionStatus status,
			@RequestParam(defaultValue = "0") @Min(0) int page,
			@RequestParam(defaultValue = "50") @Min(1) @Max(100) int size) {
		return listSuggestions.execute(status, page, size);
	}

	@PostMapping("/{id}/approve")
	@PreAuthorize("hasAuthority('suggestions.decide')")
	CatalogService approve(@PathVariable UUID id, @Valid @RequestBody ServiceRequest request) {
		return approveSuggestion.execute(id, request.groupId(), request.name(), request.permitRequired());
	}

	@PostMapping("/{id}/merge")
	@PreAuthorize("hasAuthority('suggestions.decide')")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void merge(@PathVariable UUID id, @Valid @RequestBody MergeIntoRequest request) {
		mergeSuggestion.execute(id, request.serviceId());
	}

	@PostMapping("/{id}/reject")
	@PreAuthorize("hasAuthority('suggestions.decide')")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void reject(@PathVariable UUID id) {
		rejectSuggestion.execute(id);
	}

}
