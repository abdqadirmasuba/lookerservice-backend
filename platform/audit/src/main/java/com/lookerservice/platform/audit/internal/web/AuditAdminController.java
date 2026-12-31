package com.lookerservice.platform.audit.internal.web;

import java.util.List;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.lookerservice.platform.audit.internal.domain.AuditEntry;
import com.lookerservice.platform.audit.internal.domain.AuditFilter;
import com.lookerservice.platform.audit.internal.usecase.SearchAuditLog;

@RestController
class AuditAdminController {

	private final SearchAuditLog searchAuditLog;

	AuditAdminController(SearchAuditLog searchAuditLog) {
		this.searchAuditLog = searchAuditLog;
	}

	/** Newest first. Every filter is optional. */
	@GetMapping("/api/admin/audit")
	@PreAuthorize("hasAuthority('audit.read')")
	List<AuditEntry> search(AuditFilter filter,
			@RequestParam(defaultValue = "0") @Min(0) int page,
			@RequestParam(defaultValue = "50") @Min(1) @Max(100) int size) {
		return searchAuditLog.execute(filter, page, size);
	}

}
