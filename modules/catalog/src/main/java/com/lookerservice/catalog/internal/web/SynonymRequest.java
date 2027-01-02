package com.lookerservice.catalog.internal.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** @param language a code such as {@code en} or {@code lg} */
record SynonymRequest(@NotBlank @Size(max = 100) String term, @NotNull @Pattern(regexp = "[a-z]{2,3}") String language) {
}
