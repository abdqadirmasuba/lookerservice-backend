package com.lookerservice.staff.internal.web;

import jakarta.validation.constraints.NotBlank;

record StaffRefreshRequest(@NotBlank String refreshToken) {
}
