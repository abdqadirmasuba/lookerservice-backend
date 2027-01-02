package com.lookerservice.staff.internal.web;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** @param code 6 digits from the authenticator app, or a recovery code */
record SecondFactorRequest(@NotNull UUID signInId, @NotBlank String code) {
}
