package com.lookerservice.catalog.internal.web;

import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.lookerservice.catalog.internal.domain.CatalogService;
import com.lookerservice.catalog.internal.domain.GroupWithServices;
import com.lookerservice.catalog.internal.domain.ServiceGroup;
import com.lookerservice.catalog.internal.domain.Synonym;
import com.lookerservice.catalog.internal.usecase.group.AddGroup;
import com.lookerservice.catalog.internal.usecase.group.ChangeGroup;
import com.lookerservice.catalog.internal.usecase.service.AddService;
import com.lookerservice.catalog.internal.usecase.service.ChangeService;
import com.lookerservice.catalog.internal.usecase.service.ListCatalog;
import com.lookerservice.catalog.internal.usecase.service.MergeServices;
import com.lookerservice.catalog.internal.usecase.service.ReplaceSynonyms;
import com.lookerservice.catalog.internal.usecase.service.RestoreService;
import com.lookerservice.catalog.internal.usecase.service.RetireService;

@RestController
@RequestMapping("/api/admin/catalog")
class CatalogAdminController {

	private final ListCatalog listCatalog;
	private final AddGroup addGroup;
	private final ChangeGroup changeGroup;
	private final AddService addService;
	private final ChangeService changeService;
	private final ReplaceSynonyms replaceSynonyms;
	private final RetireService retireService;
	private final RestoreService restoreService;
	private final MergeServices mergeServices;

	CatalogAdminController(ListCatalog listCatalog, AddGroup addGroup, ChangeGroup changeGroup, AddService addService,
			ChangeService changeService, ReplaceSynonyms replaceSynonyms, RetireService retireService,
			RestoreService restoreService, MergeServices mergeServices) {
		this.listCatalog = listCatalog;
		this.addGroup = addGroup;
		this.changeGroup = changeGroup;
		this.addService = addService;
		this.changeService = changeService;
		this.replaceSynonyms = replaceSynonyms;
		this.retireService = retireService;
		this.restoreService = restoreService;
		this.mergeServices = mergeServices;
	}

	/** Also shows services that are retired or merged. */
	@GetMapping
	@PreAuthorize("hasAnyAuthority('catalog.write', 'suggestions.decide')")
	List<GroupWithServices> all() {
		return listCatalog.execute(true);
	}

	@PostMapping("/groups")
	@PreAuthorize("hasAuthority('catalog.write')")
	@ResponseStatus(HttpStatus.CREATED)
	ServiceGroup addGroup(@Valid @RequestBody ServiceGroupRequest request) {
		return addGroup.execute(request.name(), request.icon(), request.sortOrder());
	}

	@PutMapping("/groups/{id}")
	@PreAuthorize("hasAuthority('catalog.write')")
	ServiceGroup changeGroup(@PathVariable UUID id, @Valid @RequestBody ServiceGroupRequest request) {
		return changeGroup.execute(id, request.name(), request.icon(), request.sortOrder());
	}

	@PostMapping("/services")
	@PreAuthorize("hasAuthority('catalog.write')")
	@ResponseStatus(HttpStatus.CREATED)
	CatalogService addService(@Valid @RequestBody ServiceRequest request) {
		return addService.execute(request.groupId(), request.name(), request.permitRequired());
	}

	@PutMapping("/services/{id}")
	@PreAuthorize("hasAuthority('catalog.write')")
	CatalogService changeService(@PathVariable UUID id, @Valid @RequestBody ServiceRequest request) {
		return changeService.execute(id, request.groupId(), request.name(), request.permitRequired());
	}

	/** Replaces the whole list. */
	@PutMapping("/services/{id}/synonyms")
	@PreAuthorize("hasAuthority('catalog.write')")
	List<Synonym> replaceSynonyms(@PathVariable UUID id, @Valid @RequestBody SynonymsRequest request) {
		return replaceSynonyms.execute(id,
				request.synonyms().stream().map(word -> new Synonym(word.term(), word.language())).toList());
	}

	@PostMapping("/services/{id}/retire")
	@PreAuthorize("hasAuthority('catalog.write')")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void retire(@PathVariable UUID id) {
		retireService.execute(id);
	}

	@PostMapping("/services/{id}/restore")
	@PreAuthorize("hasAuthority('catalog.write')")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void restore(@PathVariable UUID id) {
		restoreService.execute(id);
	}

	/** Cannot be undone. */
	@PostMapping("/services/{id}/merge")
	@PreAuthorize("hasAuthority('catalog.write')")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void merge(@PathVariable UUID id, @Valid @RequestBody MergeIntoRequest request) {
		mergeServices.execute(id, request.serviceId());
	}

}
