package com.lookerservice.membership.internal.usecase.owner;

import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.membership.internal.persistence.ManagerRepository;
import com.lookerservice.membership.models.ProfileRef;
import com.lookerservice.platform.audit.AuditApi;
import com.lookerservice.platform.errors.ApiException;

@Component
public class AddOwner {

	private final ManagerRepository managers;
	private final AuditApi audit;

	public AddOwner(ManagerRepository managers, AuditApi audit) {
		this.managers = managers;
		this.audit = audit;
	}

	@Transactional
	public void execute(UUID userId, ProfileRef profile) {
		if (!managers.addOwner(userId, profile)) {
			throw ApiException.conflict("already_owner",
					"An account can own one individual profile, business or company. Use another account for a second one.");
		}
		audit.record("membership.owner_added", profile.type().name().toLowerCase(), profile.id(), null,
				Map.of("userId", userId));
	}

}
