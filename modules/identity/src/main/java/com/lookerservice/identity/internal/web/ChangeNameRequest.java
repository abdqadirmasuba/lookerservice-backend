package com.lookerservice.identity.internal.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

record ChangeNameRequest(@NotBlank @Size(max = 100) String firstName, @Size(max = 100) String lastName) {
}
