package com.lookerservice.staff.internal.domain;

import java.util.Collection;
import java.util.Set;
import java.util.stream.Collectors;

/** What someone may do, or what a role allows. */
public record Access(boolean everything, Set<String> permissions) {

	public static final Access NONE = new Access(false, Set.of());

	public static Access of(Collection<Role> roles) {
		return new Access(roles.stream().anyMatch(Role::allPermissions),
				roles.stream().flatMap(role -> role.permissions().stream()).collect(Collectors.toUnmodifiableSet()));
	}

	public boolean allows(String permission) {
		return everything || permissions.contains(permission);
	}

	/** Nobody can hand out, or take away, more than they have themselves. */
	public boolean covers(Access other) {
		return everything || (!other.everything && permissions.containsAll(other.permissions));
	}

}
