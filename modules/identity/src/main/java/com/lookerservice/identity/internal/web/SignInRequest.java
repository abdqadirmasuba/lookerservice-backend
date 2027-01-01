package com.lookerservice.identity.internal.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

record SignInRequest(@NotBlank String contact, @NotBlank String password, @Size(max = 100) String device) {
}
