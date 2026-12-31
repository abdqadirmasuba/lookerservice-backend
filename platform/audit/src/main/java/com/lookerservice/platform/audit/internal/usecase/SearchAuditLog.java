package com.lookerservice.platform.audit.internal.usecase;

import java.util.List;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.platform.audit.internal.domain.AuditEntry;
import com.lookerservice.platform.audit.internal.domain.AuditFilter;
import com.lookerservice.platform.audit.internal.persistence.AuditRepository;

@Component
public class SearchAuditLog {

	private final AuditRepository entries;

	public SearchAuditLog(AuditRepository entries) {
		this.entries = entries;
	}

	@Transactional(readOnly = true)
	public List<AuditEntry> execute(AuditFilter filter, int page, int size) {
		return entries.search(filter, page, size);
	}

}
