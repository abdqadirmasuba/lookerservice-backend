package com.lookerservice.identity.internal.web;

import jakarta.validation.constraints.NotBlank;

/**
 * @param contact the new email address or phone number
 * @param password this, or a new Google ID token for someone without a password
 */
record ChangeContactRequest(@NotBlank String contact, String password, String googleIdToken) {
}
