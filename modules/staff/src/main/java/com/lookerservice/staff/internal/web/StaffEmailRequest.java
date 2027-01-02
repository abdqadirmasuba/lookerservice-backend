package com.lookerservice.staff.internal.web;

import jakarta.validation.constraints.NotBlank;

record StaffEmailRequest(@NotBlank String email) {
}
