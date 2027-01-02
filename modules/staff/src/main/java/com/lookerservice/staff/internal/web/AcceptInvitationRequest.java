package com.lookerservice.staff.internal.web;

import jakarta.validation.constraints.NotBlank;

/** @param code 6 digits from the authenticator app */
record AcceptInvitationRequest(@NotBlank String token, @NotBlank String password, @NotBlank String code) {
}
