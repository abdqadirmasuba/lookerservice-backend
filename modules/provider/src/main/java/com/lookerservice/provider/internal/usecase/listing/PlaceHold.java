package com.lookerservice.provider.internal.usecase.listing;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.platform.audit.AuditApi;
import com.lookerservice.platform.errors.ApiException;
import com.lookerservice.provider.internal.domain.Hold;
import com.lookerservice.provider.internal.persistence.HoldRepository;
import com.lookerservice.provider.internal.usecase.access.LockProvider;
import com.lookerservice.provider.models.HoldType;
import com.lookerservice.provider.models.ReviewStatus;

/** Hides an approved provider. Placing the same hold twice does nothing new. */
@Component
public class PlaceHold {

	private final LockProvider lockProvider;
	private final HoldRepository holds;
	private final AnnounceChanges announceChanges;
	private final AuditApi audit;

	public PlaceHold(LockProvider lockProvider, HoldRepository holds, AnnounceChanges announceChanges,
			AuditApi audit) {
		this.lockProvider = lockProvider;
		this.holds = holds;
		this.announceChanges = announceChanges;
		this.audit = audit;
	}

	/** @param reason can be null */
	@Transactional
	public void execute(UUID providerId, HoldType type, String reason) {
		if (lockProvider.execute(providerId).status() != ReviewStatus.APPROVED) {
			throw ApiException.conflict("not_approved", "This provider is not approved yet, so clients do not see it.");
		}
		announceChanges.execute(List.of(providerId), () -> {
			if (holds.place(providerId, type, reason)) {
				audit.record("provider.hold_placed", "provider", providerId, null, new Hold(type, reason, null));
			}
		});
	}

}
