package com.lookerservice.provider.internal.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

record SuspendRequest(@NotBlank @Size(max = 500) String reason) {
}
