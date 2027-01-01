package com.lookerservice.identity.internal.web;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** @param contact an email address or phone number */
record SignUpRequest(@NotBlank String contact, @NotBlank String password, @NotBlank @Size(max = 100) String firstName,
		@Size(max = 100) String lastName, @NotNull @AssertTrue Boolean acceptedTerms,
		@NotNull @AssertTrue Boolean acceptedDataAbroad) {
}
