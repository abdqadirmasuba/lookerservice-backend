package com.lookerservice.staff.internal.usecase.account;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.platform.audit.AuditApi;
import com.lookerservice.platform.errors.ApiException;
import com.lookerservice.platform.security.SecurityApi;
import com.lookerservice.staff.internal.domain.RecoveryCodes;
import com.lookerservice.staff.internal.persistence.RecoveryCodeRepository;
import com.lookerservice.staff.internal.usecase.signin.CheckSecondFactor;

/** Makes new recovery codes. The old ones stop working. */
@Component
public class ReplaceRecoveryCodes {

	private final SecurityApi security;
	private final CheckSecondFactor checkSecondFactor;
	private final RecoveryCodeRepository recoveryCodes;
	private final AuditApi audit;

	public ReplaceRecoveryCodes(SecurityApi security, CheckSecondFactor checkSecondFactor,
			RecoveryCodeRepository recoveryCodes, AuditApi audit) {
		this.security = security;
		this.checkSecondFactor = checkSecondFactor;
		this.recoveryCodes = recoveryCodes;
		this.audit = audit;
	}

	@Transactional(noRollbackFor = ApiException.class)
	public RecoveryCodes execute(String code) {
		var staffId = security.requireAccount().id();
		checkSecondFactor.execute(staffId, code);
		var codes = RecoveryCodes.create();
		recoveryCodes.replace(staffId, codes);
		audit.record("staff.recovery_codes_replaced", "staff", staffId, null, null);
		return codes;
	}

}
