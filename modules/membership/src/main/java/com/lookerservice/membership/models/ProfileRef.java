package com.lookerservice.membership.models;

import java.util.UUID;

/** Something that people manage. The provider module has the rest. */
public record ProfileRef(ProfileType type, UUID id) {

	public static ProfileRef provider(UUID id) {
		return new ProfileRef(ProfileType.PROVIDER, id);
	}

	public static ProfileRef company(UUID id) {
		return new ProfileRef(ProfileType.COMPANY, id);
	}

}
