package com.lookerservice.catalog.internal.web;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.lookerservice.catalog.internal.usecase.service.ListCatalog;

@RestController
class CatalogController {

	private final ListCatalog listCatalog;

	CatalogController(ListCatalog listCatalog) {
		this.listCatalog = listCatalog;
	}

	/** Every group with its services. */
	@GetMapping("/api/public/catalog")
	List<CatalogGroupResponse> catalog() {
		return listCatalog.execute(false).stream().map(CatalogGroupResponse::of).toList();
	}

}
