package com.lookerservice.staff.internal.usecase.signin;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.security.crypto.encrypt.TextEncryptor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.platform.audit.AuditApi;
import com.lookerservice.platform.errors.ApiException;
import com.lookerservice.platform.ratelimits.RateLimitsApi;
import com.lookerservice.staff.internal.domain.SecondFactorSecret;
import com.lookerservice.staff.internal.domain.StaffLimits;
import com.lookerservice.staff.internal.persistence.RecoveryCodeRepository;
import com.lookerservice.staff.internal.persistence.StaffRepository;

@Component
public class CheckSecondFactor {

	private final RateLimitsApi rateLimits;
	private final StaffRepository staff;
	private final TextEncryptor encryptor;
	private final RecoveryCodeRepository recoveryCodes;
	private final AuditApi audit;

	public CheckSecondFactor(RateLimitsApi rateLimits, StaffRepository staff, TextEncryptor encryptor,
			RecoveryCodeRepository recoveryCodes, AuditApi audit) {
		this.rateLimits = rateLimits;
		this.staff = staff;
		this.encryptor = encryptor;
		this.recoveryCodes = recoveryCodes;
		this.audit = audit;
	}

	/** Every code works once. A wrong guess stays counted. */
	@Transactional(noRollbackFor = ApiException.class)
	public void execute(UUID staffId, String code) {
		rateLimits.check(StaffLimits.SECOND_FACTOR, staffId.toString());
		// Two requests with the same code must not both pass.
		staff.lock(List.of(staffId));
		var found = staff.find(staffId).filter(person -> person.secondFactorSecret() != null)
				.orElseThrow(CheckSecondFactor::wrongCode);
		var digits = code.replaceAll("\\s", "");
		if (!digits.matches("\\d{6}")) {
			useRecoveryCode(staffId, code);
			return;
		}
		var step = new SecondFactorSecret(encryptor.decrypt(found.secondFactorSecret())).findStep(digits, Instant.now())
				.filter(match -> found.lastCodeStep() == null || match > found.lastCodeStep())
				.orElseThrow(CheckSecondFactor::wrongCode);
		staff.rememberCodeStep(staffId, step);
	}

	private void useRecoveryCode(UUID staffId, String code) {
		if (!recoveryCodes.use(staffId, code)) {
			throw wrongCode();
		}
		audit.record("staff.recovery_code_used", "staff", staffId, null, null);
	}

	private static ApiException wrongCode() {
		return ApiException.invalid("code_invalid", "This code is wrong or was already used. Wait for the next one.");
	}

}
