package com.lookerservice.provider.internal.usecase.listing;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.platform.audit.AuditApi;
import com.lookerservice.provider.internal.persistence.HoldRepository;
import com.lookerservice.provider.internal.usecase.access.LockProvider;
import com.lookerservice.provider.models.HoldType;

/** The provider is visible again when no other hold is left. */
@Component
public class LiftHold {

	private final LockProvider lockProvider;
	private final HoldRepository holds;
	private final AnnounceChanges announceChanges;
	private final AuditApi audit;

	public LiftHold(LockProvider lockProvider, HoldRepository holds, AnnounceChanges announceChanges,
			AuditApi audit) {
		this.lockProvider = lockProvider;
		this.holds = holds;
		this.announceChanges = announceChanges;
		this.audit = audit;
	}

	@Transactional
	public void execute(UUID providerId, HoldType type) {
		lockProvider.execute(providerId);
		announceChanges.execute(List.of(providerId), () -> {
			if (holds.lift(providerId, type)) {
				audit.record("provider.hold_lifted", "provider", providerId, Map.of("type", type), null);
			}
		});
	}

}
