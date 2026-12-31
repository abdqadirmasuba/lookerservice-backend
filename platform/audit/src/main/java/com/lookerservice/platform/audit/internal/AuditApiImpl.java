package com.lookerservice.platform.audit.internal;

import org.springframework.stereotype.Component;

import com.lookerservice.platform.audit.AuditApi;
import com.lookerservice.platform.audit.internal.usecase.RecordAuditEntry;

@Component
class AuditApiImpl implements AuditApi {

	private final RecordAuditEntry recordAuditEntry;

	AuditApiImpl(RecordAuditEntry recordAuditEntry) {
		this.recordAuditEntry = recordAuditEntry;
	}

	@Override
	public void record(String action, String targetType, Object targetId, Object before, Object after) {
		recordAuditEntry.execute(action, targetType, targetId.toString(), before, after);
	}

}
