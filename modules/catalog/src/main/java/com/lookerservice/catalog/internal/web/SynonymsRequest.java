package com.lookerservice.catalog.internal.web;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

record SynonymsRequest(@NotNull @Size(max = 50) List<@NotNull @Valid SynonymRequest> synonyms) {
}
