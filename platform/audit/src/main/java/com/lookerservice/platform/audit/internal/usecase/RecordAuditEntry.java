package com.lookerservice.platform.audit.internal.usecase;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import com.lookerservice.platform.audit.internal.domain.Actor;
import com.lookerservice.platform.audit.internal.domain.ActorKind;
import com.lookerservice.platform.audit.internal.persistence.AuditRepository;
import com.lookerservice.platform.security.SecurityApi;

@Component
public class RecordAuditEntry {

	private final AuditRepository entries;
	private final SecurityApi security;

	public RecordAuditEntry(AuditRepository entries, SecurityApi security) {
		this.entries = entries;
		this.security = security;
	}

	/** Refuses to run outside the transaction of the change it describes. */
	@Transactional(propagation = Propagation.MANDATORY)
	public void execute(String action, String targetType, String targetId, Object before, Object after) {
		entries.add(currentActor(), action, targetType, targetId, before, after);
	}

	private Actor currentActor() {
		var ip = RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes
				? attributes.getRequest().getRemoteAddr()
				: null;
		return security.currentAccount()
				.map(account -> new Actor(ActorKind.valueOf(account.kind().name()), account.id(), ip))
				.orElseGet(() -> new Actor(ip == null ? ActorKind.SYSTEM : ActorKind.VISITOR, null, ip));
	}

}
