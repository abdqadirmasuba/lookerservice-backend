package com.lookerservice.provider.internal.web;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

record HoursRequest(@NotNull @Size(max = 7) List<@NotNull @Valid DayRequest> days) {
}
