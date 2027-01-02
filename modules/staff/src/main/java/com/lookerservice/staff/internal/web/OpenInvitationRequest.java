package com.lookerservice.staff.internal.web;

import jakarta.validation.constraints.NotBlank;

record OpenInvitationRequest(@NotBlank String token) {
}
