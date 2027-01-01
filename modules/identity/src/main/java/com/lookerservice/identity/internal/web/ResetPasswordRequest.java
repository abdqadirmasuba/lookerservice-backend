package com.lookerservice.identity.internal.web;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

record ResetPasswordRequest(@NotNull UUID challengeId, @NotBlank String code, @NotBlank String newPassword) {
}
