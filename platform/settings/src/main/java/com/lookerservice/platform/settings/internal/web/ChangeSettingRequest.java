package com.lookerservice.platform.settings.internal.web;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

record ChangeSettingRequest(@NotNull @Size(max = 2000) String value) {
}
