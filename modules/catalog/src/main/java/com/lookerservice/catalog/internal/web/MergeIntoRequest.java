package com.lookerservice.catalog.internal.web;

import java.util.UUID;

import jakarta.validation.constraints.NotNull;

/** @param serviceId the service to keep */
record MergeIntoRequest(@NotNull UUID serviceId) {
}
