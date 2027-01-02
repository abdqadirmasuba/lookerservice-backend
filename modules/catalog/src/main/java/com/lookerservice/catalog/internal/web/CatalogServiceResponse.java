package com.lookerservice.catalog.internal.web;

import java.util.List;
import java.util.UUID;

import com.lookerservice.catalog.internal.domain.ServiceWithSynonyms;
import com.lookerservice.catalog.internal.domain.Synonym;

/** The synonyms let the website and app find a service while someone types. */
record CatalogServiceResponse(UUID id, String name, String slug, boolean permitRequired, List<String> synonyms) {

	static CatalogServiceResponse of(ServiceWithSynonyms found) {
		return new CatalogServiceResponse(found.service().id(), found.service().name(), found.service().slug(),
				found.service().permitRequired(), found.synonyms().stream().map(Synonym::term).toList());
	}

}
