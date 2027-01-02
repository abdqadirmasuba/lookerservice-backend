package com.lookerservice.offering.internal.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

record SuggestRequest(@NotBlank @Size(max = 100) String name) {
}
