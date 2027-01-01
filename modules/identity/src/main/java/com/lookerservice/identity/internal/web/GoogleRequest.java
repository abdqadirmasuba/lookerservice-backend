package com.lookerservice.identity.internal.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * @param idToken the ID token that Google gave to the website or mobile app
 * @param acceptedTerms both consents can be left out when the person already has an account
 */
record GoogleRequest(@NotBlank String idToken, Boolean acceptedTerms, Boolean acceptedDataAbroad,
		@Size(max = 100) String device) {

	boolean consented() {
		return Boolean.TRUE.equals(acceptedTerms) && Boolean.TRUE.equals(acceptedDataAbroad);
	}

}
