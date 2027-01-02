package com.lookerservice.catalog.internal.domain;

import java.util.List;

public record ServiceWithSynonyms(CatalogService service, List<Synonym> synonyms) {
}
