package com.lookerservice.staff.internal.web;

import jakarta.validation.constraints.NotBlank;

record StaffSignInRequest(@NotBlank String email, @NotBlank String password) {
}
