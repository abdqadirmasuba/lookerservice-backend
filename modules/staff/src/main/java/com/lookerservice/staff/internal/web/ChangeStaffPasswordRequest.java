package com.lookerservice.staff.internal.web;

import jakarta.validation.constraints.NotBlank;

record ChangeStaffPasswordRequest(@NotBlank String currentPassword, @NotBlank String newPassword) {
}
