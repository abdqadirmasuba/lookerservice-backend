package com.lookerservice.provider.internal.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import com.lookerservice.provider.models.ContactChannel;

record ContactRequest(@NotNull ContactChannel channel, @NotBlank @Size(max = 300) String value) {
}
