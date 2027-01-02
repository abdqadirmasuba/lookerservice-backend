package com.lookerservice.provider.internal.domain;

import java.util.ArrayList;
import java.util.List;

import com.lookerservice.provider.models.CompanyDetails;
import com.lookerservice.provider.models.ProviderDetails;

/** What must be filled in before a review. Services and documents are checked by their own modules. */
public final class Completeness {

	private Completeness() {
	}

	public static List<ProfilePart> missing(ProviderDetails provider) {
		var missing = new ArrayList<ProfilePart>();
		if (provider.about() == null) {
			missing.add(ProfilePart.ABOUT);
		}
		if (provider.location() == null) {
			missing.add(ProfilePart.LOCATION);
		}
		if (provider.hours().isEmpty()) {
			missing.add(ProfilePart.HOURS);
		}
		if (provider.contactChannels().isEmpty()) {
			missing.add(ProfilePart.CONTACTS);
		}
		return missing;
	}

	public static List<ProfilePart> missing(CompanyDetails company) {
		return company.legalName() == null ? List.of(ProfilePart.LEGAL_NAME) : List.of();
	}

}
