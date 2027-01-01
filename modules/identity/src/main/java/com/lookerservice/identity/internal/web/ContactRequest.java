package com.lookerservice.identity.internal.web;

import jakarta.validation.constraints.NotBlank;

/** @param contact an email address or phone number */
record ContactRequest(@NotBlank String contact) {
}
