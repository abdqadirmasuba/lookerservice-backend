package com.lookerservice.staff.internal.web;

import jakarta.validation.constraints.NotBlank;

/** @param code 6 digits from the authenticator app, or a recovery code */
record ResetStaffPasswordRequest(@NotBlank String token, @NotBlank String newPassword, @NotBlank String code) {
}
