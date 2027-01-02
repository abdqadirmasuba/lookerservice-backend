package com.lookerservice.provider.internal.web;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

record CompanyRequest(@NotBlank @Size(max = 100) String brandName, @Size(max = 200) String legalName,
		@Size(max = 1000) String about, UUID photoId) {
}
