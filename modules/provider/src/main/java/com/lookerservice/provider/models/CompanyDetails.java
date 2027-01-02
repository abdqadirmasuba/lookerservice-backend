package com.lookerservice.provider.models;

import java.util.UUID;

/**
 * @param legalName private: only for its managers and staff
 * @param slug names it in the address of its page; null until it is approved
 */
public record CompanyDetails(UUID id, String brandName, String legalName, String slug, String about, UUID photoId,
		String photoUrl, ReviewStatus status, boolean closed) {
}
