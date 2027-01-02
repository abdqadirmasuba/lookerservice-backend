package com.lookerservice.offering.internal.web;

import java.util.Set;
import java.util.UUID;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

record AddServicesRequest(@NotEmpty @Size(max = 30) Set<@NotNull UUID> serviceIds) {
}
