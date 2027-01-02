package com.lookerservice.provider.internal.usecase.review;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.membership.models.ProfileRef;
import com.lookerservice.membership.models.ProfileType;
import com.lookerservice.platform.audit.AuditApi;
import com.lookerservice.provider.internal.persistence.RequestedChangeRepository;
import com.lookerservice.provider.internal.usecase.access.CheckManager;
import com.lookerservice.provider.internal.usecase.access.LockCompany;
import com.lookerservice.provider.internal.usecase.access.LockProvider;

/** The owner no longer wants the new name or place. */
@Component
public class CancelChange {

	private final CheckManager checkManager;
	private final RequestedChangeRepository changes;
	private final LockProvider lockProvider;
	private final LockCompany lockCompany;
	private final AuditApi audit;

	public CancelChange(CheckManager checkManager, RequestedChangeRepository changes, LockProvider lockProvider,
			LockCompany lockCompany, AuditApi audit) {
		this.checkManager = checkManager;
		this.changes = changes;
		this.lockProvider = lockProvider;
		this.lockCompany = lockCompany;
		this.audit = audit;
	}

	@Transactional
	public void execute(ProfileRef profile) {
		checkManager.execute(profile);
		if (profile.type() == ProfileType.COMPANY) {
			lockCompany.execute(profile.id());
		}
		else {
			lockProvider.execute(profile.id());
		}
		if (changes.delete(profile)) {
			audit.record(profile.type().name().toLowerCase() + ".change_cancelled", profile.type().name().toLowerCase(),
					profile.id(), null, null);
		}
	}

}
