package com.lookerservice.platform.notifications.internal.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

record DeviceRequest(@NotBlank @Size(max = 500) String pushToken) {
}
