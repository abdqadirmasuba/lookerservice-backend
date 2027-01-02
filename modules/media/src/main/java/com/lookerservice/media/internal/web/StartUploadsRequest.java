package com.lookerservice.media.internal.web;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

record StartUploadsRequest(@NotEmpty @Size(max = 10) List<@NotNull @Valid FileRequest> files) {
}
