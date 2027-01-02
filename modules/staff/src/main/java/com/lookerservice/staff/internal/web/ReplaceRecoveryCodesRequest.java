package com.lookerservice.staff.internal.web;

import jakarta.validation.constraints.NotBlank;

record ReplaceRecoveryCodesRequest(@NotBlank String code) {
}
