package com.lookerservice.provider.internal.web;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

record IntroductionRequest(@NotBlank @Size(max = 100) String name, @Size(max = 1000) String about, UUID photoId) {
}
