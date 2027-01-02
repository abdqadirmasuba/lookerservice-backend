package com.lookerservice.provider.internal.web;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

record ContactsRequest(@NotNull @Size(max = 10) List<@NotNull @Valid ContactRequest> contacts) {
}
