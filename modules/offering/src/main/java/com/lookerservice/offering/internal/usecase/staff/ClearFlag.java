package com.lookerservice.offering.internal.usecase.staff;

import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.offering.internal.domain.OfferingErrors;
import com.lookerservice.offering.internal.persistence.ProviderServiceRepository;
import com.lookerservice.platform.audit.AuditApi;

/** Staff looked at the text and there is no phone number in it. */
@Component
public class ClearFlag {

	private final ProviderServiceRepository services;
	private final AuditApi audit;

	public ClearFlag(ProviderServiceRepository services, AuditApi audit) {
		this.services = services;
		this.audit = audit;
	}

	@Transactional
	public void execute(UUID id) {
		services.lock(id).orElseThrow(OfferingErrors::serviceNotFound);
		services.changeFlag(id, false);
		audit.record("offering.flag_cleared", "provider_service", id, null, null);
	}

}
