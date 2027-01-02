package com.lookerservice.staff.internal.domain;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import com.lookerservice.platform.errors.ApiException;
import com.lookerservice.platform.security.models.Permission;

/** Every permission that the modules and helpers have declared, sorted by code. */
@Component
public class DeclaredPermissions {

	private final List<Permission> permissions;

	public DeclaredPermissions(ObjectProvider<Permission> permissions) {
		this.permissions = permissions.stream().sorted(Comparator.comparing(Permission::code)).toList();
	}

	public List<Permission> all() {
		return permissions;
	}

	/** The codes to put in an access token. */
	public Set<String> codes(Access access) {
		return permissions.stream().map(Permission::code).filter(access::allows).collect(Collectors.toCollection(TreeSet::new));
	}

	public void checkExist(Set<String> codes) {
		if (!codes(new Access(true, Set.of())).containsAll(codes)) {
			throw ApiException.invalid("permission_not_found", "One of these permissions does not exist.");
		}
	}

}
