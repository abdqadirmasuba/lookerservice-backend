package com.lookerservice.identity.internal.web;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** @param device a name the user recognises, such as "Samsung A14"; optional */
record ConfirmCodeRequest(@NotNull UUID challengeId, @NotBlank String code, @Size(max = 100) String device) {
}
